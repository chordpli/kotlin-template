package com.template.user.domain.event

import com.template.core.domain.event.AbstractDomainEvent
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserStatus

/**
 * Base class for all user domain events.
 */
sealed class UserEvent(userId: UserId) : AbstractDomainEvent(
    aggregateType = "User",
    aggregateId = userId.value.toString(),
)

/**
 * Event emitted when a new user is created.
 */
class UserCreatedEvent(
    val userId: UserId,
    val email: Email,
    val firstName: String,
    val lastName: String,
) : UserEvent(userId)

/**
 * Event emitted when a user's profile is updated.
 */
class UserUpdatedEvent(
    val userId: UserId,
    val firstName: String,
    val lastName: String,
) : UserEvent(userId)

/**
 * Event emitted when a user's email is changed.
 */
class UserEmailChangedEvent(
    val userId: UserId,
    val oldEmail: Email,
    val newEmail: Email,
) : UserEvent(userId)

/**
 * Event emitted when a user's status changes.
 */
class UserStatusChangedEvent(
    val userId: UserId,
    val oldStatus: UserStatus,
    val newStatus: UserStatus,
) : UserEvent(userId)

/**
 * Event emitted when a user is deleted.
 */
class UserDeletedEvent(
    val userId: UserId,
) : UserEvent(userId)
