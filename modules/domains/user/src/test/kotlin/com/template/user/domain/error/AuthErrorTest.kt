package com.template.user.domain.error

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("AuthError 봉인된 계층 구조")
class AuthErrorTest {
    @Nested
    @DisplayName("InvalidCredentials")
    inner class InvalidCredentials {
        @Test
        fun `SEC-04,05 - User Enumeration 방지 메시지를 사용한다`() {
            val error = AuthError.InvalidCredentials

            assertThat(error.message).isEqualTo("Invalid email or password")
        }

        @Test
        fun `에러 코드가 올바르다`() {
            val error = AuthError.InvalidCredentials

            assertThat(error.code).isEqualTo("AUTH_INVALID_CREDENTIALS")
        }
    }

    @Nested
    @DisplayName("AccountLocked")
    inner class AccountLocked {
        @Test
        fun `SEC-06 - 잠금 시간 정보를 포함한다`() {
            val userId =
                com.template.user.domain.vo.UserId
                    .from(1L)
            val lockedUntil =
                java.time.Instant
                    .now()
                    .plusSeconds(3600)
            val error = AuthError.AccountLocked(userId, lockedUntil)

            assertThat(error.userId).isEqualTo(userId)
            assertThat(error.lockedUntil).isEqualTo(lockedUntil)
            assertThat(error.code).isEqualTo("AUTH_ACCOUNT_LOCKED")
        }
    }

    @Nested
    @DisplayName("WeakPassword")
    inner class WeakPassword {
        @Test
        fun `SEC-02 - 비밀번호 복잡도 미충족 사유를 포함한다`() {
            val reason = "Password must be at least 8 characters"
            val error = AuthError.WeakPassword(reason)

            assertThat(error.reason).isEqualTo(reason)
            assertThat(error.code).isEqualTo("AUTH_WEAK_PASSWORD")
            assertThat(error.message).contains(reason)
        }
    }
}
