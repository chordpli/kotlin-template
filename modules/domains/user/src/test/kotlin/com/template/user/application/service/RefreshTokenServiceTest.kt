package com.template.user.application.service

import com.template.common.result.errorOrNull
import com.template.common.result.getOrNull
import com.template.user.application.port.input.RefreshTokenCommand
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.RefreshTokenId
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * RefreshTokenService 단위 테스트.
 */
@DisplayName("RefreshTokenService")
class RefreshTokenServiceTest {
    private lateinit var userRepository: UserRepositoryPort
    private lateinit var tokenProvider: TokenProviderPort
    private lateinit var refreshTokenCache: RefreshTokenCachePort
    private lateinit var refreshTokenService: RefreshTokenService

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        tokenProvider = mockk()
        refreshTokenCache = mockk()
        refreshTokenService =
            RefreshTokenService(
                userRepository = userRepository,
                tokenProvider = tokenProvider,
                refreshTokenCache = refreshTokenCache,
            )
    }

    @Nested
    @DisplayName("토큰 갱신 성공")
    inner class RefreshSuccess {
        @Test
        fun `SEC-13 - 유효한 Refresh Token으로 새 토큰 쌍을 발급한다`() {
            // given
            val rawRefreshToken = "valid_refresh_token"
            val tokenHash = "hashed_token"
            val userId = UserId.generate()
            val user = createActiveUser(userId)
            val storedRefreshToken = createRefreshToken(userId, tokenHash)
            val command = RefreshTokenCommand(rawRefreshToken)

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            every { refreshTokenCache.findByTokenHash(tokenHash) } returns storedRefreshToken
            every { userRepository.findById(userId) } returns user
            justRun { refreshTokenCache.deleteByTokenHash(tokenHash) }
            every { tokenProvider.generateAccessToken(userId, user.email.value, user.role) } returns "new_access_token"
            every { tokenProvider.generateRefreshToken() } returns "new_refresh_token"
            every { tokenProvider.hashRefreshToken("new_refresh_token") } returns "new_hashed_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            val result = refreshTokenService.execute(command)

            // then
            assertThat(result.isSuccess).isTrue()
            val tokenResponse = result.getOrNull()!!
            assertThat(tokenResponse.accessToken).isEqualTo("new_access_token")
            assertThat(tokenResponse.refreshToken).isEqualTo("new_refresh_token")
            assertThat(tokenResponse.tokenType).isEqualTo("Bearer")
        }

        @Test
        fun `SEC-13 - 갱신 시 기존 Refresh Token이 삭제된다`() {
            // given
            val rawRefreshToken = "valid_refresh_token"
            val tokenHash = "hashed_token"
            val userId = UserId.generate()
            val user = createActiveUser(userId)
            val storedRefreshToken = createRefreshToken(userId, tokenHash)
            val command = RefreshTokenCommand(rawRefreshToken)

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            every { refreshTokenCache.findByTokenHash(tokenHash) } returns storedRefreshToken
            every { userRepository.findById(userId) } returns user
            justRun { refreshTokenCache.deleteByTokenHash(tokenHash) }
            every { tokenProvider.generateAccessToken(userId, user.email.value, user.role) } returns "new_access_token"
            every { tokenProvider.generateRefreshToken() } returns "new_refresh_token"
            every { tokenProvider.hashRefreshToken("new_refresh_token") } returns "new_hashed_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            refreshTokenService.execute(command)

            // then
            verify { refreshTokenCache.deleteByTokenHash(tokenHash) }
        }

        @Test
        fun `SEC-13 - 갱신 시 새 Refresh Token이 저장된다`() {
            // given
            val rawRefreshToken = "valid_refresh_token"
            val tokenHash = "hashed_token"
            val userId = UserId.generate()
            val user = createActiveUser(userId)
            val storedRefreshToken = createRefreshToken(userId, tokenHash)
            val command = RefreshTokenCommand(rawRefreshToken)

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            every { refreshTokenCache.findByTokenHash(tokenHash) } returns storedRefreshToken
            every { userRepository.findById(userId) } returns user
            justRun { refreshTokenCache.deleteByTokenHash(tokenHash) }
            every { tokenProvider.generateAccessToken(userId, user.email.value, user.role) } returns "new_access_token"
            every { tokenProvider.generateRefreshToken() } returns "new_refresh_token"
            every { tokenProvider.hashRefreshToken("new_refresh_token") } returns "new_hashed_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            refreshTokenService.execute(command)

            // then
            verify { refreshTokenCache.save(any<RefreshToken>()) }
        }
    }

    @Nested
    @DisplayName("토큰 갱신 실패")
    inner class RefreshFailure {
        @Test
        fun `SEC-14 - 폐기된 Refresh Token으로 갱신하면 RefreshTokenNotFound를 반환한다`() {
            // given
            val rawRefreshToken = "revoked_refresh_token"
            val tokenHash = "hashed_token"
            val command = RefreshTokenCommand(rawRefreshToken)

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            every { refreshTokenCache.findByTokenHash(tokenHash) } returns null

            // when
            val result = refreshTokenService.execute(command)

            // then
            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isInstanceOf(AuthError.RefreshTokenNotFound::class.java)
        }

        @Test
        fun `SEC-15 - 만료된 Refresh Token으로 갱신하면 RefreshTokenExpired를 반환한다`() {
            // given
            val rawRefreshToken = "expired_refresh_token"
            val tokenHash = "hashed_token"
            val userId = UserId.generate()
            val expiredRefreshToken = createExpiredRefreshToken(userId, tokenHash)
            val command = RefreshTokenCommand(rawRefreshToken)

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            every { refreshTokenCache.findByTokenHash(tokenHash) } returns expiredRefreshToken

            // when
            val result = refreshTokenService.execute(command)

            // then
            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isInstanceOf(AuthError.RefreshTokenExpired::class.java)
        }
    }

    private fun createActiveUser(userId: UserId): User =
        User.reconstitute(
            id = userId,
            email = Email.of("user@example.com"),
            name = UserName.of("John", "Doe"),
            status = UserStatus.ACTIVE,
            lastLoginAt = null,
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            failedLoginAttempts = 0,
            lockedUntil = null,
            createdAt = Instant.now(),
        )

    private fun createRefreshToken(
        userId: UserId,
        tokenHash: String,
    ): RefreshToken =
        RefreshToken(
            id = RefreshTokenId.generate(),
            userId = userId,
            tokenHash = tokenHash,
            deviceInfo = "Chrome on Windows",
            expiresAt = Instant.now().plusSeconds(1209600), // 14 days
            createdAt = Instant.now(),
        )

    private fun createExpiredRefreshToken(
        userId: UserId,
        tokenHash: String,
    ): RefreshToken =
        RefreshToken(
            id = RefreshTokenId.generate(),
            userId = userId,
            tokenHash = tokenHash,
            deviceInfo = "Chrome on Windows",
            expiresAt = Instant.now().minusSeconds(3600), // Expired 1 hour ago
            createdAt = Instant.now().minusSeconds(3600),
        )
}
