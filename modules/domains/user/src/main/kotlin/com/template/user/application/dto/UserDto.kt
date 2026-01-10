package com.template.user.application.dto

import com.template.user.domain.model.User
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * Response DTO for User.
 *
 * Uses TSID (Long) for ID representation.
 */
data class UserResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val status: UserStatus,
    val lastLoginAt: Instant?,
    val createdAt: Instant,
) {
    companion object {
        fun from(user: User): UserResponse =
            UserResponse(
                id = user.id.value,
                email = user.email.value,
                firstName = user.name.firstName,
                lastName = user.name.lastName,
                fullName = user.name.fullName,
                status = user.status,
                lastLoginAt = user.lastLoginAt,
                createdAt = user.createdAt,
            )
    }
}

/**
 * Request DTO for creating a user.
 */
data class CreateUserRequest(
    val email: String,
    val firstName: String,
    val lastName: String,
)

/**
 * Request DTO for updating a user.
 */
data class UpdateUserRequest(
    val firstName: String,
    val lastName: String,
)

/**
 * Request DTO for changing user email.
 */
data class ChangeEmailRequest(
    val email: String,
)
