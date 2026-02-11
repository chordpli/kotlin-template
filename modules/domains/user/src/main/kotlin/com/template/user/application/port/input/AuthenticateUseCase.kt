package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.application.dto.TokenResponse
import com.template.user.domain.error.AuthError

/**
 * 로그인 인증 커맨드.
 */
data class AuthenticateCommand(
    val email: String,
    val password: String,
    val deviceInfo: String? = null,
) : Command {
    init {
        require(email.isNotBlank()) { "Email is required" }
        require(password.isNotBlank()) { "Password is required" }
    }
}

/**
 * 사용자 인증(로그인) 유스케이스.
 *
 * 이메일/비밀번호 검증, 계정 잠금 확인, 토큰 발급을 수행합니다.
 */
interface AuthenticateUseCase : UseCase<AuthenticateCommand, Result<TokenResponse, AuthError>>
