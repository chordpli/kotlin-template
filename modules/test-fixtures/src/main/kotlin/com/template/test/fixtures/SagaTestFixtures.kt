package com.template.test.fixtures

import com.template.core.application.saga.SagaContext
import com.template.core.application.saga.SagaResult
import io.kotest.assertions.fail
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.UUID

/**
 * Saga 테스트를 위한 간단한 테스트 컨텍스트.
 *
 * 이 모듈은 Saga 패턴 테스트를 위한 테스트 픽스처와 유틸리티를 제공.
 */
class TestSagaContext(
    override val sagaId: String = UUID.randomUUID().toString(),
    override val startedAt: Instant = Instant.now(),
    override val metadata: MutableMap<String, Any> = mutableMapOf(),
) : SagaContext {
    private val data = mutableMapOf<String, Any>()

    override fun <T : Any> put(
        key: String,
        value: T,
    ) {
        data[key] = value
    }

    override fun <T : Any> get(
        key: String,
        type: Class<T>,
    ): T? {
        val value = data[key] ?: return null
        return type.cast(value)
    }

    override fun <T : Any> require(
        key: String,
        type: Class<T>,
    ): T {
        val value = data[key] ?: throw NoSuchElementException("컨텍스트에서 키 '$key'를 찾을 수 없음")
        return type.cast(value)
    }

    companion object {
        fun create(sagaId: String = UUID.randomUUID().toString()) = TestSagaContext(sagaId = sagaId)
    }
}

/**
 * 테스트 Saga 컨텍스트 생성을 위한 빌더.
 */
class TestSagaContextBuilder {
    private var sagaId: String = UUID.randomUUID().toString()
    private var startedAt: Instant = Instant.now()
    private var metadata: MutableMap<String, Any> = mutableMapOf()
    private var data: MutableMap<String, Any> = mutableMapOf()

    fun withSagaId(sagaId: String) = apply { this.sagaId = sagaId }

    fun withStartedAt(startedAt: Instant) = apply { this.startedAt = startedAt }

    fun withMetadata(
        key: String,
        value: Any,
    ) = apply { metadata[key] = value }

    fun withData(
        key: String,
        value: Any,
    ) = apply { data[key] = value }

    fun build(): TestSagaContext {
        val context = TestSagaContext(sagaId, startedAt, metadata)
        data.forEach { (key, value) -> context.put(key, value) }
        return context
    }
}

/**
 * 새 테스트 Saga 컨텍스트 빌더 생성.
 */
fun aTestSagaContext() = TestSagaContextBuilder()

/**
 * SagaResult가 Success인지 검증하고 컨텍스트 반환.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeSuccess(): T =
    when (this) {
        is SagaResult.Success -> context
        is SagaResult.Failed ->
            fail("Success를 예상했지만 '$failedStep' 단계에서 Failed를 받음: ${error.message}")

        is SagaResult.CompensationFailed ->
            fail("Success를 예상했지만 CompensationFailed를 받음: ${originalError.message}")
    }

/**
 * SagaResult가 예상 단계 수를 가진 Success인지 검증.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeSuccessWith(expectedSteps: Int): T {
    when (this) {
        is SagaResult.Success -> {
            this.stepsExecuted shouldBe expectedSteps
            return this.context
        }
        is SagaResult.Failed ->
            fail("Success를 예상했지만 '$failedStep' 단계에서 Failed를 받음: ${error.message}")

        is SagaResult.CompensationFailed ->
            fail("Success를 예상했지만 CompensationFailed를 받음: ${originalError.message}")
    }
}

/**
 * SagaResult가 Failed인지 검증하고 컨텍스트 반환.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeFailed(): SagaResult.Failed<T> =
    when (this) {
        is SagaResult.Success ->
            fail("Failed를 예상했지만 $stepsExecuted 단계가 실행된 Success를 받음")

        is SagaResult.Failed -> this
        is SagaResult.CompensationFailed -> fail("Failed를 예상했지만 CompensationFailed를 받음")
    }

/**
 * SagaResult가 지정된 단계에서 실패했는지 검증.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeFailedAt(stepName: String): SagaResult.Failed<T> {
    val result = shouldBeFailed()
    result.failedStep shouldBe stepName
    return result
}

/**
 * SagaResult가 CompensationFailed인지 검증.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeCompensationFailed(): SagaResult.CompensationFailed<T> =
    when (this) {
        is SagaResult.Success -> fail("CompensationFailed를 예상했지만 Success를 받음")
        is SagaResult.Failed -> fail("CompensationFailed를 예상했지만 Failed를 받음")
        is SagaResult.CompensationFailed -> this
    }

/**
 * 테스트에서 단계 실패를 시뮬레이션할 때 발생하는 예외.
 */
class SimulatedStepFailureException(
    stepName: String,
) : RuntimeException("단계 시뮬레이션 실패: $stepName")

/**
 * 테스트에서 Saga 단계 실행을 추적하는 스파이.
 */
class SagaStepSpy {
    private val executedStepsList = mutableListOf<String>()
    private val compensatedStepsList = mutableListOf<String>()
    private val failingStepsSet = mutableSetOf<String>()

    val executedSteps: List<String> get() = executedStepsList.toList()
    val compensatedSteps: List<String> get() = compensatedStepsList.toList()

    fun recordExecution(stepName: String) {
        if (stepName in failingStepsSet) {
            throw SimulatedStepFailureException(stepName)
        }
        executedStepsList.add(stepName)
    }

    fun recordCompensation(stepName: String) {
        compensatedStepsList.add(stepName)
    }

    fun shouldFail(stepName: String) {
        failingStepsSet.add(stepName)
    }

    fun reset() {
        executedStepsList.clear()
        compensatedStepsList.clear()
        failingStepsSet.clear()
    }
}
