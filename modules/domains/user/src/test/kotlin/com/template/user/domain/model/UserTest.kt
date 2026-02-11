package com.template.user.domain.model

import com.template.common.result.errorOrNull
import com.template.user.domain.error.UserError
import com.template.user.domain.event.UserCreatedEvent
import com.template.user.domain.event.UserDeletedEvent
import com.template.user.domain.event.UserEmailChangedEvent
import com.template.user.domain.event.UserStatusChangedEvent
import com.template.user.domain.event.UserUpdatedEvent
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("User Aggregate")
class UserTest {
    private fun createTestUser(
        email: String = "test@example.com",
        firstName: String = "John",
        lastName: String = "Doe",
    ): User =
        User.create(
            email = Email.of(email),
            name = UserName.of(firstName, lastName),
            passwordHash = HashedPassword.dummy(),
        )

    @Nested
    @DisplayName("create()")
    inner class Create {
        @Test
        fun `should create user with PENDING_VERIFICATION status`() {
            val user = createTestUser()

            assertThat(user.status).isEqualTo(UserStatus.PENDING_VERIFICATION)
            assertThat(user.email.value).isEqualTo("test@example.com")
            assertThat(user.name.firstName).isEqualTo("John")
            assertThat(user.name.lastName).isEqualTo("Doe")
            assertThat(user.lastLoginAt).isNull()
        }

        @Test
        fun `should generate unique UserId`() {
            val user1 = createTestUser(email = "user1@example.com")
            val user2 = createTestUser(email = "user2@example.com")

            assertThat(user1.id).isNotEqualTo(user2.id)
            assertThat(user1.id.value).isGreaterThan(0)
        }

        @Test
        fun `should register UserCreatedEvent`() {
            val user = createTestUser()
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            assertThat(events[0]).isInstanceOf(UserCreatedEvent::class.java)

            val event = events[0] as UserCreatedEvent
            assertThat(event.userId).isEqualTo(user.id)
            assertThat(event.email).isEqualTo(user.email)
        }
    }

    @Nested
    @DisplayName("activate()")
    inner class Activate {
        @Test
        fun `should activate user from PENDING_VERIFICATION`() {
            val user = createTestUser()
            user.clearDomainEvents()

            val result = user.activate()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.ACTIVE)
        }

        @Test
        fun `should activate user from INACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.deactivate()
            user.clearDomainEvents()

            val result = user.activate()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.ACTIVE)
        }

        @Test
        fun `should register UserStatusChangedEvent on activation`() {
            val user = createTestUser()
            user.clearDomainEvents()

            user.activate()
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            assertThat(events[0]).isInstanceOf(UserStatusChangedEvent::class.java)

            val event = events[0] as UserStatusChangedEvent
            assertThat(event.oldStatus).isEqualTo(UserStatus.PENDING_VERIFICATION)
            assertThat(event.newStatus).isEqualTo(UserStatus.ACTIVE)
        }

        @Test
        fun `should fail when already ACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.clearDomainEvents()

            val result = user.activate()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(UserError.InvalidStatusTransition::class.java)
        }

        @Test
        fun `should fail when SUSPENDED`() {
            val user = createTestUser()
            user.activate()
            user.suspend()
            user.clearDomainEvents()

            val result = user.activate()

            assertThat(result.isFailure).isTrue()
        }
    }

    @Nested
    @DisplayName("deactivate()")
    inner class Deactivate {
        @Test
        fun `should deactivate user from ACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.clearDomainEvents()

            val result = user.deactivate()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.INACTIVE)
        }

        @Test
        fun `should fail when not ACTIVE`() {
            val user = createTestUser() // PENDING_VERIFICATION

            val result = user.deactivate()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(UserError.InvalidStatusTransition::class.java)
        }

        @Test
        fun `should register UserStatusChangedEvent on deactivation`() {
            val user = createTestUser()
            user.activate()
            user.clearDomainEvents()

            user.deactivate()
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            val event = events[0] as UserStatusChangedEvent
            assertThat(event.oldStatus).isEqualTo(UserStatus.ACTIVE)
            assertThat(event.newStatus).isEqualTo(UserStatus.INACTIVE)
        }
    }

    @Nested
    @DisplayName("suspend()")
    inner class Suspend {
        @Test
        fun `should suspend user from ACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.clearDomainEvents()

            val result = user.suspend()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.SUSPENDED)
        }

        @Test
        fun `should suspend user from INACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.deactivate()
            user.clearDomainEvents()

            val result = user.suspend()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.SUSPENDED)
        }

        @Test
        fun `should fail when PENDING_VERIFICATION`() {
            val user = createTestUser()

            val result = user.suspend()

            assertThat(result.isFailure).isTrue()
        }
    }

    @Nested
    @DisplayName("delete()")
    inner class Delete {
        @Test
        fun `should delete user`() {
            val user = createTestUser()
            user.clearDomainEvents()

            val result = user.delete()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.status).isEqualTo(UserStatus.DELETED)
        }

        @Test
        fun `should register UserDeletedEvent`() {
            val user = createTestUser()
            user.clearDomainEvents()

            user.delete()
            val events = user.domainEvents()

            assertThat(events).hasSize(2) // StatusChanged + Deleted
            assertThat(events.any { it is UserDeletedEvent }).isTrue()
        }

        @Test
        fun `should fail when already DELETED`() {
            val user = createTestUser()
            user.delete()
            user.clearDomainEvents()

            val result = user.delete()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(UserError.OperationNotAllowed::class.java)
        }
    }

    @Nested
    @DisplayName("changeEmail()")
    inner class ChangeEmail {
        @Test
        fun `should change email`() {
            val user = createTestUser()
            val newEmail = Email.of("new@example.com")
            user.clearDomainEvents()

            user.changeEmail(newEmail)

            assertThat(user.email).isEqualTo(newEmail)
        }

        @Test
        fun `should register UserEmailChangedEvent`() {
            val user = createTestUser()
            val oldEmail = user.email
            val newEmail = Email.of("new@example.com")
            user.clearDomainEvents()

            user.changeEmail(newEmail)
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            val event = events[0] as UserEmailChangedEvent
            assertThat(event.oldEmail).isEqualTo(oldEmail)
            assertThat(event.newEmail).isEqualTo(newEmail)
        }

        @Test
        fun `should not register event when email is same`() {
            val user = createTestUser()
            val sameEmail = Email.of("test@example.com")
            user.clearDomainEvents()

            user.changeEmail(sameEmail)
            val events = user.domainEvents()

            assertThat(events).isEmpty()
        }
    }

    @Nested
    @DisplayName("updateName()")
    inner class UpdateName {
        @Test
        fun `should update name`() {
            val user = createTestUser()
            val newName = UserName.of("Jane", "Smith")
            user.clearDomainEvents()

            user.updateName(newName)

            assertThat(user.name).isEqualTo(newName)
        }

        @Test
        fun `should register UserUpdatedEvent`() {
            val user = createTestUser()
            val newName = UserName.of("Jane", "Smith")
            user.clearDomainEvents()

            user.updateName(newName)
            val events = user.domainEvents()

            assertThat(events).hasSize(1)
            val event = events[0] as UserUpdatedEvent
            assertThat(event.firstName).isEqualTo("Jane")
            assertThat(event.lastName).isEqualTo("Smith")
        }

        @Test
        fun `should not register event when name is same`() {
            val user = createTestUser()
            val sameName = UserName.of("John", "Doe")
            user.clearDomainEvents()

            user.updateName(sameName)
            val events = user.domainEvents()

            assertThat(events).isEmpty()
        }
    }

    @Nested
    @DisplayName("recordLogin()")
    inner class RecordLogin {
        @Test
        fun `should record login when ACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.clearDomainEvents()

            val result = user.recordLogin()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.lastLoginAt).isNotNull()
        }

        @Test
        fun `should record login when PENDING_VERIFICATION`() {
            val user = createTestUser() // PENDING_VERIFICATION

            val result = user.recordLogin()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.lastLoginAt).isNotNull()
        }

        @Test
        fun `should fail when INACTIVE`() {
            val user = createTestUser()
            user.activate()
            user.deactivate() // INACTIVE

            val result = user.recordLogin()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(UserError.OperationNotAllowed::class.java)
        }

        @Test
        fun `should fail when SUSPENDED`() {
            val user = createTestUser()
            user.activate()
            user.suspend()

            val result = user.recordLogin()

            assertThat(result.isFailure).isTrue()
        }
    }

    @Nested
    @DisplayName("equals() and hashCode()")
    inner class Equality {
        @Test
        fun `users with same id should be equal`() {
            val user1 = createTestUser()
            val user2 =
                User.reconstitute(
                    id = user1.id,
                    email = Email.of("different@example.com"),
                    name = UserName.of("Different", "Name"),
                    status = UserStatus.ACTIVE,
                    lastLoginAt = null,
                    passwordHash = HashedPassword.dummy(),
                    createdAt = user1.createdAt,
                )

            assertThat(user1).isEqualTo(user2)
            assertThat(user1.hashCode()).isEqualTo(user2.hashCode())
        }

        @Test
        fun `users with different id should not be equal`() {
            val user1 = createTestUser(email = "user1@example.com")
            val user2 = createTestUser(email = "user2@example.com")

            assertThat(user1).isNotEqualTo(user2)
        }
    }

    @Nested
    @DisplayName("reconstitute()")
    inner class Reconstitute {
        @Test
        fun `should not emit events when reconstituting`() {
            val user =
                User.reconstitute(
                    id =
                        com.template.user.domain.vo.UserId
                            .generate(),
                    email = Email.of("test@example.com"),
                    name = UserName.of("John", "Doe"),
                    status = UserStatus.ACTIVE,
                    lastLoginAt = null,
                    passwordHash = HashedPassword.dummy(),
                    createdAt = java.time.Instant.now(),
                )

            assertThat(user.domainEvents()).isEmpty()
        }
    }
}
