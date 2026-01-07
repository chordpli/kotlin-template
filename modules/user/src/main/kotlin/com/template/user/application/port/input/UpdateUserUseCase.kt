package com.template.user.application.port.input

import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.model.User
import java.util.UUID

/**
 * Command to update user profile.
 */
data class UpdateUserCommand(
    val userId: UUID,
    val firstName: String,
    val lastName: String,
) : Command {
    init {
        require(firstName.isNotBlank()) { "First name is required" }
        require(lastName.isNotBlank()) { "Last name is required" }
    }
}

/**
 * Command to change user email.
 */
data class ChangeUserEmailCommand(
    val userId: UUID,
    val newEmail: String,
) : Command {
    init {
        require(newEmail.isNotBlank()) { "Email is required" }
    }
}

/**
 * Command to activate a user.
 */
data class ActivateUserCommand(
    val userId: UUID,
) : Command

/**
 * Command to deactivate a user.
 */
data class DeactivateUserCommand(
    val userId: UUID,
) : Command

/**
 * Command to delete a user.
 */
data class DeleteUserCommand(
    val userId: UUID,
) : Command

/**
 * Use case for updating user profile.
 */
interface UpdateUserUseCase : UseCase<UpdateUserCommand, User>

/**
 * Use case for changing user email.
 */
interface ChangeUserEmailUseCase : UseCase<ChangeUserEmailCommand, User>

/**
 * Use case for activating a user.
 */
interface ActivateUserUseCase : UseCase<ActivateUserCommand, User>

/**
 * Use case for deactivating a user.
 */
interface DeactivateUserUseCase : UseCase<DeactivateUserCommand, User>

/**
 * Use case for deleting a user.
 */
interface DeleteUserUseCase : UseCase<DeleteUserCommand, Unit>
