package com.template.test.fixtures

import com.template.common.result.Result
import io.kotest.assertions.fail
import io.kotest.matchers.shouldBe

/**
 * Result 타입을 위한 테스트 단언문.
 * Result 기반 연산 테스트를 위한 플루언트 단언문 제공.
 *
 * 사용법:
 * ```kotlin
 * val value = result.shouldBeSuccess()
 * ```
 */
fun <T, E> Result<T, E>.shouldBeSuccess(): T =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> fail("Success를 예상했지만 Failure를 받음: $error")
    }

/**
 * Result가 예상 값을 가진 Success인지 검증.
 *
 * 사용법:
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
 * Result가 Success인지 검증하고 주어진 단언문 적용.
 *
 * 사용법:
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
 * Result가 Failure인지 검증하고 에러 반환.
 *
 * 사용법:
 * ```kotlin
 * val error = result.shouldBeFailure()
 * ```
 */
fun <T, E> Result<T, E>.shouldBeFailure(): E =
    when (this) {
        is Result.Success -> fail("Failure를 예상했지만 Success를 받음: $value")
        is Result.Failure -> error
    }

/**
 * Result가 예상 에러를 가진 Failure인지 검증.
 *
 * 사용법:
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
 * Result가 특정 타입의 Failure인지 검증.
 *
 * 사용법:
 * ```kotlin
 * val error = result.shouldBeFailureOfType<UserError.NotFound>()
 * ```
 */
inline fun <reified F : E, T, E> Result<T, E>.shouldBeFailureOfType(): F {
    val error = shouldBeFailure()
    if (error !is F) {
        fail("${F::class.simpleName} 타입의 에러를 예상했지만 ${error!!::class.simpleName}를 받음: $error")
    }
    return error
}

/**
 * Result가 Failure인지 검증하고 주어진 단언문 적용.
 *
 * 사용법:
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
 * Result가 특정 타입의 Failure인지 검증하고 단언문 적용.
 *
 * 사용법:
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
