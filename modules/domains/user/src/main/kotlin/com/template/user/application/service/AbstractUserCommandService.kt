package com.template.user.application.service

import com.template.common.result.Result
import com.template.core.application.port.output.EventPublisher
import com.template.core.application.port.output.Repository
import com.template.core.application.service.AbstractCommandService
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.UserId

/**
 * Result 타입 지원을 포함한 User 커맨드 연산을 위한 추상 기본 서비스.
 *
 * 사용자 수정 서비스에 필요한 공통 기능을 제공합니다:
 * - 리포지토리 접근
 * - 이벤트 발행
 * - Result를 반환하는 사용자 조회
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 클린 헥사고날 아키텍처를 위해
 * apps 계층에서 적용됩니다.
 */
abstract class AbstractUserCommandService(
    protected val userRepository: UserRepositoryPort,
    override val eventPublisher: EventPublisher,
) : AbstractCommandService<User, UserId>() {
    override val repository: Repository<User, UserId>
        get() = userRepository

    /**
     * ID로 사용자를 조회하고 Result를 반환합니다.
     */
    protected fun findUser(userId: UserId): Result<User, UserError> {
        val user = userRepository.findById(userId)
        return if (user != null) {
            Result.success(user)
        } else {
            Result.failure(UserError.NotFound(userId))
        }
    }
}
