package com.template.user.domain.vo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

@DisplayName("UserStatus Enum")
class UserStatusTest {
    @Nested
    @DisplayName("canLogin()")
    inner class CanLogin {
        @Test
        fun `ACTIVE should allow login`() {
            assertThat(UserStatus.ACTIVE.canLogin()).isTrue()
        }

        @ParameterizedTest
        @EnumSource(
            value = UserStatus::class,
            names = ["INACTIVE", "SUSPENDED", "DELETED", "LOCKED"],
        )
        fun `non-active statuses should not allow login`(status: UserStatus) {
            assertThat(status.canLogin()).isFalse()
        }
    }

    @Nested
    @DisplayName("canBeActivated()")
    inner class CanBeActivated {
        @Test
        fun `PENDING_VERIFICATION can be activated`() {
            assertThat(UserStatus.PENDING_VERIFICATION.canBeActivated()).isTrue()
        }

        @Test
        fun `INACTIVE can be activated`() {
            assertThat(UserStatus.INACTIVE.canBeActivated()).isTrue()
        }

        @ParameterizedTest
        @EnumSource(
            value = UserStatus::class,
            names = ["ACTIVE", "SUSPENDED", "DELETED"],
        )
        fun `other statuses cannot be activated`(status: UserStatus) {
            assertThat(status.canBeActivated()).isFalse()
        }
    }

    @Nested
    @DisplayName("canBeDeactivated()")
    inner class CanBeDeactivated {
        @Test
        fun `ACTIVE can be deactivated`() {
            assertThat(UserStatus.ACTIVE.canBeDeactivated()).isTrue()
        }

        @ParameterizedTest
        @EnumSource(
            value = UserStatus::class,
            names = ["PENDING_VERIFICATION", "INACTIVE", "SUSPENDED", "DELETED"],
        )
        fun `non-active statuses cannot be deactivated`(status: UserStatus) {
            assertThat(status.canBeDeactivated()).isFalse()
        }
    }

    @Nested
    @DisplayName("canBeSuspended()")
    inner class CanBeSuspended {
        @Test
        fun `ACTIVE can be suspended`() {
            assertThat(UserStatus.ACTIVE.canBeSuspended()).isTrue()
        }

        @Test
        fun `INACTIVE can be suspended`() {
            assertThat(UserStatus.INACTIVE.canBeSuspended()).isTrue()
        }

        @ParameterizedTest
        @EnumSource(
            value = UserStatus::class,
            names = ["PENDING_VERIFICATION", "SUSPENDED", "DELETED"],
        )
        fun `other statuses cannot be suspended`(status: UserStatus) {
            assertThat(status.canBeSuspended()).isFalse()
        }
    }

    @Nested
    @DisplayName("status values")
    inner class StatusValues {
        @Test
        fun `should have 6 status values`() {
            assertThat(UserStatus.entries).hasSize(6)
        }

        @Test
        fun `should contain expected statuses`() {
            assertThat(UserStatus.entries).containsExactlyInAnyOrder(
                UserStatus.PENDING_VERIFICATION,
                UserStatus.ACTIVE,
                UserStatus.INACTIVE,
                UserStatus.SUSPENDED,
                UserStatus.DELETED,
                UserStatus.LOCKED,
            )
        }
    }

    @Nested
    @DisplayName("state machine invariants")
    inner class StateMachineInvariants {
        @Test
        fun `PENDING_VERIFICATION should be initial state with limited transitions`() {
            val status = UserStatus.PENDING_VERIFICATION

            assertThat(status.canLogin()).isTrue()
            assertThat(status.canBeActivated()).isTrue()
            assertThat(status.canBeDeactivated()).isFalse()
            assertThat(status.canBeSuspended()).isFalse()
        }

        @Test
        fun `ACTIVE should be fully operational state`() {
            val status = UserStatus.ACTIVE

            assertThat(status.canLogin()).isTrue()
            assertThat(status.canBeActivated()).isFalse()
            assertThat(status.canBeDeactivated()).isTrue()
            assertThat(status.canBeSuspended()).isTrue()
        }

        @Test
        fun `DELETED should be terminal state`() {
            val status = UserStatus.DELETED

            assertThat(status.canLogin()).isFalse()
            assertThat(status.canBeActivated()).isFalse()
            assertThat(status.canBeDeactivated()).isFalse()
            assertThat(status.canBeSuspended()).isFalse()
        }
    }
}
