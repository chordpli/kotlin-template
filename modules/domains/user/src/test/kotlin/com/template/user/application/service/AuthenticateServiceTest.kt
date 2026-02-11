package com.template.user.application.service

import com.template.common.result.errorOrNull
import com.template.common.result.getOrNull
import com.template.user.application.port.input.AuthenticateCommand
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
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
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * AuthenticateService 단위 테스트.
 */
@DisplayName("AuthenticateService")
class AuthenticateServiceTest {
    private lateinit var userRepository: UserRepositoryPort
    private lateinit var passwordEncoder: PasswordEncoderPort
    private lateinit var tokenProvider: TokenProviderPort
    private lateinit var refreshTokenCache: RefreshTokenCachePort
    private lateinit var authenticateService: AuthenticateService

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        passwordEncoder = mockk()
        tokenProvider = mockk()
        refreshTokenCache = mockk()
        authenticateService =
            AuthenticateService(
                userRepository = userRepository,
                passwordEncoder = passwordEncoder,
                tokenProvider = tokenProvider,
                refreshTokenCache = refreshTokenCache,
            )
    }

    @Nested
    @DisplayName("로그인 성공")
    inner class LoginSuccess {
        @Test
        fun `유효한 이메일과 비밀번호로 로그인하면 TokenResponse를 반환한다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "password123"
            val user = createActiveUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)

            every { userRepository.findByEmail(email) } returns user
            every { passwordEncoder.matches(rawPassword, user.passwordHash.value) } returns true
            every { userRepository.save(any()) } returns user
            every { tokenProvider.generateAccessToken(user.id, email.value, user.role) } returns "access_token"
            every { tokenProvider.generateRefreshToken() } returns "refresh_token"
            every { tokenProvider.hashRefreshToken("refresh_token") } returns "hashed_refresh_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            val result = authenticateService.execute(command)

            // then
            assertThat(result.isSuccess).isTrue()
            val tokenResponse = result.getOrNull()!!
            assertThat(tokenResponse.accessToken).isEqualTo("access_token")
            assertThat(tokenResponse.refreshToken).isEqualTo("refresh_token")
            assertThat(tokenResponse.tokenType).isEqualTo("Bearer")
        }

        @Test
        fun `로그인 성공 시 실패 횟수가 초기화된다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "password123"
            val user = createActiveUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)
            val userSlot = slot<User>()

            every { userRepository.findByEmail(email) } returns user
            every { passwordEncoder.matches(rawPassword, user.passwordHash.value) } returns true
            every { userRepository.save(capture(userSlot)) } returns user
            every { tokenProvider.generateAccessToken(user.id, email.value, user.role) } returns "access_token"
            every { tokenProvider.generateRefreshToken() } returns "refresh_token"
            every { tokenProvider.hashRefreshToken("refresh_token") } returns "hashed_refresh_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            authenticateService.execute(command)

            // then
            verify { userRepository.save(any()) }
            assertThat(userSlot.captured.failedLoginAttempts).isEqualTo(0)
        }

        @Test
        fun `로그인 성공 시 Refresh Token이 Redis에 저장된다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "password123"
            val user = createActiveUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)

            every { userRepository.findByEmail(email) } returns user
            every { passwordEncoder.matches(rawPassword, user.passwordHash.value) } returns true
            every { userRepository.save(any()) } returns user
            every { tokenProvider.generateAccessToken(user.id, email.value, user.role) } returns "access_token"
            every { tokenProvider.generateRefreshToken() } returns "refresh_token"
            every { tokenProvider.hashRefreshToken("refresh_token") } returns "hashed_refresh_token"
            every { tokenProvider.getAccessTokenExpirationSeconds() } returns 1800L
            every { tokenProvider.getRefreshTokenExpirationSeconds() } returns 1209600L
            justRun { refreshTokenCache.save(any()) }

            // when
            authenticateService.execute(command)

            // then
            verify { refreshTokenCache.save(any<RefreshToken>()) }
        }
    }

    @Nested
    @DisplayName("로그인 실패")
    inner class LoginFailure {
        @Test
        fun `SEC-04 - 존재하지 않는 이메일로 로그인하면 InvalidCredentials를 반환한다`() {
            // given
            val email = Email.of("nonexistent@example.com")
            val command = AuthenticateCommand(email.value, "password123")

            every { userRepository.findByEmail(email) } returns null

            // when
            val result = authenticateService.execute(command)

            // then
            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isInstanceOf(AuthError.InvalidCredentials::class.java)
        }

        @Test
        fun `SEC-05 - 틀린 비밀번호로 로그인하면 InvalidCredentials를 반환한다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "wrongPassword"
            val user = createActiveUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)

            every { userRepository.findByEmail(email) } returns user
            every { passwordEncoder.matches(rawPassword, user.passwordHash.value) } returns false
            every { userRepository.save(any()) } returns user

            // when
            val result = authenticateService.execute(command)

            // then
            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isInstanceOf(AuthError.InvalidCredentials::class.java)
        }

        @Test
        fun `SEC-05 - 비밀번호 틀리면 recordLoginFailure()가 호출된다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "wrongPassword"
            val user = createActiveUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)

            every { userRepository.findByEmail(email) } returns user
            every { passwordEncoder.matches(rawPassword, user.passwordHash.value) } returns false
            every { userRepository.save(any()) } returns user

            // when
            authenticateService.execute(command)

            // then
            verify { userRepository.save(any()) }
        }

        @Test
        fun `SEC-07 - 잠긴 계정으로 로그인하면 AccountLocked를 반환한다`() {
            // given
            val email = Email.of("user@example.com")
            val rawPassword = "password123"
            val user = createLockedUser(email)
            val command = AuthenticateCommand(email.value, rawPassword)

            every { userRepository.findByEmail(email) } returns user

            // when
            val result = authenticateService.execute(command)

            // then
            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isInstanceOf(AuthError.AccountLocked::class.java)
        }
    }

    private fun createActiveUser(email: Email): User =
        User.reconstitute(
            id = UserId.generate(),
            email = email,
            name = UserName.of("John", "Doe"),
            status = UserStatus.ACTIVE,
            lastLoginAt = null,
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            failedLoginAttempts = 0,
            lockedUntil = null,
            createdAt = Instant.now(),
        )

    private fun createLockedUser(email: Email): User =
        User.reconstitute(
            id = UserId.generate(),
            email = email,
            name = UserName.of("John", "Doe"),
            status = UserStatus.LOCKED,
            lastLoginAt = null,
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            failedLoginAttempts = 5,
            lockedUntil = Instant.now().plusSeconds(1800),
            createdAt = Instant.now(),
        )
}
