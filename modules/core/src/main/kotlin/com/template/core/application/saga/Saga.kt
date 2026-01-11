@file:Suppress("TooGenericExceptionCaught") // Saga 패턴은 보상을 위해 모든 예외를 잡아야 합니다

package com.template.core.application.saga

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
 * 오케스트레이션 Saga 패턴 구현.
 *
 * Saga는 각 트랜잭션이 단일 서비스 내에서 데이터를 업데이트하는
 * 로컬 트랜잭션의 시퀀스입니다. 스텝이 실패하면,
 * 이전 스텝들의 변경사항을 취소하기 위해 보상 트랜잭션이 실행됩니다.
 *
 * 이 구현은 중앙 코디네이터(이 클래스)가 saga 실행과 보상을
 * 관리하는 오케스트레이션 패턴을 따릅니다.
 *
 * 사용법:
 * ```kotlin
 * class OrderSaga : Saga<OrderContext>("order-saga") {
 *     init {
 *         step(
 *             name = "createOrder",
 *             execute = { ctx -> orderService.create(ctx.items).also { ctx.orderId = it } },
 *             compensate = { ctx, _ -> ctx.orderId?.let { orderService.cancel(it) } }
 *         )
 *         step(
 *             name = "reserveInventory",
 *             execute = { ctx -> inventoryService.reserve(ctx.orderId, ctx.items) },
 *             compensate = { ctx, _ -> ctx.orderId?.let { inventoryService.release(it) } }
 *         )
 *         step(
 *             name = "processPayment",
 *             execute = { ctx -> paymentService.charge(ctx.orderId, ctx.amount) },
 *             compensate = { ctx, _ -> ctx.orderId?.let { paymentService.refund(it) } }
 *         )
 *     }
 * }
 *
 * // 실행
 * val result = orderSaga.execute(OrderContext(items, amount))
 * ```
 *
 * @param T saga 컨텍스트 타입
 */
abstract class Saga<T : SagaContext>(
    val name: String,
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
     * saga를 실행합니다.
     *
     * 스텝들이 순서대로 실행됩니다. 스텝이 실패하면,
     * 이전에 완료된 모든 스텝에 대해 역순으로 보상이 트리거됩니다.
     *
     * @param context saga 컨텍스트
     * @return 성공 또는 실패를 나타내는 saga 결과
     */
    suspend fun execute(context: T): SagaResult<T> {
        logger.info { "Saga 시작: $name (id: ${context.sagaId})" }

        val executedSteps = mutableListOf<ExecutedStep<T, *>>()

        try {
            for (stepDef in steps) {
                executedSteps.add(executeAndCapture(stepDef, context))
            }

            logger.info { "Saga 성공적으로 완료됨: $name (id: ${context.sagaId})" }
            return SagaResult.Success(
                context = context,
                stepsExecuted = executedSteps.size,
            )
        } catch (e: Exception) {
            val failedStep = steps.getOrNull(executedSteps.size)?.step?.name ?: "unknown"
            logger.error(e) { "Saga 실패 (스텝 '$failedStep'): $name (id: ${context.sagaId})" }

            return compensate(context, executedSteps, failedStep, e)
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
                // 타임아웃 시 재시도하지 않음 - 시스템적인 문제일 가능성이 높음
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
     * 지터가 포함된 지수 백오프 지연을 계산합니다.
     *
     * 공식: min(maxDelay, baseDelay * 2^attempt) + 랜덤 지터 (0-10%)
     */
    private fun calculateBackoffDelay(
        attempt: Int,
        baseDelayMs: Long,
        maxDelayMs: Long,
    ): Long {
        val exponentialDelay = baseDelayMs * (1L shl attempt) // 2^attempt
        val cappedDelay = min(exponentialDelay, maxDelayMs)
        // 지터는 0-10% 랜덤 변동을 추가하여 썬더링 허드를 방지
        val jitter = (cappedDelay * JITTER_FACTOR * Random.nextDouble()).toLong()
        return cappedDelay + jitter
    }

    /**
     * 실행된 모든 스텝을 역순으로 보상합니다.
     */
    private suspend fun compensate(
        context: T,
        executedSteps: List<ExecutedStep<T, *>>,
        failedStep: String,
        error: Throwable,
    ): SagaResult<T> {
        logger.info { "Saga 보상 시작: $name (id: ${context.sagaId})" }

        val compensatedSteps = mutableListOf<String>()
        val compensationErrors = mutableMapOf<String, Throwable>()

        // 역순으로 보상
        for (executed in executedSteps.asReversed()) {
            try {
                logger.debug { "스텝 보상 중: '${executed.step.name}'" }
                @Suppress("UNCHECKED_CAST")
                (executed as ExecutedStep<T, Any?>).compensate(context)
                compensatedSteps.add(executed.step.name)
            } catch (e: Exception) {
                logger.error(e) { "스텝 보상 실패: '${executed.step.name}'" }
                compensationErrors[executed.step.name] = e
            }
        }

        return if (compensationErrors.isEmpty()) {
            logger.info { "Saga 보상 완료: $name (id: ${context.sagaId})" }
            SagaResult.Failed(
                context = context,
                failedStep = failedStep,
                error = error,
                compensatedSteps = compensatedSteps,
            )
        } else {
            logger.error { "Saga 보상 부분 실패: $name (id: ${context.sagaId})" }
            SagaResult.CompensationFailed(
                context = context,
                originalError = error,
                compensationErrors = compensationErrors,
                partiallyCompensatedSteps = compensatedSteps,
            )
        }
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
 * DSL을 사용하여 saga를 빌드합니다.
 *
 * 사용법:
 * ```kotlin
 * val saga = saga<OrderContext>("order-saga") {
 *     step("createOrder") {
 *         execute { ctx -> orderService.create(ctx) }
 *         compensate { ctx, _ -> orderService.cancel(ctx.orderId) }
 *     }
 *     step("reserveInventory") {
 *         execute { ctx -> inventoryService.reserve(ctx) }
 *         compensate { ctx, _ -> inventoryService.release(ctx) }
 *     }
 * }
 * ```
 */
fun <T : SagaContext> saga(
    name: String,
    builder: SagaBuilder<T>.() -> Unit,
): Saga<T> = SagaBuilder<T>(name).apply(builder).build()

/**
 * DSL을 사용하여 saga를 생성하는 빌더.
 */
class SagaBuilder<T : SagaContext>(
    private val name: String,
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

    internal fun build(): Saga<T> =
        object : Saga<T>(name) {
            init {
                steps.forEach { step(it) }
            }
        }
}

/**
 * DSL을 사용하여 saga 스텝을 생성하는 빌더.
 */
class StepBuilder<T : SagaContext, R>(
    private val name: String,
) {
    private var executeAction: (suspend (T) -> R)? = null
    private var compensateAction: (suspend (T, R?) -> Unit)? = null
    private var retryable: Boolean = false
    private var maxRetries: Int = 3
    private var retryDelayMs: Long = 1000
    private var maxRetryDelayMs: Long = 30000
    private var timeoutMs: Long = 0

    fun execute(action: suspend (T) -> R) {
        this.executeAction = action
    }

    fun compensate(action: suspend (T, R?) -> Unit) {
        this.compensateAction = action
    }

    fun retry(
        maxRetries: Int = 3,
        delayMs: Long = 1000,
        maxDelayMs: Long = 30000,
    ) {
        this.retryable = true
        this.maxRetries = maxRetries
        this.retryDelayMs = delayMs
        this.maxRetryDelayMs = maxDelayMs
    }

    fun timeout(timeoutMs: Long) {
        this.timeoutMs = timeoutMs
    }

    internal fun build(): SagaStep<T, R> =
        SimpleSagaStep(
            name = name,
            executeAction = executeAction ?: error("execute action is required for step '$name'"),
            compensateAction = compensateAction ?: { _, _ -> },
            retryable = retryable,
            maxRetries = maxRetries,
            retryDelayMs = retryDelayMs,
            maxRetryDelayMs = maxRetryDelayMs,
            timeoutMs = timeoutMs,
        )
}

/**
 * saga 스텝이 타임아웃될 때 발생하는 예외.
 */
class SagaTimeoutException(
    val stepName: String,
    val timeoutMs: Long,
    cause: Throwable? = null,
) : RuntimeException("Step '$stepName' timed out after ${timeoutMs}ms", cause)
