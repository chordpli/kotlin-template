package com.template.user.domain.error

import com.template.common.error.DomainError
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import com.template.user.domain.vo.UserStatus

/**
 * 사용자 도메인 에러의 봉인된 계층 구조.
 *
 * 명시적이고 함수형 에러 처리를 위해 Result 타입과 함께 사용됩니다.
 * 각 에러는 프로그래밍 방식의 처리를 위한 구조화된 데이터를 포함합니다.
 */
sealed interface UserError : DomainError {
    /**
     * 주어진 ID로 사용자를 찾을 수 없음.
     */
    data class NotFound(
        val userId: UserId,
    ) : UserError {
        override val code: String = "USER_NOT_FOUND"
        override val message: String = "User not found: ${userId.value}"
    }

    /**
     * 주어진 이메일로 사용자를 찾을 수 없음.
     */
    data class NotFoundByEmail(
        val email: Email,
    ) : UserError {
        override val code: String = "USER_NOT_FOUND"
        override val message: String = "User not found with email: ${email.value}"
    }

    /**
     * 이메일이 이미 다른 사용자에게 등록되어 있음.
     */
    data class DuplicateEmail(
        val email: Email,
    ) : UserError {
        override val code: String = "DUPLICATE_EMAIL"
        override val message: String = "Email already registered: ${email.value}"
    }

    /**
     * 잘못된 상태 전이가 시도됨.
     */
    data class InvalidStatusTransition(
        val currentStatus: UserStatus,
        val targetStatus: UserStatus,
    ) : UserError {
        override val code: String = "INVALID_STATUS_TRANSITION"
        override val message: String = "Cannot transition from $currentStatus to $targetStatus"
    }

    /**
     * 현재 사용자 상태에서 해당 작업이 허용되지 않음.
     */
    data class OperationNotAllowed(
        val operation: String,
        val reason: String,
    ) : UserError {
        override val code: String = "USER_OPERATION_NOT_ALLOWED"
        override val message: String = "Operation '$operation' not allowed: $reason"
    }

    /**
     * 사용자 입력에 대한 유효성 검사 에러.
     */
    data class ValidationError(
        val field: String,
        override val message: String,
    ) : UserError {
        override val code: String = "USER_VALIDATION_ERROR"
    }
}
