package com.template.core.application.saga

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SagaTest {
    /**
     * Test-specific exception for simulating saga step failures.
     */
    private class TestStepFailureException(
        message: String,
    ) : Exception(message)

    class TestContext : DefaultSagaContext() {
        val events = mutableListOf<String>()
    }

    @Test
    fun `should execute all steps successfully`() =
        runBlocking {
            val step1 =
                SimpleSagaStep<TestContext, String>(
                    name = "step1",
                    executeAction = { ctx ->
                        ctx.events.add("exec1")
                        "result1"
                    },
                    compensateAction = { ctx, _ -> ctx.events.add("comp1") },
                )

            val step2 =
                SimpleSagaStep<TestContext, String>(
                    name = "step2",
                    executeAction = { ctx ->
                        ctx.events.add("exec2")
                        "result2"
                    },
                    compensateAction = { ctx, _ -> ctx.events.add("comp2") },
                )

            val saga =
                saga<TestContext>("test-saga") {
                    step(step1)
                    step(step2)
                }

            val context = TestContext()
            val result = saga.execute(context)

            assertTrue(result is SagaResult.Success)
            assertEquals(listOf("exec1", "exec2"), context.events)
        }

    @Test
    fun `should compensate executed steps in reverse order on failure`() =
        runBlocking {
            val step1 =
                SimpleSagaStep<TestContext, String>(
                    name = "step1",
                    executeAction = { ctx ->
                        ctx.events.add("exec1")
                        "result1"
                    },
                    compensateAction = { ctx, _ ->
                        ctx.events.add("comp1")
                    },
                )

            val step2 =
                SimpleSagaStep<TestContext, String>(
                    name = "step2",
                    executeAction = { ctx ->
                        ctx.events.add("exec2")
                        throw TestStepFailureException("Step 2 failed")
                    },
                    compensateAction = { _, _ -> },
                )

            val saga =
                saga<TestContext>("test-saga") {
                    step(step1)
                    step(step2)
                }

            val context = TestContext()
            val result = saga.execute(context)

            assertTrue(result is SagaResult.Failed)
            val failedResult = result as SagaResult.Failed
            assertEquals("step2", failedResult.failedStep)

            // Step 1 executed, Step 2 executed (and failed), Step 1 compensated.
            // Step 2 is NOT compensated because it failed.
            assertEquals(listOf("exec1", "exec2", "comp1"), context.events)
        }

    @Test
    fun `should retry failed retryable step`() =
        runBlocking {
            var attempts = 0
            val step1 =
                SimpleSagaStep<TestContext, String>(
                    name = "step1",
                    executeAction = {
                        attempts++
                        if (attempts < 3) throw TestStepFailureException("Fail attempt $attempts")
                        "success"
                    },
                    compensateAction = { _, _ -> },
                    retryable = true,
                    maxRetries = 3,
                    retryDelayMs = 10,
                )

            val saga =
                saga<TestContext>("retry-saga") {
                    step(step1)
                }

            val result = saga.execute(TestContext())

            assertTrue(result is SagaResult.Success)
            assertEquals(3, attempts)
        }
}
