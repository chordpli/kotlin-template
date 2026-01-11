package com.template.user.domain.error

import com.template.common.error.DomainError
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserStatus

/**
 * Sealed hierarchy for user domain errors.
 *
 * Used with Result type for explicit, functional error handling.
 * Each error contains structured data for programmatic handling.
 */
sealed interface UserError : DomainError {
    /**
     * User was not found by the given ID.
     */
    data class NotFound(
        val userId: UserId,
    ) : UserError {
        override val code: String = "USER_NOT_FOUND"
        override val message: String = "User not found: ${userId.value}"
    }

    /**
     * User was not found by the given email.
     */
    data class NotFoundByEmail(
        val email: Email,
    ) : UserError {
        override val code: String = "USER_NOT_FOUND"
        override val message: String = "User not found with email: ${email.value}"
    }

    /**
     * Email is already registered by another user.
     */
    data class DuplicateEmail(
        val email: Email,
    ) : UserError {
        override val code: String = "DUPLICATE_EMAIL"
        override val message: String = "Email already registered: ${email.value}"
    }

    /**
     * Invalid status transition was attempted.
     */
    data class InvalidStatusTransition(
        val currentStatus: UserStatus,
        val targetStatus: UserStatus,
    ) : UserError {
        override val code: String = "INVALID_STATUS_TRANSITION"
        override val message: String = "Cannot transition from $currentStatus to $targetStatus"
    }

    /**
     * Operation is not allowed for the current user state.
     */
    data class OperationNotAllowed(
        val operation: String,
        val reason: String,
    ) : UserError {
        override val code: String = "USER_OPERATION_NOT_ALLOWED"
        override val message: String = "Operation '$operation' not allowed: $reason"
    }

    /**
     * Validation error for user input.
     */
    data class ValidationError(
        val field: String,
        override val message: String,
    ) : UserError {
        override val code: String = "USER_VALIDATION_ERROR"
    }
}
