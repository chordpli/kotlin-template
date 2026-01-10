package com.template.user.application.service

import com.template.common.result.Result
import com.template.common.result.flatMap
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.ChangeUserEmailCommand
import com.template.user.application.port.input.ChangeUserEmailUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 사용자 이메일 주소를 변경하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 이메일이 변경된 사용자 반환
 * - 실패: 사용자 찾을 수 없음, 이메일 중복 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class ChangeUserEmailService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    ChangeUserEmailUseCase {
    override fun execute(command: ChangeUserEmailCommand): Result<User, UserError> {
        logger.info { "사용자 이메일 변경 중: ${command.userId}" }

        val userId = UserId.from(command.userId)
        val newEmail = Email.of(command.newEmail)

        return findUser(userId).flatMap { user ->
            val existingUser = userRepository.findByEmail(newEmail)
            if (existingUser != null && existingUser.id != userId) {
                Result.failure(UserError.DuplicateEmail(newEmail))
            } else {
                user.changeEmail(newEmail)
                Result.success(saveAndPublishEvents(user))
            }
        }
    }
}
