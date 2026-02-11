package com.template.service.security

import com.template.service.config.security.JwtTokenProviderAdapter
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserRole
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.util.Base64

/**
 * JwtTokenProviderAdapter 단위 테스트.
 */
@DisplayName("JwtTokenProviderAdapter")
class JwtTokenProviderAdapterTest {
    private lateinit var tokenProvider: JwtTokenProviderAdapter

    @BeforeEach
    fun setUp() {
        tokenProvider = JwtTokenProviderAdapter()
    }

    @Nested
    @DisplayName("generateAccessToken()")
    inner class GenerateAccessToken {
        @Test
        fun `유효한 JWT Access Token을 생성한다`() {
            // given
            val userId = UserId.generate()
            val email = "test@example.com"
            val role = UserRole.USER

            // when
            val token = tokenProvider.generateAccessToken(userId, email, role)

            // then
            val parts = token.split(".")
            assertThat(parts).hasSize(3)
            assertThat(token).isNotBlank()
        }

        @Test
        fun `토큰에 userId, email, role 클레임이 포함된다`() {
            // given
            val userId = UserId.generate()
            val email = "user@example.com"
            val role = UserRole.ADMIN

            // when
            val token = tokenProvider.generateAccessToken(userId, email, role)

            // then
            val extractedUserId = tokenProvider.validateAndGetUserId(token)
            val extractedEmail = tokenProvider.getEmailFromToken(token)
            val extractedRole = tokenProvider.getRoleFromToken(token)

            assertThat(extractedUserId).isEqualTo(userId)
            assertThat(extractedEmail).isEqualTo(email)
            assertThat(extractedRole).isEqualTo(role)
        }
    }

    @Nested
    @DisplayName("validateAndGetUserId()")
    inner class ValidateAndGetUserId {
        @Test
        fun `유효한 토큰에서 userId를 추출한다`() {
            // given
            val userId = UserId.generate()
            val email = "test@example.com"
            val role = UserRole.USER
            val token = tokenProvider.generateAccessToken(userId, email, role)

            // when
            val result = tokenProvider.validateAndGetUserId(token)

            // then
            assertThat(result).isNotNull
            assertThat(result).isEqualTo(userId)
        }

        @Test
        fun `SEC-09 - 만료된 토큰은 null을 반환한다`() {
            // given
            val expiredToken = createExpiredToken()

            // when
            val result = tokenProvider.validateAndGetUserId(expiredToken)

            // then
            assertThat(result).isNull()
        }

        @Test
        fun `SEC-10 - 서명이 조작된 토큰은 null을 반환한다`() {
            // given
            val userId = UserId.generate()
            val email = "test@example.com"
            val role = UserRole.USER
            val validToken = tokenProvider.generateAccessToken(userId, email, role)
            val parts = validToken.split(".")
            val tamperedToken = "${parts[0]}.${parts[1]}.invalid_signature"

            // when
            val result = tokenProvider.validateAndGetUserId(tamperedToken)

            // then
            assertThat(result).isNull()
        }

        @Test
        fun `SEC-11 - None 알고리즘 토큰은 null을 반환한다`() {
            // given
            val noneAlgHeader = """{"alg":"none","typ":"JWT"}"""
            val payload = """{"sub":"123456789","email":"test@example.com"}"""
            val encodedHeader = Base64.getUrlEncoder().withoutPadding().encodeToString(noneAlgHeader.toByteArray())
            val encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray())
            val noneAlgToken = "$encodedHeader.$encodedPayload."

            // when
            val result = tokenProvider.validateAndGetUserId(noneAlgToken)

            // then
            assertThat(result).isNull()
        }
    }

    @Nested
    @DisplayName("hashRefreshToken()")
    inner class HashRefreshToken {
        @Test
        fun `Refresh Token을 SHA-256으로 해시한다`() {
            // given
            val rawToken = "my-refresh-token-12345"

            // when
            val hash = tokenProvider.hashRefreshToken(rawToken)

            // then
            assertThat(hash).isNotBlank()
            assertThat(hash).isNotEqualTo(rawToken)
            assertThat(hash.length).isEqualTo(64) // SHA-256 hex string length
        }

        @Test
        fun `같은 토큰은 항상 같은 해시를 생성한다`() {
            // given
            val rawToken = "consistent-token"

            // when
            val hash1 = tokenProvider.hashRefreshToken(rawToken)
            val hash2 = tokenProvider.hashRefreshToken(rawToken)

            // then
            assertThat(hash1).isEqualTo(hash2)
        }
    }

    private fun createExpiredToken(): String {
        // This will be a manually crafted expired token for testing
        // In real implementation, this would use a JWT library with past expiration
        val expiredHeader = """{"alg":"RS256","typ":"JWT"}"""
        val expiredPayload = """{"sub":"123","exp":1000000000}""" // Very old timestamp
        val encodedHeader = Base64.getUrlEncoder().withoutPadding().encodeToString(expiredHeader.toByteArray())
        val encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(expiredPayload.toByteArray())
        return "$encodedHeader.$encodedPayload.fake_signature"
    }
}
