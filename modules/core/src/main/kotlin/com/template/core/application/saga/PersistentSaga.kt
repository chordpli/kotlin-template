@file:Suppress("TooGenericExceptionCaught") // Saga 패턴은 보상을 위해 모든 예외를 잡아야 합니다

package com.template.core.application.saga

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.core.application.saga.persistence.SagaExecutionPort
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.math.min
import kotlin.random.Random

private val logger = KotlinLogging.logger {}

/**
 * 지수 백오프를 위한 지터 팩터 (10% 변동).
 */
private const val JITTER_FACTOR = 0.1

/**
 * 데이터베이스 기반 상태 관리가 포함된 영속성 Saga 패턴 구현.
 *
 * 기본 Saga 패턴을 다음으로 확장합니다:
 * - 장애 복구를 위한 실행 상태 영속화
 * - 스텝 수준 체크포인트 기록
 * - 보상 추적 및 재시도 지원
 * - 분산 트레이싱을 위한 Correlation ID
 *
 * 사용법:
 * ```kotlin
 * class OrderSaga(
 *     sagaExecutionPort: SagaExecutionPort,
 *     objectMapper: ObjectMapper
 * ) : PersistentSaga<OrderContext>("order-saga", sagaExecutionPort, objectMapper) {
 *     init {
 *         step(
 *             name = "createOrder",
 *             execute = { ctx -> orderService.create(ctx.items).also { ctx.orderId = it } },
 *             compensate = { ctx, _ -> ctx.orderId?.let { orderService.cancel(it) } }
 *         )
 *         // ... 추가 스텝들
 *     }
 * }
 *
 * // 영속화와 함께 실행
 * val result = orderSaga.execute(OrderContext(...), correlationId = "order-123")
 * ```
 *
 * @param T saga 컨텍스트 타입
 */
abstract class PersistentSaga<T : SagaContext>(
    val name: String,
    private val sagaExecutionPort: SagaExecutionPort,
    private val objectMapper: ObjectMapper,
) {
    private val steps = mutableListOf<StepDefinition<T, *>>()

    /**
     * saga에 스텝을 등록합니다.
     */
    protected fun <R> step(
        name: String,
        execute: suspend (T) -> R,
        compensate: suspend (T, R?) -> Unit,
        retryable: Boolean = false,
        maxRetries: Int = 3,
        retryDelayMs: Long = 1000,
        maxRetryDelayMs: Long = 30000,
        timeoutMs: Long = 0,
    ) {
        val step =
            SimpleSagaStep(
                name = name,
                executeAction = execute,
                compensateAction = compensate,
                retryable = retryable,
                maxRetries = maxRetries,
                retryDelayMs = retryDelayMs,
                maxRetryDelayMs = maxRetryDelayMs,
                timeoutMs = timeoutMs,
            )
        steps.add(StepDefinition(step))
    }

    /**
     * saga 스텝 인스턴스를 등록합니다.
     */
    protected fun <R> step(step: SagaStep<T, R>) {
        steps.add(StepDefinition(step))
    }

    /**
     * 영속화와 함께 saga를 실행합니다.
     *
     * 스텝들이 각 체크포인트에서 상태가 영속화되면서 순서대로 실행됩니다.
     * 스텝이 실패하면, 이전에 완료된 모든 스텝에 대해 역순으로 보상이 트리거됩니다.
     *
     * @param context saga 컨텍스트
     * @param correlationId 분산 트레이싱을 위한 선택적 Correlation ID
     * @return 성공 또는 실패를 나타내는 saga 결과
     */
    suspend fun execute(
        context: T,
        correlationId: String? = null,
    ): SagaResult<T> {
        logger.info { "영속성 Saga 시작: $name (id: ${context.sagaId})" }

        // saga 실행 시작 기록
        val executionId =
            sagaExecutionPort.beginExecution(
                sagaName = name,
                context = context,
                totalSteps = steps.size,
                correlationId = correlationId,
            )

        val executedSteps = mutableListOf<ExecutedStep<T, *>>()

        try {
            for ((index, stepDef) in steps.withIndex()) {
                // 스텝 시작 기록
                sagaExecutionPort.recordStepStarted(
                    executionId = executionId,
                    stepIndex = index,
                    stepName = stepDef.step.name,
                    inputData = serializeContextData(context),
                )

                val executed = executeAndCapture(stepDef, context)
                executedSteps.add(executed)

                // 스텝 완료 기록
                sagaExecutionPort.recordStepCompleted(
                    executionId = executionId,
                    stepIndex = index,
                    outputData = null, // 필요시 스텝 결과 직렬화 가능
                    contextData = serializeContextData(context),
                )
            }

            // saga 완료 기록
            sagaExecutionPort.recordSagaCompleted(executionId)

            logger.info { "Saga 성공적으로 완료됨: $name (id: ${context.sagaId})" }
            return SagaResult.Success(
                context = context,
                stepsExecuted = executedSteps.size,
            )
        } catch (e: Exception) {
            val failedStepIndex = executedSteps.size
            val failedStep = steps.getOrNull(failedStepIndex)?.step?.name ?: "unknown"

            // 스텝 실패 기록
            sagaExecutionPort.recordStepFailed(
                executionId = executionId,
                stepIndex = failedStepIndex,
                error = e,
            )

            logger.error(e) { "Saga 실패 (스텝 '$failedStep'): $name (id: ${context.sagaId})" }

            return compensate(context, executedSteps, failedStep, e, executionId)
        }
    }

    /**
     * 실행과 저장을 위해 제네릭 타입 R을 캡처하는 헬퍼.
     */
    private suspend fun <R> executeAndCapture(
        stepDef: StepDefinition<T, R>,
        context: T,
    ): ExecutedStep<T, R> {
        val result = executeStep(stepDef, context)
        return ExecutedStep(stepDef.step, result)
    }

    /**
     * 재시도 로직, 지수 백오프, 타임아웃과 함께 단일 스텝을 실행합니다.
     */
    private suspend fun <R> executeStep(
        stepDef: StepDefinition<T, R>,
        context: T,
    ): R {
        val step = stepDef.step
        var lastException: Exception? = null
        val maxAttempts = if (step.retryable) step.maxRetries + 1 else 1

        repeat(maxAttempts) { attempt ->
            try {
                logger.debug { "스텝 실행 중: '${step.name}' (시도 ${attempt + 1}/$maxAttempts)" }
                return executeWithTimeout(step, context)
            } catch (e: TimeoutCancellationException) {
                val timeoutException = SagaTimeoutException(step.name, step.timeoutMs, e)
                lastException = timeoutException
                logger.error { "스텝 '${step.name}' 타임아웃 (${step.timeoutMs}ms)" }
                throw timeoutException
            } catch (e: Exception) {
                lastException = e
                if (step.retryable && attempt < step.maxRetries) {
                    val delayMs =
                        calculateBackoffDelay(
                            attempt = attempt,
                            baseDelayMs = step.retryDelayMs,
                            maxDelayMs = step.maxRetryDelayMs,
                        )
                    logger.warn {
                        "스텝 '${step.name}' 실패, ${delayMs}ms 후 재시도 " +
                            "(시도 ${attempt + 1}/$maxAttempts): ${e.message}"
                    }
                    delay(delayMs)
                }
            }
        }

        throw lastException ?: IllegalStateException("예외 없이 스텝 실행 실패")
    }

    /**
     * 선택적 타임아웃과 함께 스텝을 실행합니다.
     */
    private suspend fun <R> executeWithTimeout(
        step: SagaStep<T, R>,
        context: T,
    ): R =
        if (step.timeoutMs > 0) {
            withTimeout(step.timeoutMs) {
                step.execute(context)
            }
        } else {
            step.execute(context)
        }

    /**
     * 지수 백오프 지연을 계산합니다.
     */
    private fun calculateBackoffDelay(
        attempt: Int,
        baseDelayMs: Long,
        maxDelayMs: Long,
    ): Long {
        val exponentialDelay = baseDelayMs * (1L shl attempt)
        val cappedDelay = min(exponentialDelay, maxDelayMs)
        val jitter = (cappedDelay * JITTER_FACTOR * Random.nextDouble()).toLong()
        return cappedDelay + jitter
    }

    /**
     * 영속화와 함께 실행된 모든 스텝을 역순으로 보상합니다.
     */
    private suspend fun compensate(
        context: T,
        executedSteps: List<ExecutedStep<T, *>>,
        failedStep: String,
        error: Throwable,
        executionId: Long,
    ): SagaResult<T> {
        logger.info { "Saga 보상 시작: $name (id: ${context.sagaId})" }

        // 보상 시작 기록
        sagaExecutionPort.recordCompensationStarted(executionId)

        val compensatedSteps = mutableListOf<String>()
        val compensationErrors = mutableMapOf<String, Throwable>()

        // 역순으로 보상
        for ((index, executed) in executedSteps.asReversed().withIndex()) {
            val stepIndex = executedSteps.size - 1 - index
            try {
                logger.debug { "스텝 보상 중: '${executed.step.name}'" }
                @Suppress("UNCHECKED_CAST")
                (executed as ExecutedStep<T, Any?>).compensate(context)
                compensatedSteps.add(executed.step.name)

                // 스텝 보상 성공 기록
                sagaExecutionPort.recordStepCompensated(executionId, stepIndex)
            } catch (e: Exception) {
                logger.error(e) { "스텝 보상 실패: '${executed.step.name}'" }
                compensationErrors[executed.step.name] = e

                // 스텝 보상 실패 기록
                sagaExecutionPort.recordStepCompensationFailed(executionId, stepIndex, e)
            }
        }

        return if (compensationErrors.isEmpty()) {
            logger.info { "Saga 보상 완료: $name (id: ${context.sagaId})" }

            // saga 실패했지만 보상됨 기록
            sagaExecutionPort.recordSagaFailed(executionId)

            SagaResult.Failed(
                context = context,
                failedStep = failedStep,
                error = error,
                compensatedSteps = compensatedSteps,
            )
        } else {
            logger.error { "Saga 보상 부분 실패: $name (id: ${context.sagaId})" }

            // 보상 실패 기록
            val compensationError = CompensationException(compensationErrors)
            sagaExecutionPort.recordCompensationFailed(executionId, compensationError)

            SagaResult.CompensationFailed(
                context = context,
                originalError = error,
                compensationErrors = compensationErrors,
                partiallyCompensatedSteps = compensatedSteps,
            )
        }
    }

    private fun serializeContextData(context: T): String =
        try {
            val data =
                mapOf(
                    "sagaId" to context.sagaId,
                    "startedAt" to context.startedAt.toString(),
                    "metadata" to context.metadata,
                )
            objectMapper.writeValueAsString(data)
        } catch (e: Exception) {
            logger.warn(e) { "Failed to serialize context data" }
            "{}"
        }

    /**
     * 스텝 정의를 보관하는 내부 클래스.
     */
    private class StepDefinition<T : SagaContext, R>(
        val step: SagaStep<T, R>,
    )

    /**
     * 실행된 스텝과 그 결과를 추적하는 내부 클래스.
     */
    private class ExecutedStep<T : SagaContext, R>(
        val step: SagaStep<T, R>,
        val result: R,
    ) {
        suspend fun compensate(context: T) {
            step.compensate(context, result)
        }
    }
}

/**
 * 여러 보상 에러를 래핑하는 예외.
 */
class CompensationException(
    val errors: Map<String, Throwable>,
) : RuntimeException("Compensation failed for steps: ${errors.keys.joinToString()}")

/**
 * DSL을 사용하여 영속성 saga를 빌드합니다.
 *
 * 사용법:
 * ```kotlin
 * val saga = persistentSaga<OrderContext>(
 *     name = "order-saga",
 *     sagaExecutionPort = sagaExecutionPort,
 *     objectMapper = objectMapper
 * ) {
 *     step("createOrder") {
 *         execute { ctx -> orderService.create(ctx) }
 *         compensate { ctx, _ -> orderService.cancel(ctx.orderId) }
 *     }
 * }
 * ```
 */
fun <T : SagaContext> persistentSaga(
    name: String,
    sagaExecutionPort: SagaExecutionPort,
    objectMapper: ObjectMapper,
    builder: PersistentSagaBuilder<T>.() -> Unit,
): PersistentSaga<T> =
    PersistentSagaBuilder<T>(name, sagaExecutionPort, objectMapper)
        .apply(builder)
        .build()

/**
 * DSL을 사용하여 영속성 saga를 생성하는 빌더.
 */
class PersistentSagaBuilder<T : SagaContext>(
    private val name: String,
    private val sagaExecutionPort: SagaExecutionPort,
    private val objectMapper: ObjectMapper,
) {
    private val steps = mutableListOf<SagaStep<T, *>>()

    /**
     * saga에 스텝을 추가합니다.
     */
    fun <R> step(
        name: String,
        builder: StepBuilder<T, R>.() -> Unit,
    ) {
        steps.add(StepBuilder<T, R>(name).apply(builder).build())
    }

    /**
     * 기존 스텝 인스턴스를 saga에 추가합니다.
     */
    fun step(step: SagaStep<T, *>) {
        steps.add(step)
    }

    internal fun build(): PersistentSaga<T> =
        object : PersistentSaga<T>(name, sagaExecutionPort, objectMapper) {
            init {
                steps.forEach { step(it) }
            }
        }
}
