package com.template.user.application.service

import com.template.common.result.Result
import com.template.user.application.port.input.GetUserByIdQuery
import com.template.user.application.port.input.GetUserByIdUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.UserId

/**
 * ID로 사용자를 조회하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 사용자 찾음
 * - 실패: 사용자 찾을 수 없음 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class GetUserByIdService(
    private val userRepository: UserRepositoryPort,
) : GetUserByIdUseCase {
    override fun execute(query: GetUserByIdQuery): Result<User, UserError> {
        val userId = UserId.from(query.userId)
        val user = userRepository.findById(userId)
        return if (user != null) {
            Result.success(user)
        } else {
            Result.failure(UserError.NotFound(userId))
        }
    }
}
