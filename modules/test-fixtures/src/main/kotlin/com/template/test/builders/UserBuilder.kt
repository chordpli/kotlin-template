package com.template.test.builders

import com.template.common.id.TsidGenerator
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * Builder pattern for creating User test fixtures.
 *
 * Usage:
 * ```kotlin
 * val user = aUser()
 *     .withEmail("test@example.com")
 *     .withName("John", "Doe")
 *     .active()
 *     .build()
 * ```
 */
class UserBuilder {
    private var id: Long = TsidGenerator.generate()
    private var email: String = "test@example.com"
    private var firstName: String = "John"
    private var lastName: String = "Doe"
    private var status: UserStatus = UserStatus.ACTIVE
    private var lastLoginAt: Instant? = null
    private var createdAt: Instant = Instant.now()

    fun withId(id: Long) = apply { this.id = id }

    fun withId(id: UserId) = apply { this.id = id.value }

    fun withEmail(email: String) = apply { this.email = email }

    fun withEmail(email: Email) = apply { this.email = email.value }

    fun withName(
        firstName: String,
        lastName: String,
    ) = apply {
        this.firstName = firstName
        this.lastName = lastName
    }

    fun withName(name: UserName) =
        apply {
            this.firstName = name.firstName
            this.lastName = name.lastName
        }

    fun withFirstName(firstName: String) = apply { this.firstName = firstName }

    fun withLastName(lastName: String) = apply { this.lastName = lastName }

    fun withStatus(status: UserStatus) = apply { this.status = status }

    fun withLastLoginAt(lastLoginAt: Instant?) = apply { this.lastLoginAt = lastLoginAt }

    fun withCreatedAt(createdAt: Instant) = apply { this.createdAt = createdAt }

    fun active() = withStatus(UserStatus.ACTIVE)

    fun inactive() = withStatus(UserStatus.INACTIVE)

    fun pending() = withStatus(UserStatus.PENDING_VERIFICATION)

    fun suspended() = withStatus(UserStatus.SUSPENDED)

    fun deleted() = withStatus(UserStatus.DELETED)

    fun loggedIn() =
        apply {
            this.lastLoginAt = Instant.now()
        }

    fun build(): User =
        User.reconstitute(
            id = UserId(id),
            email = Email.of(email),
            name = UserName.of(firstName, lastName),
            status = status,
            lastLoginAt = lastLoginAt,
            createdAt = createdAt,
        )

    companion object {
        /**
         * Creates a new UserBuilder with default values.
         */
        fun aUser() = UserBuilder()

        /**
         * Creates a UserBuilder for an active user.
         */
        fun anActiveUser() = UserBuilder().active()

        /**
         * Creates a UserBuilder for a pending verification user.
         */
        fun aPendingUser() = UserBuilder().pending()

        /**
         * Creates a UserBuilder for an inactive user.
         */
        fun anInactiveUser() = UserBuilder().inactive()

        /**
         * Creates a UserBuilder for a suspended user.
         */
        fun aSuspendedUser() = UserBuilder().suspended()

        /**
         * Creates a unique user with randomly generated email.
         */
        fun aUniqueUser(): UserBuilder {
            val uniqueId = TsidGenerator.generate()
            return UserBuilder()
                .withId(uniqueId)
                .withEmail("user-$uniqueId@example.com")
        }
    }
}

/**
 * Convenient top-level function for creating a UserBuilder.
 */
fun aUser() = UserBuilder.aUser()

/**
 * Convenient top-level function for creating an active user.
 */
fun anActiveUser() = UserBuilder.anActiveUser()

/**
 * Convenient top-level function for creating a pending user.
 */
fun aPendingUser() = UserBuilder.aPendingUser()

/**
 * Convenient top-level function for creating a unique user.
 */
fun aUniqueUser() = UserBuilder.aUniqueUser()
