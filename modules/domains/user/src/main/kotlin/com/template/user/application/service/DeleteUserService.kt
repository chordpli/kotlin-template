package com.template.user.application.service

import com.template.common.result.Result
import com.template.common.result.flatMap
import com.template.common.result.map
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.DeleteUserCommand
import com.template.user.application.port.input.DeleteUserUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.vo.UserId
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 사용자를 삭제(Soft Delete)하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: Unit 반환
 * - 실패: 사용자 찾을 수 없음, 허용되지 않는 작업 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class DeleteUserService(
    userRepository: UserRepositoryPort,
    eventPublisher: EventPublisher,
) : AbstractUserCommandService(userRepository, eventPublisher),
    DeleteUserUseCase {
    override fun execute(command: DeleteUserCommand): Result<Unit, UserError> {
        logger.info { "사용자 삭제 중: ${command.userId}" }

        return findUser(UserId.from(command.userId))
            .flatMap { user -> user.delete() }
            .map { user ->
                saveAndPublishEvents(user)
                Unit
            }
    }
}
