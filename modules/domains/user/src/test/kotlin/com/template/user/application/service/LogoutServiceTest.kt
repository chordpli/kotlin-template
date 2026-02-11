package com.template.user.application.service

import com.template.user.application.port.input.LogoutCommand
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.domain.vo.UserId
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * LogoutService 단위 테스트.
 */
@DisplayName("LogoutService")
class LogoutServiceTest {
    private lateinit var tokenProvider: TokenProviderPort
    private lateinit var refreshTokenCache: RefreshTokenCachePort
    private lateinit var logoutService: LogoutService

    @BeforeEach
    fun setUp() {
        tokenProvider = mockk()
        refreshTokenCache = mockk()
        logoutService =
            LogoutService(
                tokenProvider = tokenProvider,
                refreshTokenCache = refreshTokenCache,
            )
    }

    @Nested
    @DisplayName("단일 디바이스 로그아웃")
    inner class SingleDeviceLogout {
        @Test
        fun `refreshToken으로 해당 디바이스만 로그아웃한다`() {
            // given
            val userId = UserId.generate()
            val rawRefreshToken = "refresh_token_to_logout"
            val tokenHash = "hashed_token"
            val command =
                LogoutCommand(
                    userId = userId,
                    refreshToken = rawRefreshToken,
                    allDevices = false,
                )

            every { tokenProvider.hashRefreshToken(rawRefreshToken) } returns tokenHash
            justRun { refreshTokenCache.deleteByTokenHash(tokenHash) }

            // when
            val result = logoutService.execute(command)

            // then
            assertThat(result.isSuccess).isTrue()
            verify { tokenProvider.hashRefreshToken(rawRefreshToken) }
            verify { refreshTokenCache.deleteByTokenHash(tokenHash) }
            verify(exactly = 0) { refreshTokenCache.deleteAllByUserId(userId) }
        }
    }

    @Nested
    @DisplayName("전체 디바이스 로그아웃")
    inner class AllDevicesLogout {
        @Test
        fun `allDevices=true이면 모든 Refresh Token을 삭제한다`() {
            // given
            val userId = UserId.generate()
            val command =
                LogoutCommand(
                    userId = userId,
                    refreshToken = null,
                    allDevices = true,
                )

            justRun { refreshTokenCache.deleteAllByUserId(userId) }

            // when
            val result = logoutService.execute(command)

            // then
            assertThat(result.isSuccess).isTrue()
            verify { refreshTokenCache.deleteAllByUserId(userId) }
            verify(exactly = 0) { refreshTokenCache.deleteByTokenHash(any()) }
        }

        @Test
        fun `allDevices=true일 때 refreshToken이 있어도 무시하고 모든 토큰을 삭제한다`() {
            // given
            val userId = UserId.generate()
            val command =
                LogoutCommand(
                    userId = userId,
                    refreshToken = "some_token",
                    allDevices = true,
                )

            justRun { refreshTokenCache.deleteAllByUserId(userId) }

            // when
            val result = logoutService.execute(command)

            // then
            assertThat(result.isSuccess).isTrue()
            verify { refreshTokenCache.deleteAllByUserId(userId) }
            verify(exactly = 0) { tokenProvider.hashRefreshToken(any()) }
            verify(exactly = 0) { refreshTokenCache.deleteByTokenHash(any()) }
        }
    }
}
