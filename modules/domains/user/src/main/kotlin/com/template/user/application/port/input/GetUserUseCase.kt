package com.template.user.application.port.input

import com.template.common.pagination.CursorPage
import com.template.common.result.Result
import com.template.core.application.port.input.Query
import com.template.core.application.port.input.QueryUseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * Query to get a user by ID (TSID).
 */
data class GetUserByIdQuery(
    val userId: Long,
) : Query

/**
 * Query to get a user by email.
 */
data class GetUserByEmailQuery(
    val email: String,
) : Query

/**
 * Query to get all users with cursor-based pagination.
 *
 * Cursor-based pagination provides stable results and better performance
 * compared to offset-based pagination.
 */
data class GetUsersQuery(
    val cursor: Long? = null,
    val limit: Int = DEFAULT_LIMIT,
) : Query {
    init {
        require(limit in MIN_LIMIT..MAX_LIMIT) { "Limit must be between $MIN_LIMIT and $MAX_LIMIT" }
        cursor?.let { require(it > 0) { "Cursor must be positive" } }
    }

    companion object {
        private const val DEFAULT_LIMIT = 20
        private const val MIN_LIMIT = 1
        private const val MAX_LIMIT = 100
    }
}

/**
 * Use case for retrieving a user by ID.
 *
 * Returns Result to explicitly handle:
 * - Success: User found
 * - Failure: NotFound error
 */
interface GetUserByIdUseCase : QueryUseCase<GetUserByIdQuery, Result<User, UserError>>

/**
 * Use case for retrieving a user by email.
 *
 * Returns Result to explicitly handle:
 * - Success: User found
 * - Failure: NotFound error
 */
interface GetUserByEmailUseCase : QueryUseCase<GetUserByEmailQuery, Result<User, UserError>>

/**
 * Use case for retrieving multiple users with cursor-based pagination.
 *
 * Always returns Success with CursorPage (may be empty).
 */
interface GetUsersUseCase : QueryUseCase<GetUsersQuery, Result<CursorPage<User>, UserError>>
