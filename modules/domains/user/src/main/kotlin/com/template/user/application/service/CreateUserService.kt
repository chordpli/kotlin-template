package com.template.user.application.service

import com.template.common.result.Result
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.CreateUserCommand
import com.template.user.application.port.input.CreateUserUseCase
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 새 사용자를 생성하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 생성된 사용자
 * - 실패: 이메일 중복 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class CreateUserService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
    private val passwordEncoder: PasswordEncoderPort,
) : AbstractUserCommandService(userRepository, eventPublisher),
    CreateUserUseCase {
    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        logger.info { "사용자 생성 중, 이메일: ${command.email}" }

        val email = Email.of(command.email)

        if (userRepository.existsByEmail(email)) {
            return Result.failure(UserError.DuplicateEmail(email))
        }

        val hashedPassword = HashedPassword.of(passwordEncoder.encode(command.password))

        val user =
            User.create(
                email = email,
                name = UserName.of(command.firstName, command.lastName),
                passwordHash = hashedPassword,
            )

        return Result.success(saveAndPublishEvents(user)).also {
            logger.info { "사용자 생성됨: ${user.id}" }
        }
    }
}
