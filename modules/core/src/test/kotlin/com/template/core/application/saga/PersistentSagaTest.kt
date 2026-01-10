@file:Suppress("MaxLineLength")

package com.template.core.application.saga

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.template.core.application.saga.persistence.SagaExecutionPort
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("PersistentSaga")
class PersistentSagaTest {
    private lateinit var sagaExecutionPort: SagaExecutionPort
    private lateinit var objectMapper: ObjectMapper

    private class TestStepFailureException(
        message: String,
    ) : Exception(message)

    private class TestCompensationFailureException(
        message: String,
    ) : Exception(message)

    class TestContext : DefaultSagaContext() {
        val events = mutableListOf<String>()
        var orderId: String? = null
        var paymentId: String? = null
    }

    @BeforeEach
    fun setUp() {
        sagaExecutionPort = mockk(relaxed = true)
        objectMapper = jacksonObjectMapper()

        // Default mock setup
        coEvery { sagaExecutionPort.beginExecution(any(), any(), any(), any()) } returns 1L
    }

    @Nested
    @DisplayName("Successful Execution")
    inner class SuccessfulExecution {
        @Test
        fun `should execute all steps and record persistence events`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("order-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "createOrder",
                                execute = { ctx ->
                                    ctx.events.add("createOrder")
                                    ctx.orderId = "order-123"
                                    "order-123"
                                },
                                compensate = { ctx, _ -> ctx.events.add("compensateOrder") },
                            )
                            step(
                                name = "processPayment",
                                execute = { ctx ->
                                    ctx.events.add("processPayment")
                                    ctx.paymentId = "payment-456"
                                    "payment-456"
                                },
                                compensate = { ctx, _ -> ctx.events.add("compensatePayment") },
                            )
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context, correlationId = "corr-123")

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
                val success = result as SagaResult.Success
                assertThat(success.stepsExecuted).isEqualTo(2)
                assertThat(context.events).containsExactly("createOrder", "processPayment")
                assertThat(context.orderId).isEqualTo("order-123")
                assertThat(context.paymentId).isEqualTo("payment-456")

                // Verify persistence calls
                coVerify {
                    sagaExecutionPort.beginExecution("order-saga", context, 2, "corr-123")
                }

                coVerifyOrder {
                    sagaExecutionPort.recordStepStarted(1L, 0, "createOrder", any())
                    sagaExecutionPort.recordStepCompleted(1L, 0, null, any())
                    sagaExecutionPort.recordStepStarted(1L, 1, "processPayment", any())
                    sagaExecutionPort.recordStepCompleted(1L, 1, null, any())
                    sagaExecutionPort.recordSagaCompleted(1L)
                }
            }

        @Test
        fun `should execute saga without correlation id`() =
            runTest {
                // Given
                val saga =
                    persistentSaga<TestContext>(
                        name = "simple-saga",
                        sagaExecutionPort = sagaExecutionPort,
                        objectMapper = objectMapper,
                    ) {
                        step<String>("step1") {
                            execute { ctx ->
                                ctx.events.add("step1")
                                "result"
                            }
                            compensate { _, _ -> }
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)

                coVerify {
                    sagaExecutionPort.beginExecution("simple-saga", context, 1, null)
                }
            }
    }

    @Nested
    @DisplayName("Step Failure and Compensation")
    inner class StepFailureAndCompensation {
        @Test
        fun `should compensate executed steps in reverse order on failure`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("order-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "createOrder",
                                execute = { ctx ->
                                    ctx.events.add("createOrder")
                                    "order-123"
                                },
                                compensate = { ctx, _ -> ctx.events.add("compensateOrder") },
                            )
                            step(
                                name = "processPayment",
                                execute = { ctx ->
                                    ctx.events.add("processPayment")
                                    throw TestStepFailureException("Payment failed")
                                },
                                compensate = { ctx, _ -> ctx.events.add("compensatePayment") },
                            )
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                val failed = result as SagaResult.Failed
                assertThat(failed.failedStep).isEqualTo("processPayment")
                assertThat(failed.compensatedSteps).containsExactly("createOrder")
                assertThat(context.events).containsExactly("createOrder", "processPayment", "compensateOrder")

                // Verify persistence calls
                coVerifyOrder {
                    sagaExecutionPort.recordStepStarted(1L, 0, "createOrder", any())
                    sagaExecutionPort.recordStepCompleted(1L, 0, null, any())
                    sagaExecutionPort.recordStepStarted(1L, 1, "processPayment", any())
                    sagaExecutionPort.recordStepFailed(1L, 1, any())
                    sagaExecutionPort.recordCompensationStarted(1L)
                    sagaExecutionPort.recordStepCompensated(1L, 0)
                    sagaExecutionPort.recordSagaFailed(1L)
                }
            }

        @Test
        fun `should handle first step failure without compensation`() =
            runTest {
                // Given
                val saga =
                    persistentSaga<TestContext>(
                        name = "fail-first-saga",
                        sagaExecutionPort = sagaExecutionPort,
                        objectMapper = objectMapper,
                    ) {
                        step<String>("step1") {
                            execute { throw TestStepFailureException("First step failed") }
                            compensate { ctx, _ -> ctx.events.add("compensate1") }
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                val failed = result as SagaResult.Failed
                assertThat(failed.failedStep).isEqualTo("step1")
                assertThat(failed.compensatedSteps).isEmpty()
                assertThat(context.events).isEmpty()

                coVerify {
                    sagaExecutionPort.recordStepStarted(1L, 0, "step1", any())
                    sagaExecutionPort.recordStepFailed(1L, 0, any())
                    sagaExecutionPort.recordCompensationStarted(1L)
                    sagaExecutionPort.recordSagaFailed(1L)
                }
            }

        @Test
        fun `should record compensation failure when compensation throws`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("comp-fail-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "step1",
                                execute = { ctx ->
                                    ctx.events.add("exec1")
                                    "result1"
                                },
                                compensate = { _, _ ->
                                    throw TestCompensationFailureException("Compensation failed")
                                },
                            )
                            step(
                                name = "step2",
                                execute = { throw TestStepFailureException("Step 2 failed") },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.CompensationFailed::class.java)
                val compFailed = result as SagaResult.CompensationFailed
                assertThat(compFailed.compensationErrors).containsKey("step1")

                coVerify {
                    sagaExecutionPort.recordStepCompensationFailed(1L, 0, any())
                    sagaExecutionPort.recordCompensationFailed(1L, any())
                }
            }

        @Test
        fun `should compensate multiple steps in correct reverse order`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("multi-step-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "step1",
                                execute = { ctx ->
                                    ctx.events.add("exec1")
                                    "r1"
                                },
                                compensate = { ctx, _ -> ctx.events.add("comp1") },
                            )
                            step(
                                name = "step2",
                                execute = { ctx ->
                                    ctx.events.add("exec2")
                                    "r2"
                                },
                                compensate = { ctx, _ -> ctx.events.add("comp2") },
                            )
                            step(
                                name = "step3",
                                execute = { ctx ->
                                    ctx.events.add("exec3")
                                    "r3"
                                },
                                compensate = { ctx, _ -> ctx.events.add("comp3") },
                            )
                            step(
                                name = "step4",
                                execute = { throw TestStepFailureException("Step 4 failed") },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                val failed = result as SagaResult.Failed
                assertThat(failed.compensatedSteps).containsExactly("step3", "step2", "step1")
                assertThat(context.events).containsExactly(
                    "exec1",
                    "exec2",
                    "exec3", // executions
                    "comp3",
                    "comp2",
                    "comp1", // compensations in reverse
                )
            }
    }

    @Nested
    @DisplayName("Retry Behavior")
    inner class RetryBehavior {
        @Test
        fun `should retry failed retryable step and succeed`() =
            runTest {
                // Given
                var attempts = 0
                val saga =
                    object : PersistentSaga<TestContext>("retry-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "retryableStep",
                                execute = {
                                    attempts++
                                    if (attempts < 3) throw TestStepFailureException("Attempt $attempts failed")
                                    "success"
                                },
                                compensate = { _, _ -> },
                                retryable = true,
                                maxRetries = 3,
                                retryDelayMs = 10,
                            )
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
                assertThat(attempts).isEqualTo(3)
            }

        @Test
        fun `should fail after exhausting all retries`() =
            runTest {
                // Given
                var attempts = 0
                val saga =
                    object : PersistentSaga<TestContext>("fail-retry-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "alwaysFailStep",
                                execute = {
                                    attempts++
                                    throw TestStepFailureException("Always fails - attempt $attempts")
                                },
                                compensate = { _, _ -> },
                                retryable = true,
                                maxRetries = 2,
                                retryDelayMs = 10,
                            )
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                assertThat(attempts).isEqualTo(3) // initial + 2 retries
            }

        @Test
        fun `should not retry non-retryable step`() =
            runTest {
                // Given
                var attempts = 0
                val saga =
                    object : PersistentSaga<TestContext>("no-retry-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "nonRetryableStep",
                                execute = {
                                    attempts++
                                    throw TestStepFailureException("Failed")
                                },
                                compensate = { _, _ -> },
                                retryable = false,
                            )
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                assertThat(attempts).isEqualTo(1)
            }
    }

    @Nested
    @DisplayName("Timeout Handling")
    inner class TimeoutHandling {
        @Test
        fun `should timeout step execution when exceeding timeout`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("timeout-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "slowStep",
                                execute = {
                                    kotlinx.coroutines.delay(1000) // 1 second delay
                                    "result"
                                },
                                compensate = { _, _ -> },
                                timeoutMs = 50, // 50ms timeout
                            )
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Failed::class.java)
                val failed = result as SagaResult.Failed
                assertThat(failed.error).isInstanceOf(SagaTimeoutException::class.java)
                assertThat(failed.failedStep).isEqualTo("slowStep")
            }

        @Test
        fun `should complete step within timeout`() =
            runTest {
                // Given
                val saga =
                    object : PersistentSaga<TestContext>("fast-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "fastStep",
                                execute = {
                                    kotlinx.coroutines.delay(10) // 10ms delay
                                    "result"
                                },
                                compensate = { _, _ -> },
                                timeoutMs = 1000, // 1 second timeout
                            )
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
            }
    }

    @Nested
    @DisplayName("DSL Builder")
    inner class DslBuilder {
        @Test
        fun `should build saga using DSL`() =
            runTest {
                // Given
                val saga =
                    persistentSaga<TestContext>(
                        name = "dsl-saga",
                        sagaExecutionPort = sagaExecutionPort,
                        objectMapper = objectMapper,
                    ) {
                        step<String>("step1") {
                            execute { ctx ->
                                ctx.events.add("dsl-step1")
                                "result1"
                            }
                            compensate { ctx, _ ->
                                ctx.events.add("dsl-comp1")
                            }
                        }
                        step<Int>("step2") {
                            execute { ctx ->
                                ctx.events.add("dsl-step2")
                                42
                            }
                            compensate { ctx, result ->
                                ctx.events.add("dsl-comp2-$result")
                            }
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
                assertThat(context.events).containsExactly("dsl-step1", "dsl-step2")
            }

        @Test
        fun `should support adding existing step instances via DSL`() =
            runTest {
                // Given
                val existingStep =
                    SimpleSagaStep<TestContext, String>(
                        name = "existingStep",
                        executeAction = { ctx ->
                            ctx.events.add("existing")
                            "existing-result"
                        },
                        compensateAction = { ctx, _ -> ctx.events.add("existing-comp") },
                    )

                val saga =
                    persistentSaga<TestContext>(
                        name = "mixed-saga",
                        sagaExecutionPort = sagaExecutionPort,
                        objectMapper = objectMapper,
                    ) {
                        step(existingStep)
                        step<String>("dslStep") {
                            execute { ctx ->
                                ctx.events.add("dsl")
                                "dsl-result"
                            }
                            compensate { _, _ -> }
                        }
                    }

                val context = TestContext()

                // When
                val result = saga.execute(context)

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
                assertThat(context.events).containsExactly("existing", "dsl")
            }

        @Test
        fun `should support retry configuration in DSL`() =
            runTest {
                // Given
                var attempts = 0
                val saga =
                    persistentSaga<TestContext>(
                        name = "retry-dsl-saga",
                        sagaExecutionPort = sagaExecutionPort,
                        objectMapper = objectMapper,
                    ) {
                        step<String>("retryStep") {
                            execute {
                                attempts++
                                if (attempts < 2) throw TestStepFailureException("Retry needed")
                                "success"
                            }
                            compensate { _, _ -> }
                            retry(maxRetries = 3, delayMs = 10)
                        }
                    }

                // When
                val result = saga.execute(TestContext())

                // Then
                assertThat(result).isInstanceOf(SagaResult.Success::class.java)
                assertThat(attempts).isEqualTo(2)
            }
    }

    @Nested
    @DisplayName("Context Serialization")
    inner class ContextSerialization {
        @Test
        fun `should serialize context data for persistence`() =
            runTest {
                // Given
                val contextDataSlot = slot<String>()
                coEvery {
                    sagaExecutionPort.recordStepCompleted(any(), any(), any(), capture(contextDataSlot))
                } returns Unit

                val saga =
                    object : PersistentSaga<TestContext>("serial-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "step1",
                                execute = { ctx ->
                                    ctx.metadata["key1"] = "value1"
                                    "result"
                                },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                val context = TestContext()

                // When
                saga.execute(context)

                // Then
                assertThat(contextDataSlot.captured).contains("sagaId")
                assertThat(contextDataSlot.captured).contains("startedAt")
            }
    }

    @Nested
    @DisplayName("Error Recording")
    inner class ErrorRecording {
        @Test
        fun `should record step failure with error details`() =
            runTest {
                // Given
                val errorSlot = slot<Throwable>()
                coEvery {
                    sagaExecutionPort.recordStepFailed(any(), any(), capture(errorSlot))
                } returns Unit

                val saga =
                    object : PersistentSaga<TestContext>("error-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "failingStep",
                                execute = { throw TestStepFailureException("Detailed error message") },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                // When
                saga.execute(TestContext())

                // Then
                assertThat(errorSlot.captured).isInstanceOf(TestStepFailureException::class.java)
                assertThat(errorSlot.captured.message).isEqualTo("Detailed error message")
            }

        @Test
        fun `should record compensation failure with error details`() =
            runTest {
                // Given
                val compErrorSlot = slot<Throwable>()
                coEvery {
                    sagaExecutionPort.recordStepCompensationFailed(any(), any(), capture(compErrorSlot))
                } returns Unit

                val saga =
                    object : PersistentSaga<TestContext>("comp-error-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "step1",
                                execute = { "result" },
                                compensate = { _, _ ->
                                    throw TestCompensationFailureException("Compensation error details")
                                },
                            )
                            step(
                                name = "step2",
                                execute = { throw TestStepFailureException("Trigger compensation") },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                // When
                saga.execute(TestContext())

                // Then
                assertThat(compErrorSlot.captured).isInstanceOf(TestCompensationFailureException::class.java)
                assertThat(compErrorSlot.captured.message).isEqualTo("Compensation error details")
            }
    }

    @Nested
    @DisplayName("Saga Metadata")
    inner class SagaMetadata {
        @Test
        fun `should expose saga name`() {
            // Given
            val saga =
                object : PersistentSaga<TestContext>("my-saga-name", sagaExecutionPort, objectMapper) {
                    init {
                        step(
                            name = "step1",
                            execute = { "result" },
                            compensate = { _, _ -> },
                        )
                    }
                }

            // Then
            assertThat(saga.name).isEqualTo("my-saga-name")
        }

        @Test
        fun `should use context sagaId for tracking`() =
            runTest {
                // Given
                val contextSlot = slot<SagaContext>()
                coEvery {
                    sagaExecutionPort.beginExecution(any(), capture(contextSlot), any(), any())
                } returns 1L

                val saga =
                    object : PersistentSaga<TestContext>("id-saga", sagaExecutionPort, objectMapper) {
                        init {
                            step(
                                name = "step1",
                                execute = { "result" },
                                compensate = { _, _ -> },
                            )
                        }
                    }

                val context = TestContext()

                // When
                saga.execute(context)

                // Then
                assertThat(contextSlot.captured.sagaId).isEqualTo(context.sagaId)
                assertThat(contextSlot.captured.sagaId).isNotBlank()
            }
    }

    @Nested
    @DisplayName("CompensationException")
    inner class CompensationExceptionTest {
        @Test
        fun `should create CompensationException with error details`() {
            // Given
            val errors =
                mapOf(
                    "step1" to TestCompensationFailureException("Error 1"),
                    "step2" to TestCompensationFailureException("Error 2"),
                )

            // When
            val exception = CompensationException(errors)

            // Then
            assertThat(exception.errors).hasSize(2)
            assertThat(exception.message).contains("step1")
            assertThat(exception.message).contains("step2")
        }
    }
}
