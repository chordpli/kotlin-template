package com.template.user.domain.model

import com.template.common.result.errorOrNull
import com.template.user.domain.error.AuthError
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("User 인증 비즈니스 로직")
class UserAuthTest {
    private fun createTestUser(
        status: UserStatus = UserStatus.ACTIVE,
        failedLoginAttempts: Int = 0,
        lockedUntil: Instant? = null,
    ): User =
        User.reconstitute(
            id =
                com.template.user.domain.vo.UserId
                    .from(1L),
            email = Email.of("test@example.com"),
            name = UserName.of("John", "Doe"),
            status = status,
            lastLoginAt = null,
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            failedLoginAttempts = failedLoginAttempts,
            lockedUntil = lockedUntil,
            createdAt = Instant.now(),
        )

    @Nested
    @DisplayName("canLogin()")
    inner class CanLogin {
        @Test
        fun `ACTIVE 상태에서 로그인 가능하다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)

            val result = user.canLogin()

            assertThat(result.isSuccess).isTrue()
        }

        @Test
        fun `PENDING_VERIFICATION 상태에서 로그인 가능하다`() {
            val user = createTestUser(status = UserStatus.PENDING_VERIFICATION)

            val result = user.canLogin()

            assertThat(result.isSuccess).isTrue()
        }

        @Test
        fun `SUSPENDED 상태에서 로그인 불가하다`() {
            val user = createTestUser(status = UserStatus.SUSPENDED)

            val result = user.canLogin()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.LoginNotAllowed::class.java)
        }

        @Test
        fun `DELETED 상태에서 로그인 불가하다`() {
            val user = createTestUser(status = UserStatus.DELETED)

            val result = user.canLogin()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.LoginNotAllowed::class.java)
        }

        @Test
        fun `SEC-07 - LOCKED 상태에서 잠금 시간이 남아있으면 로그인 불가하다`() {
            val futureTime = Instant.now().plusSeconds(60)
            val user =
                createTestUser(
                    status = UserStatus.LOCKED,
                    lockedUntil = futureTime,
                )

            val result = user.canLogin()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.AccountLocked::class.java)
        }

        @Test
        fun `SEC-08 - LOCKED 상태에서 잠금 시간이 지나면 자동 해제 후 로그인 가능하다`() {
            val pastTime = Instant.now().minusSeconds(60)
            val user =
                createTestUser(
                    status = UserStatus.LOCKED,
                    lockedUntil = pastTime,
                )

            val result = user.canLogin()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.ACTIVE)
            assertThat(user.failedLoginAttempts).isEqualTo(0)
            assertThat(user.lockedUntil).isNull()
        }
    }

    @Nested
    @DisplayName("recordLoginSuccess()")
    inner class RecordLoginSuccess {
        @Test
        fun `로그인 성공 시 실패 횟수가 초기화된다`() {
            val user =
                createTestUser(
                    status = UserStatus.ACTIVE,
                    failedLoginAttempts = 3,
                )

            user.recordLoginSuccess()

            assertThat(user.failedLoginAttempts).isEqualTo(0)
        }

        @Test
        fun `로그인 성공 시 lastLoginAt이 갱신된다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)
            val beforeLogin = user.lastLoginAt

            user.recordLoginSuccess()

            assertThat(user.lastLoginAt).isNotNull()
            assertThat(user.lastLoginAt).isNotEqualTo(beforeLogin)
        }

        @Test
        fun `로그인 성공 시 UserLoggedInEvent가 발행된다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)
            user.clearDomainEvents()

            user.recordLoginSuccess(deviceInfo = "Chrome/Mac")
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            assertThat(events[0]).isInstanceOf(com.template.user.domain.event.UserLoggedInEvent::class.java)
            val event = events[0] as com.template.user.domain.event.UserLoggedInEvent
            assertThat(event.userId).isEqualTo(user.id)
            assertThat(event.deviceInfo).isEqualTo("Chrome/Mac")
        }
    }

    @Nested
    @DisplayName("recordLoginFailure()")
    inner class RecordLoginFailure {
        @Test
        fun `로그인 실패 시 실패 횟수가 증가한다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)

            user.recordLoginFailure()

            assertThat(user.failedLoginAttempts).isEqualTo(1)
        }

        @Test
        fun `SEC-06 - 5회 연속 실패 시 계정이 잠긴다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)

            repeat(5) { user.recordLoginFailure() }

            assertThat(user.status).isEqualTo(UserStatus.LOCKED)
            assertThat(user.failedLoginAttempts).isEqualTo(5)
            assertThat(user.lockedUntil).isNotNull()

            val expectedLockTime = Instant.now().plusSeconds(User.LOCK_DURATION_MINUTES * 60)
            assertThat(user.lockedUntil).isBetween(
                expectedLockTime.minusSeconds(5),
                expectedLockTime.plusSeconds(5),
            )
        }

        @Test
        fun `SEC-06 - 5회 연속 실패 시 UserLockedEvent가 발행된다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)
            user.clearDomainEvents()

            repeat(5) { user.recordLoginFailure() }
            val events = user.domainEvents()

            assertThat(events.any { it is com.template.user.domain.event.UserLockedEvent }).isTrue()
            val lockedEvent = events.filterIsInstance<com.template.user.domain.event.UserLockedEvent>().first()
            assertThat(lockedEvent.userId).isEqualTo(user.id)
            assertThat(lockedEvent.failedAttempts).isEqualTo(5)
        }

        @Test
        fun `4회까지는 잠금되지 않는다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)

            repeat(4) { user.recordLoginFailure() }

            assertThat(user.status).isEqualTo(UserStatus.ACTIVE)
            assertThat(user.failedLoginAttempts).isEqualTo(4)
            assertThat(user.lockedUntil).isNull()
        }
    }

    @Nested
    @DisplayName("changePassword()")
    inner class ChangePassword {
        @Test
        fun `비밀번호 변경 시 해시가 교체된다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)
            val oldHash = user.passwordHash
            val newHash = HashedPassword.of("\$argon2id\$v=19\$m=65536,t=3,p=4\$newsalt\$newhash")

            user.changePassword(newHash)

            assertThat(user.passwordHash).isEqualTo(newHash)
            assertThat(user.passwordHash).isNotEqualTo(oldHash)
        }

        @Test
        fun `비밀번호 변경 시 UserPasswordChangedEvent가 발행된다`() {
            val user = createTestUser(status = UserStatus.ACTIVE)
            user.clearDomainEvents()
            val newHash = HashedPassword.of("\$argon2id\$v=19\$m=65536,t=3,p=4\$newsalt\$newhash")

            user.changePassword(newHash)
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            assertThat(events[0]).isInstanceOf(com.template.user.domain.event.UserPasswordChangedEvent::class.java)
            val event = events[0] as com.template.user.domain.event.UserPasswordChangedEvent
            assertThat(event.userId).isEqualTo(user.id)
        }
    }
}
