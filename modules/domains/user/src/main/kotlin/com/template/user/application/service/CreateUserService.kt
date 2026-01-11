package com.template.user.application.service

import com.template.common.result.Result
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.CreateUserCommand
import com.template.user.application.port.input.CreateUserUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserName
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Service for creating new users.
 *
 * Returns Result to explicitly handle:
 * - Success: Created user
 * - Failure: DuplicateEmail error
 *
 * Note: Spring annotations are applied at the apps layer.
 */
class CreateUserService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    CreateUserUseCase {
    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        logger.info { "Creating user with email: ${command.email}" }

        val email = Email.of(command.email)

        if (userRepository.existsByEmail(email)) {
            return Result.failure(UserError.DuplicateEmail(email))
        }

        val user =
            User.create(
                email = email,
                name = UserName.of(command.firstName, command.lastName),
            )

        return Result.success(saveAndPublishEvents(user)).also {
            logger.info { "User created: ${user.id}" }
        }
    }
}
