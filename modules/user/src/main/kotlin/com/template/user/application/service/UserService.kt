package com.template.user.application.service

import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.ActivateUserCommand
import com.template.user.application.port.input.ActivateUserUseCase
import com.template.user.application.port.input.ChangeUserEmailCommand
import com.template.user.application.port.input.ChangeUserEmailUseCase
import com.template.user.application.port.input.CreateUserCommand
import com.template.user.application.port.input.CreateUserUseCase
import com.template.user.application.port.input.DeactivateUserCommand
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.input.DeleteUserCommand
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.input.GetUserByEmailQuery
import com.template.user.application.port.input.GetUserByEmailUseCase
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.input.GetUsersQuery
import com.template.user.application.port.input.GetUsersUseCase
import com.template.user.application.port.input.UpdateUserCommand
import com.template.user.application.port.input.UpdateUserUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.exception.DuplicateEmailException
import com.template.user.domain.exception.UserNotFoundException
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

/**
 * User application service.
 *
 * Implements all user-related use cases by orchestrating domain objects
 * and infrastructure ports.
 */
@Service
@Transactional
class UserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase,
    GetUserByIdUseCase,
    GetUserByEmailUseCase,
    GetUsersUseCase,
    UpdateUserUseCase,
    ChangeUserEmailUseCase,
    ActivateUserUseCase,
    DeactivateUserUseCase,
    DeleteUserUseCase {

    override fun execute(command: CreateUserCommand): User {
        logger.info { "Creating user with email: ${command.email}" }

        val email = Email.of(command.email)

        // Check for duplicate email
        if (userRepository.existsByEmail(email)) {
            throw DuplicateEmailException(email)
        }

        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName),
        )

        val savedUser = userRepository.save(user)

        // Publish domain events
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        logger.info { "User created: ${savedUser.id}" }
        return savedUser
    }

    @Transactional(readOnly = true)
    override fun execute(query: GetUserByIdQuery): User? {
        return userRepository.findById(UserId.from(query.userId))
    }

    @Transactional(readOnly = true)
    override fun execute(query: GetUserByEmailQuery): User? {
        return userRepository.findByEmail(Email.of(query.email))
    }

    @Transactional(readOnly = true)
    override fun execute(query: GetUsersQuery): List<User> {
        return userRepository.findAll()
    }

    override fun execute(command: UpdateUserCommand): User {
        logger.info { "Updating user: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val user = userRepository.findById(userId)
            ?: throw UserNotFoundException(userId)

        user.updateName(UserName.of(command.firstName, command.lastName))

        val savedUser = userRepository.save(user)

        // Publish domain events
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }

    override fun execute(command: ChangeUserEmailCommand): User {
        logger.info { "Changing email for user: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val newEmail = Email.of(command.newEmail)

        val user = userRepository.findById(userId)
            ?: throw UserNotFoundException(userId)

        // Check if new email is already in use by another user
        val existingUser = userRepository.findByEmail(newEmail)
        if (existingUser != null && existingUser.id != userId) {
            throw DuplicateEmailException(newEmail)
        }

        user.changeEmail(newEmail)

        val savedUser = userRepository.save(user)

        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }

    override fun execute(command: ActivateUserCommand): User {
        logger.info { "Activating user: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val user = userRepository.findById(userId)
            ?: throw UserNotFoundException(userId)

        user.activate()

        val savedUser = userRepository.save(user)

        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }

    override fun execute(command: DeactivateUserCommand): User {
        logger.info { "Deactivating user: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val user = userRepository.findById(userId)
            ?: throw UserNotFoundException(userId)

        user.deactivate()

        val savedUser = userRepository.save(user)

        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }

    override fun execute(command: DeleteUserCommand) {
        logger.info { "Deleting user: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val user = userRepository.findById(userId)
            ?: throw UserNotFoundException(userId)

        user.delete()

        val savedUser = userRepository.save(user)

        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()
    }
}
