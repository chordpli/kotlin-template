package com.template.common.result

/**
 * 명시적 에러 처리를 위한 함수형 Result 타입.
 *
 * 예상 가능한 에러 케이스에는 예외보다 Result를 사용하세요.
 * 예외는 진정으로 예외적인 상황에만 사용하세요.
 */
sealed class Result<out T, out E> {
    data class Success<out T>(
        val value: T,
    ) : Result<T, Nothing>()

    data class Failure<out E>(
        val error: E,
    ) : Result<Nothing, E>()

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    companion object {
        fun <T> success(value: T): Result<T, Nothing> = Success(value)

        fun <E> failure(error: E): Result<Nothing, E> = Failure(error)

        fun <T, E> fromNullable(
            value: T?,
            error: () -> E,
        ): Result<T, E> = if (value != null) success(value) else failure(error())

        @Suppress("TooGenericExceptionCaught")
        inline fun <T> catching(block: () -> T): Result<T, Throwable> =
            try {
                success(block())
            } catch (e: Throwable) {
                failure(e)
            }
    }
}

/**
 * Success인 경우 값을 반환하고, Failure인 경우 null을 반환합니다.
 */
fun <T, E> Result<T, E>.getOrNull(): T? =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> null
    }

/**
 * Failure인 경우 에러를 반환하고, Success인 경우 null을 반환합니다.
 */
fun <T, E> Result<T, E>.errorOrNull(): E? =
    when (this) {
        is Result.Success -> null
        is Result.Failure -> error
    }

/**
 * Success인 경우 값을 반환하고, Failure인 경우 기본값을 반환합니다.
 */
fun <T, E> Result<T, E>.getOrDefault(default: T): T =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> default
    }

/**
 * Success인 경우 값을 반환하고, Failure인 경우 기본값을 계산하여 반환합니다.
 */
inline fun <T, E> Result<T, E>.getOrElse(default: (E) -> T): T =
    when (this) {
        is Result.Success -> value
        is Result.Failure -> default(error)
    }

/**
 * 주어진 함수를 사용하여 성공 값을 변환합니다.
 */
inline fun <T, E, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> =
    when (this) {
        is Result.Success -> Result.Success(transform(value))
        is Result.Failure -> this
    }

/**
 * 주어진 함수를 사용하여 에러 값을 변환합니다.
 */
inline fun <T, E, F> Result<T, E>.mapError(transform: (E) -> F): Result<T, F> =
    when (this) {
        is Result.Success -> this
        is Result.Failure -> Result.Failure(transform(error))
    }

/**
 * 또 다른 Result를 반환하는 연산을 체이닝합니다.
 */
inline fun <T, E, R> Result<T, E>.flatMap(transform: (T) -> Result<R, E>): Result<R, E> =
    when (this) {
        is Result.Success -> transform(value)
        is Result.Failure -> this
    }

/**
 * Success인 경우 주어진 액션을 수행합니다.
 */
inline fun <T, E> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Success) action(value)
    return this
}

/**
 * Failure인 경우 주어진 액션을 수행합니다.
 */
inline fun <T, E> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E> {
    if (this is Result.Failure) action(error)
    return this
}

/**
 * Result를 단일 값으로 폴드합니다.
 */
inline fun <T, E, R> Result<T, E>.fold(
    onSuccess: (T) -> R,
    onFailure: (E) -> R,
): R =
    when (this) {
        is Result.Success -> onSuccess(value)
        is Result.Failure -> onFailure(error)
    }

/**
 * 두 Result를 Pair를 포함하는 단일 Result로 결합합니다.
 */
fun <A, B, E> Result<A, E>.zip(other: Result<B, E>): Result<Pair<A, B>, E> = flatMap { a -> other.map { b -> a to b } }

/**
 * 세 개의 Result를 결합합니다.
 */
fun <A, B, C, E> Result<A, E>.zip(
    second: Result<B, E>,
    third: Result<C, E>,
): Result<Triple<A, B, C>, E> = flatMap { a -> second.flatMap { b -> third.map { c -> Triple(a, b, c) } } }
