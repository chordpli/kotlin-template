package com.template.user.domain.event

import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("인증 도메인 이벤트")
class AuthEventTest {
    private val testUserId = UserId.from(1L)

    @Nested
    @DisplayName("UserLoggedInEvent")
    inner class LoggedIn {
        @Test
        fun `로그인 이벤트에 디바이스 정보를 포함한다`() {
            val deviceInfo = "Mozilla/5.0 (iPhone; CPU iPhone OS 14_0)"
            val event = UserLoggedInEvent(testUserId, deviceInfo)

            assertThat(event.userId).isEqualTo(testUserId)
            assertThat(event.deviceInfo).isEqualTo(deviceInfo)
        }

        @Test
        fun `aggregateType이 User이다`() {
            val event = UserLoggedInEvent(testUserId, null)

            assertThat(event.aggregateType).isEqualTo("User")
        }
    }

    @Nested
    @DisplayName("UserLockedEvent")
    inner class Locked {
        @Test
        fun `잠금 이벤트에 실패 횟수를 포함한다`() {
            val failedAttempts = 5
            val event = UserLockedEvent(testUserId, failedAttempts)

            assertThat(event.userId).isEqualTo(testUserId)
            assertThat(event.failedAttempts).isEqualTo(failedAttempts)
        }
    }

    @Nested
    @DisplayName("UserLoggedOutEvent")
    inner class LoggedOut {
        @Test
        fun `로그아웃 이벤트에 allDevices 플래그를 포함한다`() {
            val eventSingleDevice = UserLoggedOutEvent(testUserId, allDevices = false)
            val eventAllDevices = UserLoggedOutEvent(testUserId, allDevices = true)

            assertThat(eventSingleDevice.userId).isEqualTo(testUserId)
            assertThat(eventSingleDevice.allDevices).isFalse()
            assertThat(eventAllDevices.allDevices).isTrue()
        }
    }

    @Nested
    @DisplayName("UserPasswordChangedEvent")
    inner class PasswordChanged {
        @Test
        fun `비밀번호 변경 이벤트를 생성할 수 있다`() {
            val event = UserPasswordChangedEvent(testUserId)

            assertThat(event.userId).isEqualTo(testUserId)
            assertThat(event.aggregateType).isEqualTo("User")
        }
    }
}
