package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.domain.error.UserError
import com.template.user.domain.model.User

/**
 * 새 사용자를 생성하기 위한 커맨드.
 */
data class CreateUserCommand(
    val email: String,
    val firstName: String,
    val lastName: String,
    val password: String = "",
) : Command {
    init {
        require(email.isNotBlank()) { "Email is required" }
        require(firstName.isNotBlank()) { "First name is required" }
        require(lastName.isNotBlank()) { "Last name is required" }
    }
}

/**
 * 새 사용자를 생성하는 유스케이스.
 *
 * Result 타입을 반환하여 다음 상황을 명시적으로 처리합니다:
 * - 성공: 생성된 사용자
 * - 실패: 이메일 중복, 유효성 검사 에러
 */
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>
