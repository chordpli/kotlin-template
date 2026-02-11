package com.template.user.application.port.input

import com.template.common.result.Result
import com.template.core.application.port.input.Command
import com.template.core.application.port.input.UseCase
import com.template.user.application.dto.TokenResponse
import com.template.user.domain.error.AuthError

/**
 * 토큰 갱신 커맨드.
 */
data class RefreshTokenCommand(
    val refreshToken: String,
) : Command {
    init {
        require(refreshToken.isNotBlank()) { "Refresh token is required" }
    }
}

/**
 * 토큰 갱신 유스케이스.
 *
 * Refresh Token Rotation을 수행합니다:
 * 기존 Refresh Token을 폐기하고 새 Access/Refresh Token을 발급합니다.
 */
interface RefreshTokenUseCase : UseCase<RefreshTokenCommand, Result<TokenResponse, AuthError>>
