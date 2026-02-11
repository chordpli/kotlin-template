package com.template.user.application.service

import com.template.common.result.Result
import com.template.user.application.dto.TokenResponse
import com.template.user.application.port.input.RefreshTokenCommand
import com.template.user.application.port.input.RefreshTokenUseCase
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 토큰 갱신 서비스 (Token Rotation).
 *
 * 1. refreshToken 해시 → Redis에서 조회
 * 2. 만료 확인 → RefreshTokenExpired
 * 3. userId로 사용자 조회
 * 4. 기존 Refresh Token 삭제 (Redis)
 * 5. 새 Access Token + Refresh Token 생성
 * 6. 새 Refresh Token을 Redis에 저장
 * 7. TokenResponse 반환
 */
@Service
@Transactional
class RefreshTokenService(
    private val userRepository: UserRepositoryPort,
    private val tokenProvider: TokenProviderPort,
    private val refreshTokenCache: RefreshTokenCachePort,
) : RefreshTokenUseCase {
    override fun execute(command: RefreshTokenCommand): Result<TokenResponse, AuthError> {
        // 1. 기존 토큰 검증
        val oldTokenHash = tokenProvider.hashRefreshToken(command.refreshToken)
        val oldToken =
            refreshTokenCache.findByTokenHash(oldTokenHash)
                ?: return Result.failure(AuthError.RefreshTokenNotFound)

        if (oldToken.isExpired()) return Result.failure(AuthError.RefreshTokenExpired)

        val user =
            userRepository.findById(oldToken.userId)
                ?: return Result.failure(AuthError.RefreshTokenNotFound)

        // 2. 기존 토큰 폐기
        refreshTokenCache.deleteByTokenHash(oldTokenHash)

        // 3. 새 토큰 발급
        val accessToken = tokenProvider.generateAccessToken(user.id, user.email.value, user.role)
        val newRawToken = tokenProvider.generateRefreshToken()
        val newTokenHash = tokenProvider.hashRefreshToken(newRawToken)

        val newRefreshToken =
            RefreshToken.rotateFrom(
                previous = oldToken,
                newTokenHash = newTokenHash,
                newExpiresAt = Instant.now().plusSeconds(tokenProvider.getRefreshTokenExpirationSeconds()),
            )
        refreshTokenCache.save(newRefreshToken)

        // 4. 응답
        return Result.success(
            TokenResponse(
                accessToken = accessToken,
                refreshToken = newRawToken,
                accessTokenExpiresIn = tokenProvider.getAccessTokenExpirationSeconds(),
                refreshTokenExpiresIn = tokenProvider.getRefreshTokenExpirationSeconds(),
            ),
        )
    }
}
