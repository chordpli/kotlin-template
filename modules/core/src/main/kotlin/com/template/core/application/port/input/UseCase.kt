package com.template.core.application.port.input

/**
 * Marker interface for use case commands.
 *
 * Commands represent the intention to change the state of the system.
 * They should be:
 * - Immutable
 * - Self-validating
 * - Named after the action (e.g., CreateUserCommand)
 */
interface Command

/**
 * Marker interface for use case queries.
 *
 * Queries represent the intention to read data without side effects.
 * They should be:
 * - Immutable
 * - Named after what is being retrieved (e.g., GetUserByIdQuery)
 */
interface Query

/**
 * Input port for command use cases (write operations).
 *
 * Commands change system state and may return a result.
 *
 * @param C The command type
 * @param R The result type
 */
interface UseCase<in C : Command, out R> {
    /**
     * Executes the command and returns the result.
     */
    fun execute(command: C): R
}

/**
 * Input port for query use cases (read operations).
 *
 * Queries retrieve data without side effects.
 *
 * @param Q The query type
 * @param R The result type
 */
interface QueryUseCase<in Q : Query, out R> {
    /**
     * Executes the query and returns the result.
     */
    fun execute(query: Q): R
}

/**
 * Suspending version of UseCase for async operations.
 */
interface SuspendingUseCase<in C : Command, out R> {
    suspend fun execute(command: C): R
}

/**
 * Suspending version of QueryUseCase for async operations.
 */
interface SuspendingQueryUseCase<in Q : Query, out R> {
    suspend fun execute(query: Q): R
}
