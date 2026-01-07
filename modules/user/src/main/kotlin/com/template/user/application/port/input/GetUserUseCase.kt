package com.template.user.application.port.input

import com.template.core.application.port.input.Query
import com.template.core.application.port.input.QueryUseCase
import com.template.user.domain.model.User
import com.template.user.domain.vo.UserId
import java.util.UUID

/**
 * Query to get a user by ID.
 */
data class GetUserByIdQuery(
    val userId: UUID,
) : Query

/**
 * Query to get a user by email.
 */
data class GetUserByEmailQuery(
    val email: String,
) : Query

/**
 * Query to get all users with pagination.
 */
data class GetUsersQuery(
    val page: Int = 0,
    val size: Int = 20,
) : Query {
    init {
        require(page >= 0) { "Page must be non-negative" }
        require(size in 1..100) { "Size must be between 1 and 100" }
    }
}

/**
 * Use case for retrieving a user by ID.
 */
interface GetUserByIdUseCase : QueryUseCase<GetUserByIdQuery, User?>

/**
 * Use case for retrieving a user by email.
 */
interface GetUserByEmailUseCase : QueryUseCase<GetUserByEmailQuery, User?>

/**
 * Use case for retrieving multiple users.
 */
interface GetUsersUseCase : QueryUseCase<GetUsersQuery, List<User>>
