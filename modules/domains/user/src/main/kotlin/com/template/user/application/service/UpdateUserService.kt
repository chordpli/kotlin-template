package com.template.user.application.service

import com.template.common.result.Result
import com.template.common.result.map
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.UpdateUserCommand
import com.template.user.application.port.input.UpdateUserUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 사용자 프로필을 업데이트하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 업데이트된 사용자 반환
 * - 실패: 사용자 찾을 수 없음 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class UpdateUserService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    UpdateUserUseCase {
    override fun execute(command: UpdateUserCommand): Result<User, UserError> {
        logger.info { "사용자 업데이트 중: ${command.userId}" }

        return findUser(UserId.from(command.userId))
            .map { user ->
                user.updateName(UserName.of(command.firstName, command.lastName))
                saveAndPublishEvents(user)
            }
    }
}
