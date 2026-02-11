package com.template.user.application.service

import com.template.common.result.Result
import com.template.user.application.port.input.LogoutCommand
import com.template.user.application.port.input.LogoutUseCase
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.domain.error.AuthError
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 로그아웃 서비스.
 *
 * 1. allDevices == true → 모든 디바이스 로그아웃
 * 2. refreshToken 제공 → 단일 디바이스 로그아웃
 */
@Service
@Transactional
class LogoutService(
    private val tokenProvider: TokenProviderPort,
    private val refreshTokenCache: RefreshTokenCachePort,
) : LogoutUseCase {
    override fun execute(command: LogoutCommand): Result<Unit, AuthError> {
        if (command.allDevices) {
            refreshTokenCache.deleteAllByUserId(command.userId)
            return Result.success(Unit)
        }

        if (command.refreshToken != null) {
            val tokenHash = tokenProvider.hashRefreshToken(command.refreshToken)
            refreshTokenCache.deleteByTokenHash(tokenHash)
        }

        return Result.success(Unit)
    }
}
