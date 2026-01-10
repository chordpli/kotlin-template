package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * Command to update user profile.
 */
data class UpdateUserCommand(
    val userId: Long,
    val firstName: String,
    val lastName: String,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
        require(firstName.isNotBlank()) { "First name is required" }
        require(lastName.isNotBlank()) { "Last name is required" }
    }
}

/**
 * Command to change user email.
 */
data class ChangeUserEmailCommand(
    val userId: Long,
    val newEmail: String,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
        require(newEmail.isNotBlank()) { "Email is required" }
    }
}

/**
 * Command to activate a user.
 */
data class ActivateUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * Command to deactivate a user.
 */
data class DeactivateUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * Command to delete a user.
 */
data class DeleteUserCommand(
    val userId: Long,
) : Command {
    init {
        require(userId > 0) { "User ID must be positive" }
    }
}

/**
 * Use case for updating user profile.
 *
 * Returns Result to explicitly handle:
 * - Success: Updated user
 * - Failure: NotFound, ValidationError
 */
interface UpdateUserUseCase : UseCase<UpdateUserCommand, Result<User, UserError>>

/**
 * Use case for changing user email.
 *
 * Returns Result to explicitly handle:
 * - Success: User with changed email
 * - Failure: NotFound, DuplicateEmail
 */
interface ChangeUserEmailUseCase : UseCase<ChangeUserEmailCommand, Result<User, UserError>>

/**
 * Use case for activating a user.
 *
 * Returns Result to explicitly handle:
 * - Success: Activated user
 * - Failure: NotFound, InvalidStatusTransition
 */
interface ActivateUserUseCase : UseCase<ActivateUserCommand, Result<User, UserError>>

/**
 * Use case for deactivating a user.
 *
 * Returns Result to explicitly handle:
 * - Success: Deactivated user
 * - Failure: NotFound, InvalidStatusTransition
 */
interface DeactivateUserUseCase : UseCase<DeactivateUserCommand, Result<User, UserError>>

/**
 * Use case for deleting a user.
 *
 * Returns Result to explicitly handle:
 * - Success: Unit
 * - Failure: NotFound, OperationNotAllowed
 */
interface DeleteUserUseCase : UseCase<DeleteUserCommand, Result<Unit, UserError>>
