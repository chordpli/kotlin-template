package com.template.user.domain.model

import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("RefreshToken 도메인 모델")
class RefreshTokenTest {
    private val testUserId = UserId.from(1L)

    @Nested
    @DisplayName("create()")
    inner class Create {
        @Test
        fun `새 Refresh Token을 생성할 수 있다`() {
            val expiresAt = Instant.now().plusSeconds(3600)

            val token =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken123",
                    deviceInfo = "Chrome/Mac",
                    expiresAt = expiresAt,
                )

            assertThat(token.id.value).isGreaterThan(0)
            assertThat(token.userId).isEqualTo(testUserId)
            assertThat(token.tokenHash).isEqualTo("hashedToken123")
            assertThat(token.deviceInfo).isEqualTo("Chrome/Mac")
            assertThat(token.expiresAt).isEqualTo(expiresAt)
        }

        @Test
        fun `생성 시 createdAt이 현재 시간으로 설정된다`() {
            val beforeCreate = Instant.now()
            val token =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken123",
                    deviceInfo = null,
                    expiresAt = Instant.now().plusSeconds(3600),
                )
            val afterCreate = Instant.now()

            assertThat(token.createdAt).isBetween(beforeCreate, afterCreate)
        }
    }

    @Nested
    @DisplayName("rotateFrom()")
    inner class RotateFrom {
        @Test
        fun `SEC-13 - 기존 토큰에서 새 토큰을 회전 생성할 수 있다`() {
            val previousToken =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "oldHash",
                    deviceInfo = "Chrome/Mac",
                    expiresAt = Instant.now().plusSeconds(3600),
                )
            val newExpiresAt = Instant.now().plusSeconds(7200)

            val rotatedToken =
                RefreshToken.rotateFrom(
                    previous = previousToken,
                    newTokenHash = "newHash",
                    newExpiresAt = newExpiresAt,
                )

            assertThat(rotatedToken.id).isNotEqualTo(previousToken.id)
            assertThat(rotatedToken.tokenHash).isEqualTo("newHash")
            assertThat(rotatedToken.tokenHash).isNotEqualTo(previousToken.tokenHash)
            assertThat(rotatedToken.userId).isEqualTo(previousToken.userId)
            assertThat(rotatedToken.deviceInfo).isEqualTo(previousToken.deviceInfo)
            assertThat(rotatedToken.expiresAt).isEqualTo(newExpiresAt)
        }

        @Test
        fun `회전 생성 시 디바이스 정보가 유지된다`() {
            val previousToken =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "oldHash",
                    deviceInfo = "Firefox/Windows",
                    expiresAt = Instant.now().plusSeconds(3600),
                )

            val rotatedToken =
                RefreshToken.rotateFrom(
                    previous = previousToken,
                    newTokenHash = "newHash",
                    newExpiresAt = Instant.now().plusSeconds(7200),
                )

            assertThat(rotatedToken.deviceInfo).isEqualTo(previousToken.deviceInfo)
            assertThat(rotatedToken.deviceInfo).isEqualTo("Firefox/Windows")
        }
    }

    @Nested
    @DisplayName("isExpired()")
    inner class IsExpired {
        @Test
        fun `SEC-15 - 만료 시간이 지난 토큰은 만료로 판단한다`() {
            val expiredToken =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken",
                    deviceInfo = null,
                    expiresAt = Instant.now().minusSeconds(60),
                )

            assertThat(expiredToken.isExpired()).isTrue()
        }

        @Test
        fun `만료 시간이 남은 토큰은 유효하다`() {
            val validToken =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken",
                    deviceInfo = null,
                    expiresAt = Instant.now().plusSeconds(3600),
                )

            assertThat(validToken.isExpired()).isFalse()
        }
    }

    @Nested
    @DisplayName("ttlSeconds()")
    inner class TtlSeconds {
        @Test
        fun `남은 TTL을 초 단위로 계산한다`() {
            val token =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken",
                    deviceInfo = null,
                    expiresAt = Instant.now().plusSeconds(3600),
                )

            val ttl = token.ttlSeconds()

            assertThat(ttl).isGreaterThan(0)
            assertThat(ttl).isLessThanOrEqualTo(3600)
        }

        @Test
        fun `만료된 토큰의 TTL은 0이다`() {
            val expiredToken =
                RefreshToken.create(
                    userId = testUserId,
                    tokenHash = "hashedToken",
                    deviceInfo = null,
                    expiresAt = Instant.now().minusSeconds(60),
                )

            assertThat(expiredToken.ttlSeconds()).isEqualTo(0)
        }
    }
}
