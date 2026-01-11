package com.template.user.application.service

import com.template.common.result.Result
import com.template.common.result.flatMap
import com.template.common.result.map
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.DeactivateUserCommand
import com.template.user.application.port.input.DeactivateUserUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 사용자 계정을 비활성화하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 비활성화된 사용자 반환
 * - 실패: 사용자 찾을 수 없음, 잘못된 상태 전이 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class DeactivateUserService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    DeactivateUserUseCase {
    override fun execute(command: DeactivateUserCommand): Result<User, UserError> {
        logger.info { "사용자 비활성화 중: ${command.userId}" }

        return findUser(UserId.from(command.userId))
            .flatMap { user -> user.deactivate() }
            .map { user -> saveAndPublishEvents(user) }
    }
}
