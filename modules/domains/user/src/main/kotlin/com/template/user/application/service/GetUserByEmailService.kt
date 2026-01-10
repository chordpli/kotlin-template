package com.template.user.application.service

import com.template.common.result.Result
import com.template.user.application.port.input.GetUserByEmailQuery
import com.template.user.application.port.input.GetUserByEmailUseCase
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email

/**
 * 이메일로 사용자를 조회하는 서비스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 사용자 찾음
 * - 실패: 이메일로 사용자 찾을 수 없음 에러
 *
 * 참고: Spring 어노테이션(@Service, @Transactional)은 apps 계층에서 적용됩니다.
 */
class GetUserByEmailService(
    private val userRepository: UserRepositoryPort,
) : GetUserByEmailUseCase {
    override fun execute(query: GetUserByEmailQuery): Result<User, UserError> {
        val email = Email.of(query.email)
        val user = userRepository.findByEmail(email)
        return if (user != null) {
            Result.success(user)
        } else {
            Result.failure(UserError.NotFoundByEmail(email))
        }
    }
}
