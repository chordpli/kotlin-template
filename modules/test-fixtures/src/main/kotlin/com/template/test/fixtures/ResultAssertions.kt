package com.template.test.fixtures

import com.template.common.result.Result
import io.kotest.assertions.fail
import io.kotest.matchers.shouldBe

/**
 * Test assertions for Result type.
 * Provides fluent assertions for testing Result-based operations.
 *
 * Usage:
 * ```kotlin
 * val value = result.shouldBeSuccess()
 * ```
 */
fun <T, E> Result<T, E>.shouldBeSuccess(): T =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> fail("Expected Success but got Failure: $error")
    }

/**
 * Asserts that the Result is a Success with the expected value.
 *
 * Usage:
 * ```kotlin
 * result.shouldBeSuccessWith(expectedValue)
 * ```
 */
fun <T, E> Result<T, E>.shouldBeSuccessWith(expected: T): T {
    val actual = shouldBeSuccess()
    actual shouldBe expected
    return actual
}

/**
 * Asserts that the Result is a Success and applies the given assertions.
 *
 * Usage:
 * ```kotlin
 * result.shouldBeSuccess {
 *     it.name shouldBe "John"
 *     it.email shouldBe "john@example.com"
 * }
 * ```
 */
inline fun <T, E> Result<T, E>.shouldBeSuccess(assertions: (T) -> Unit): T {
    val value = shouldBeSuccess()
    assertions(value)
    return value
}

/**
 * Asserts that the Result is a Failure and returns the error.
 *
 * Usage:
 * ```kotlin
 * val error = result.shouldBeFailure()
 * ```
 */
fun <T, E> Result<T, E>.shouldBeFailure(): E =
    when (this) {
        is Result.Success -> fail("Expected Failure but got Success: $value")
        is Result.Failure -> error
    }

/**
 * Asserts that the Result is a Failure with the expected error.
 *
 * Usage:
 * ```kotlin
 * result.shouldBeFailureWith(expectedError)
 * ```
 */
fun <T, E> Result<T, E>.shouldBeFailureWith(expected: E): E {
    val actual = shouldBeFailure()
    actual shouldBe expected
    return actual
}

/**
 * Asserts that the Result is a Failure of a specific type.
 *
 * Usage:
 * ```kotlin
 * val error = result.shouldBeFailureOfType<UserError.NotFound>()
 * ```
 */
inline fun <reified F : E, T, E> Result<T, E>.shouldBeFailureOfType(): F {
    val error = shouldBeFailure()
    if (error !is F) {
        fail("Expected error of type ${F::class.simpleName} but got ${error!!::class.simpleName}: $error")
    }
    return error
}

/**
 * Asserts that the Result is a Failure and applies the given assertions.
 *
 * Usage:
 * ```kotlin
 * result.shouldBeFailure {
 *     it.code shouldBe "USER_NOT_FOUND"
 * }
 * ```
 */
inline fun <T, E> Result<T, E>.shouldBeFailure(assertions: (E) -> Unit): E {
    val error = shouldBeFailure()
    assertions(error)
    return error
}

/**
 * Asserts that the Result is a Failure of a specific type and applies assertions.
 *
 * Usage:
 * ```kotlin
 * result.shouldBeFailureOfType<UserError.NotFound> {
 *     it.userId shouldBe expectedUserId
 * }
 * ```
 */
inline fun <reified F : E, T, E> Result<T, E>.shouldBeFailureOfType(assertions: (F) -> Unit): F {
    val error = shouldBeFailureOfType<F, T, E>()
    assertions(error)
    return error
}
