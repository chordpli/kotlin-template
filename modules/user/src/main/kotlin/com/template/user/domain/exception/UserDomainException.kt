package com.template.user.domain.exception

import com.template.common.exception.BusinessException
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserStatus

/**
 * Base exception for user domain errors.
 */
sealed class UserDomainException(
    errorCode: String,
    message: String,
) : BusinessException(errorCode, message)

/**
 * Exception when user is not found.
 */
class UserNotFoundException(
    userId: UserId,
) : UserDomainException(
    errorCode = "USER_NOT_FOUND",
    message = "User not found: ${userId.value}",
)

/**
 * Exception when email is already registered.
 */
class DuplicateEmailException(
    email: Email,
) : UserDomainException(
    errorCode = "DUPLICATE_EMAIL",
    message = "Email already registered: ${email.value}",
)

/**
 * Exception when user status transition is invalid.
 */
class InvalidStatusTransitionException(
    currentStatus: UserStatus,
    targetStatus: UserStatus,
) : UserDomainException(
    errorCode = "INVALID_STATUS_TRANSITION",
    message = "Cannot transition from $currentStatus to $targetStatus",
)

/**
 * Exception when user operation is not allowed.
 */
class UserOperationNotAllowedException(
    operation: String,
    reason: String,
) : UserDomainException(
    errorCode = "USER_OPERATION_NOT_ALLOWED",
    message = "Operation '$operation' not allowed: $reason",
)
