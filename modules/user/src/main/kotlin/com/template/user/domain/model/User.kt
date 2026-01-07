package com.template.user.domain.model

import com.template.core.domain.model.AbstractAggregateRoot
import com.template.user.domain.event.UserCreatedEvent
import com.template.user.domain.event.UserDeletedEvent
import com.template.user.domain.event.UserEmailChangedEvent
import com.template.user.domain.event.UserStatusChangedEvent
import com.template.user.domain.event.UserUpdatedEvent
import com.template.user.domain.exception.InvalidStatusTransitionException
import com.template.user.domain.exception.UserOperationNotAllowedException
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserStatus
import java.time.Instant

/**
 * User aggregate root.
 *
 * Encapsulates all user-related business logic and invariants.
 * This is a pure domain object with no infrastructure dependencies.
 */
class User private constructor(
    val id: UserId,
    private var _email: Email,
    private var _name: UserName,
    private var _status: UserStatus,
    private var _lastLoginAt: Instant?,
    val createdAt: Instant,
) : AbstractAggregateRoot() {

    val email: Email get() = _email
    val name: UserName get() = _name
    val status: UserStatus get() = _status
    val lastLoginAt: Instant? get() = _lastLoginAt

    companion object {
        /**
         * Creates a new user with initial status.
         */
        fun create(
            email: Email,
            name: UserName,
        ): User {
            val user = User(
                id = UserId.generate(),
                _email = email,
                _name = name,
                _status = UserStatus.PENDING_VERIFICATION,
                _lastLoginAt = null,
                createdAt = Instant.now(),
            )

            user.registerEvent(
                UserCreatedEvent(
                    userId = user.id,
                    email = email,
                    firstName = name.firstName,
                    lastName = name.lastName,
                ),
            )

            return user
        }

        /**
         * Reconstitutes a user from persistence.
         * Does not emit events as this is just loading existing data.
         */
        fun reconstitute(
            id: UserId,
            email: Email,
            name: UserName,
            status: UserStatus,
            lastLoginAt: Instant?,
            createdAt: Instant,
        ): User = User(
            id = id,
            _email = email,
            _name = name,
            _status = status,
            _lastLoginAt = lastLoginAt,
            createdAt = createdAt,
        )
    }

    /**
     * Updates the user's name.
     */
    fun updateName(newName: UserName) {
        if (_name != newName) {
            _name = newName
            registerEvent(
                UserUpdatedEvent(
                    userId = id,
                    firstName = newName.firstName,
                    lastName = newName.lastName,
                ),
            )
        }
    }

    /**
     * Changes the user's email.
     */
    fun changeEmail(newEmail: Email) {
        if (_email != newEmail) {
            val oldEmail = _email
            _email = newEmail
            registerEvent(
                UserEmailChangedEvent(
                    userId = id,
                    oldEmail = oldEmail,
                    newEmail = newEmail,
                ),
            )
        }
    }

    /**
     * Activates the user account.
     */
    fun activate() {
        if (!_status.canBeActivated()) {
            throw InvalidStatusTransitionException(_status, UserStatus.ACTIVE)
        }
        changeStatus(UserStatus.ACTIVE)
    }

    /**
     * Deactivates the user account.
     */
    fun deactivate() {
        if (!_status.canBeDeactivated()) {
            throw InvalidStatusTransitionException(_status, UserStatus.INACTIVE)
        }
        changeStatus(UserStatus.INACTIVE)
    }

    /**
     * Suspends the user account.
     */
    fun suspend() {
        if (!_status.canBeSuspended()) {
            throw InvalidStatusTransitionException(_status, UserStatus.SUSPENDED)
        }
        changeStatus(UserStatus.SUSPENDED)
    }

    /**
     * Marks the user as deleted (soft delete).
     */
    fun delete() {
        if (_status == UserStatus.DELETED) {
            throw UserOperationNotAllowedException("delete", "User is already deleted")
        }
        changeStatus(UserStatus.DELETED)
        registerEvent(UserDeletedEvent(userId = id))
    }

    /**
     * Records a successful login.
     */
    fun recordLogin() {
        if (!_status.canLogin()) {
            throw UserOperationNotAllowedException("login", "User status is $_status")
        }
        _lastLoginAt = Instant.now()
    }

    private fun changeStatus(newStatus: UserStatus) {
        val oldStatus = _status
        _status = newStatus
        registerEvent(
            UserStatusChangedEvent(
                userId = id,
                oldStatus = oldStatus,
                newStatus = newStatus,
            ),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as User
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "User(id=$id, email=$email, status=$status)"
}
