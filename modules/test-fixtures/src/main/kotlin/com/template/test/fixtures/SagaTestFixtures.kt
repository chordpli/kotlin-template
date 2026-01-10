package com.template.test.fixtures

import com.template.core.application.saga.SagaContext
import com.template.core.application.saga.SagaResult
import io.kotest.assertions.fail
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.UUID

/**
 * Simple test context for saga testing.
 *
 * This module provides test fixtures and utilities for Saga pattern testing.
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
        val value = data[key] ?: throw NoSuchElementException("Key '$key' not found in context")
        return type.cast(value)
    }

    companion object {
        fun create(sagaId: String = UUID.randomUUID().toString()) = TestSagaContext(sagaId = sagaId)
    }
}

/**
 * Builder for creating test saga contexts.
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
 * Creates a new test saga context builder.
 */
fun aTestSagaContext() = TestSagaContextBuilder()

/**
 * Asserts that the SagaResult is Success and returns the context.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeSuccess(): T =
    when (this) {
        is SagaResult.Success -> context
        is SagaResult.Failed ->
            fail("Expected Success but got Failed at step '$failedStep': ${error.message}")

        is SagaResult.CompensationFailed ->
            fail("Expected Success but got CompensationFailed: ${originalError.message}")
    }

/**
 * Asserts that the SagaResult is Success with the expected number of steps.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeSuccessWith(expectedSteps: Int): T {
    when (this) {
        is SagaResult.Success -> {
            this.stepsExecuted shouldBe expectedSteps
            return this.context
        }
        is SagaResult.Failed ->
            fail("Expected Success but got Failed at step '$failedStep': ${error.message}")

        is SagaResult.CompensationFailed ->
            fail("Expected Success but got CompensationFailed: ${originalError.message}")
    }
}

/**
 * Asserts that the SagaResult is Failed and returns the context.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeFailed(): SagaResult.Failed<T> =
    when (this) {
        is SagaResult.Success ->
            fail("Expected Failed but got Success with $stepsExecuted steps")

        is SagaResult.Failed -> this
        is SagaResult.CompensationFailed -> fail("Expected Failed but got CompensationFailed")
    }

/**
 * Asserts that the SagaResult failed at the specified step.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeFailedAt(stepName: String): SagaResult.Failed<T> {
    val result = shouldBeFailed()
    result.failedStep shouldBe stepName
    return result
}

/**
 * Asserts that the SagaResult is CompensationFailed.
 */
fun <T : SagaContext> SagaResult<T>.shouldBeCompensationFailed(): SagaResult.CompensationFailed<T> =
    when (this) {
        is SagaResult.Success -> fail("Expected CompensationFailed but got Success")
        is SagaResult.Failed -> fail("Expected CompensationFailed but got Failed")
        is SagaResult.CompensationFailed -> this
    }

/**
 * Exception thrown when simulating a step failure in tests.
 */
class SimulatedStepFailureException(
    stepName: String,
) : RuntimeException("Simulated failure for step: $stepName")

/**
 * Spy for tracking saga step executions in tests.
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
