package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * Command to create a new user.
 */
data class CreateUserCommand(
    val email: String,
    val firstName: String,
    val lastName: String,
) : Command {
    init {
        require(email.isNotBlank()) { "Email is required" }
        require(firstName.isNotBlank()) { "First name is required" }
        require(lastName.isNotBlank()) { "Last name is required" }
    }
}

/**
 * Use case for creating a new user.
 *
 * Returns Result to explicitly handle:
 * - Success: Created user
 * - Failure: DuplicateEmail, ValidationError
 */
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>
