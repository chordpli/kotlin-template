package com.template.test.builders

import com.template.common.id.TsidGenerator
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * User 테스트 픽스처 생성을 위한 빌더 패턴.
 *
 * 사용법:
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
    private var passwordHash: HashedPassword = HashedPassword.dummy()
    private var role: UserRole = UserRole.USER
    private var failedLoginAttempts: Int = 0
    private var lockedUntil: Instant? = null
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

    fun withPasswordHash(passwordHash: HashedPassword) = apply { this.passwordHash = passwordHash }

    fun withRole(role: UserRole) = apply { this.role = role }

    fun withFailedLoginAttempts(count: Int) = apply { this.failedLoginAttempts = count }

    fun withLockedUntil(lockedUntil: Instant?) = apply { this.lockedUntil = lockedUntil }

    fun active() = withStatus(UserStatus.ACTIVE)

    fun inactive() = withStatus(UserStatus.INACTIVE)

    fun pending() = withStatus(UserStatus.PENDING_VERIFICATION)

    fun suspended() = withStatus(UserStatus.SUSPENDED)

    fun deleted() = withStatus(UserStatus.DELETED)

    fun locked() = withStatus(UserStatus.LOCKED)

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
            passwordHash = passwordHash,
            role = role,
            failedLoginAttempts = failedLoginAttempts,
            lockedUntil = lockedUntil,
            createdAt = createdAt,
        )

    companion object {
        /**
         * 기본값을 가진 새 UserBuilder 생성.
         */
        fun aUser() = UserBuilder()

        /**
         * 활성 상태 사용자용 UserBuilder 생성.
         */
        fun anActiveUser() = UserBuilder().active()

        /**
         * 인증 대기 상태 사용자용 UserBuilder 생성.
         */
        fun aPendingUser() = UserBuilder().pending()

        /**
         * 비활성 상태 사용자용 UserBuilder 생성.
         */
        fun anInactiveUser() = UserBuilder().inactive()

        /**
         * 정지된 사용자용 UserBuilder 생성.
         */
        fun aSuspendedUser() = UserBuilder().suspended()

        /**
         * 무작위로 생성된 이메일을 가진 고유 사용자 생성.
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
 * UserBuilder 생성을 위한 편의 최상위 함수.
 */
fun aUser() = UserBuilder.aUser()

/**
 * 활성 상태 사용자 생성을 위한 편의 최상위 함수.
 */
fun anActiveUser() = UserBuilder.anActiveUser()

/**
 * 인증 대기 상태 사용자 생성을 위한 편의 최상위 함수.
 */
fun aPendingUser() = UserBuilder.aPendingUser()

/**
 * 고유 사용자 생성을 위한 편의 최상위 함수.
 */
fun aUniqueUser() = UserBuilder.aUniqueUser()
