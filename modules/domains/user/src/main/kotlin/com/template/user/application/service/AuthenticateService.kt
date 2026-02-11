package com.template.user.application.service

import com.template.common.result.Result
import com.template.common.result.onFailure
import com.template.user.application.dto.TokenResponse
import com.template.user.application.port.input.AuthenticateCommand
import com.template.user.application.port.input.AuthenticateUseCase
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.vo.Email
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 사용자 인증(로그인) 서비스.
 *
 * 1. 이메일로 사용자 조회 (없으면 InvalidCredentials)
 * 2. 계정 잠금 상태 확인 (User.canLogin())
 * 3. 비밀번호 검증 (PasswordEncoderPort.matches())
 * 4. Access Token + Refresh Token 생성
 * 5. Refresh Token을 Redis에 저장 (RefreshTokenCachePort.save())
 * 6. TokenResponse 반환
 */
@Service
@Transactional
class AuthenticateService(
    private val userRepository: UserRepositoryPort,
    private val passwordEncoder: PasswordEncoderPort,
    private val tokenProvider: TokenProviderPort,
    private val refreshTokenCache: RefreshTokenCachePort,
) : AuthenticateUseCase {
    override fun execute(command: AuthenticateCommand): Result<TokenResponse, AuthError> {
        val email = Email.of(command.email)

        val user =
            userRepository.findByEmail(email) ?: return Result.failure(AuthError.InvalidCredentials)

        user.canLogin().onFailure { return Result.failure(it) }

        if (!passwordEncoder.matches(command.password, user.passwordHash.value)) {
            user.recordLoginFailure()
            userRepository.save(user)
            return Result.failure(AuthError.InvalidCredentials)
        }

        user.recordLoginSuccess()
        userRepository.save(user)

        val accessToken = tokenProvider.generateAccessToken(user.id, email.value, user.role)
        val refreshTokenValue = tokenProvider.generateRefreshToken()
        val hashedRefreshToken = tokenProvider.hashRefreshToken(refreshTokenValue)

        RefreshToken
            .create(
                userId = user.id,
                tokenHash = hashedRefreshToken,
                deviceInfo = null,
                expiresAt = Instant.now().plusSeconds(tokenProvider.getRefreshTokenExpirationSeconds()),
            ).also { refreshTokenCache.save(it) }

        return Result.success(
            TokenResponse(
                accessToken = accessToken,
                refreshToken = refreshTokenValue,
                accessTokenExpiresIn = tokenProvider.getAccessTokenExpirationSeconds(),
                refreshTokenExpiresIn = tokenProvider.getRefreshTokenExpirationSeconds(),
            ),
        )
    }
}
