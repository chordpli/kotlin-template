package com.template.common.result

/**
 * A functional result type for explicit error handling.
 *
 * Prefer Result over exceptions for expected error cases.
 * Use exceptions only for truly exceptional circumstances.
 *
 * Usage:
 * ```kotlin
 * fun findUser(id: UserId): Result<User, UserError> {
 *     return userRepository.findById(id)
 *         ?.let { Result.success(it) }
 *         ?: Result.failure(UserError.NotFound(id))
 * }
 *
 * // Pattern matching
 * when (val result = findUser(userId)) {
 *     is Result.Success -> handleUser(result.value)
 *     is Result.Failure -> handleError(result.error)
 * }
 * ```
 */
sealed class Result<out T, out E> {

    data class Success<out T>(val value: T) : Result<T, Nothing>()

    data class Failure<out E>(val error: E) : Result<Nothing, E>()

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    /**
     * Returns the value if Success, or null if Failure.
     */
    fun getOrNull(): T? = when (this) {
        is Success -> value
        is Failure -> null
    }

    /**
     * Returns the error if Failure, or null if Success.
     */
    fun errorOrNull(): E? = when (this) {
        is Success -> null
        is Failure -> error
    }

    /**
     * Returns the value if Success, or the default value if Failure.
     */
    fun getOrDefault(default: T): T = when (this) {
        is Success -> value
        is Failure -> default
    }

    /**
     * Returns the value if Success, or computes the default value if Failure.
     */
    inline fun getOrElse(default: (E) -> @UnsafeVariance T): T = when (this) {
        is Success -> value
        is Failure -> default(error)
    }

    /**
     * Transforms the success value using the given function.
     */
    inline fun <R> map(transform: (T) -> R): Result<R, E> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    /**
     * Transforms the error value using the given function.
     */
    inline fun <F> mapError(transform: (E) -> F): Result<T, F> = when (this) {
        is Success -> this
        is Failure -> Failure(transform(error))
    }

    /**
     * Chains another Result-returning operation.
     */
    inline fun <R> flatMap(transform: (T) -> Result<R, @UnsafeVariance E>): Result<R, E> = when (this) {
        is Success -> transform(value)
        is Failure -> this
    }

    /**
     * Performs the given action if Success.
     */
    inline fun onSuccess(action: (T) -> Unit): Result<T, E> {
        if (this is Success) action(value)
        return this
    }

    /**
     * Performs the given action if Failure.
     */
    inline fun onFailure(action: (E) -> Unit): Result<T, E> {
        if (this is Failure) action(error)
        return this
    }

    /**
     * Folds the result into a single value.
     */
    inline fun <R> fold(
        onSuccess: (T) -> R,
        onFailure: (E) -> R,
    ): R = when (this) {
        is Success -> onSuccess(value)
        is Failure -> onFailure(error)
    }

    companion object {
        /**
         * Creates a successful result.
         */
        fun <T> success(value: T): Result<T, Nothing> = Success(value)

        /**
         * Creates a failed result.
         */
        fun <E> failure(error: E): Result<Nothing, E> = Failure(error)

        /**
         * Wraps a nullable value, returning failure if null.
         */
        fun <T, E> fromNullable(value: T?, error: () -> E): Result<T, E> =
            if (value != null) success(value) else failure(error())

        /**
         * Wraps a try-catch block into a Result.
         */
        inline fun <T> catching(block: () -> T): Result<T, Throwable> =
            try {
                success(block())
            } catch (e: Throwable) {
                failure(e)
            }
    }
}

/**
 * Combines two results into a single result containing a Pair.
 */
fun <A, B, E> Result<A, E>.zip(other: Result<B, E>): Result<Pair<A, B>, E> =
    flatMap { a -> other.map { b -> a to b } }

/**
 * Combines three results.
 */
fun <A, B, C, E> Result<A, E>.zip(
    second: Result<B, E>,
    third: Result<C, E>,
): Result<Triple<A, B, C>, E> =
    flatMap { a -> second.flatMap { b -> third.map { c -> Triple(a, b, c) } } }
