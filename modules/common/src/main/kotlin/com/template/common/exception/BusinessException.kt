package com.template.common.exception

import com.template.common.error.ErrorCode

/**
 * 모든 비즈니스 로직 예외의 기본 예외 클래스.
 *
 * 도메인별 예외에 대해 sealed 클래스를 사용하여 완전한 when 매칭을 가능하게 합니다.
 *
 * @property errorCode 애플리케이션 고유 오류 코드
 * @property message 사람이 읽을 수 있는 오류 메시지
 * @property cause 선택적 근본 원인
 */
open class BusinessException(
    val errorCode: String,
    override val message: String,
    override val cause: Throwable? = null,
) : RuntimeException(message, cause) {
    /**
     * ErrorCode 열거형을 사용하는 보조 생성자.
     */
    constructor(
        errorCode: ErrorCode,
        message: String = errorCode.message,
        cause: Throwable? = null,
    ) : this(errorCode.code, message, cause)
}

/**
 * 엔티티를 찾을 수 없는 시나리오를 위한 예외.
 */
open class EntityNotFoundException(
    entityName: String,
    identifier: Any,
    customMessage: String? = null,
) : BusinessException(
        errorCode = ErrorCode.ENTITY_NOT_FOUND,
        message = customMessage ?: "$entityName not found with identifier: $identifier",
    ) {
    companion object {
        /**
         * 사용자 정의 메시지로 EntityNotFoundException을 생성합니다.
         */
        fun withMessage(message: String): EntityNotFoundException =
            EntityNotFoundException("Entity", "unknown", message)
    }
}

/**
 * 유효성 검사 실패를 위한 예외.
 */
class ValidationException(
    message: String,
    val violations: List<String> = emptyList(),
) : BusinessException(
        errorCode = ErrorCode.VALIDATION_ERROR,
        message = message,
    ) {
    companion object {
        /**
         * 필드 위반 목록으로 ValidationException을 생성합니다.
         */
        fun fromViolations(violations: List<String>): ValidationException =
            ValidationException(
                message = "Validation failed: ${violations.joinToString(", ")}",
                violations = violations,
            )

        /**
         * 단일 필드에 대한 ValidationException을 생성합니다.
         */
        fun forField(
            field: String,
            message: String,
        ): ValidationException =
            ValidationException(
                message = "$field: $message",
                violations = listOf("$field: $message"),
            )
    }
}

/**
 * 중복 엔티티 시나리오를 위한 예외.
 */
class DuplicateEntityException(
    entityName: String,
    field: String,
    value: Any,
) : BusinessException(
        errorCode = ErrorCode.DUPLICATE_ENTITY,
        message = "$entityName with $field '$value' already exists",
    )

/**
 * 인증되지 않은 접근을 위한 예외.
 */
class UnauthorizedException(
    message: String = "Unauthorized access",
) : BusinessException(
        errorCode = ErrorCode.UNAUTHORIZED,
        message = message,
    )

/**
 * 금지된 작업을 위한 예외.
 */
class ForbiddenException(
    message: String = "Operation forbidden",
) : BusinessException(
        errorCode = ErrorCode.FORBIDDEN,
        message = message,
    )

/**
 * 잘못된 상태 전환을 위한 예외.
 */
class InvalidStateException(
    message: String,
    val currentState: String? = null,
    val targetState: String? = null,
) : BusinessException(
        errorCode = ErrorCode.INVALID_STATE_TRANSITION,
        message = message,
    )

/**
 * 비즈니스 규칙 위반을 위한 예외.
 */
class BusinessRuleViolationException(
    message: String,
    val ruleCode: String? = null,
) : BusinessException(
        errorCode = ErrorCode.BUSINESS_RULE_VIOLATION,
        message = message,
    )

/**
 * 외부 서비스 실패를 위한 예외.
 */
class ExternalServiceException(
    serviceName: String,
    message: String,
    cause: Throwable? = null,
) : BusinessException(
        errorCode = ErrorCode.EXTERNAL_SERVICE_ERROR,
        message = "External service '$serviceName' failed: $message",
        cause = cause,
    )
