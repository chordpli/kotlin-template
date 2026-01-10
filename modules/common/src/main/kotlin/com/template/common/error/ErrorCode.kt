package com.template.common.error

import org.springframework.http.HttpStatus

/**
 * 애플리케이션의 표준 오류 코드.
 *
 * 오류 코드와 관련된 HTTP 상태 코드 및 기본 메시지를
 * 중앙에서 정의합니다.
 *
 * 도메인 모듈은 도메인별 오류를 위해
 * 이 패턴을 확장하여 자체 오류 코드를 정의해야 합니다.
 *
 * @property code 고유 오류 코드 문자열
 * @property status 이 오류에 대한 HTTP 상태 코드
 * @property message 기본 오류 메시지
 */
enum class ErrorCode(
    val code: String,
    val status: HttpStatus,
    val message: String,
) {
    // ========== 공통 오류 (C0xx) ==========
    INTERNAL_ERROR("C001", HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred"),
    INVALID_ARGUMENT("C002", HttpStatus.BAD_REQUEST, "Invalid argument provided"),
    VALIDATION_ERROR("C003", HttpStatus.BAD_REQUEST, "Validation failed"),

    // ========== 엔티티 오류 (E0xx) ==========
    ENTITY_NOT_FOUND("E001", HttpStatus.NOT_FOUND, "Entity not found"),
    DUPLICATE_ENTITY("E002", HttpStatus.CONFLICT, "Entity already exists"),
    CONCURRENT_MODIFICATION("E003", HttpStatus.CONFLICT, "Resource was modified by another request"),

    // ========== 인증 오류 (A0xx) ==========
    UNAUTHORIZED("A001", HttpStatus.UNAUTHORIZED, "Unauthorized access"),
    FORBIDDEN("A002", HttpStatus.FORBIDDEN, "Operation forbidden"),
    INVALID_TOKEN("A003", HttpStatus.UNAUTHORIZED, "Invalid or expired token"),

    // ========== 비즈니스 오류 (B0xx) ==========
    BUSINESS_RULE_VIOLATION("B001", HttpStatus.UNPROCESSABLE_ENTITY, "Business rule violation"),
    INVALID_STATE_TRANSITION("B002", HttpStatus.UNPROCESSABLE_ENTITY, "Invalid state transition"),
    OPERATION_NOT_ALLOWED("B003", HttpStatus.UNPROCESSABLE_ENTITY, "Operation not allowed"),

    // ========== 외부 서비스 오류 (X0xx) ==========
    EXTERNAL_SERVICE_ERROR("X001", HttpStatus.SERVICE_UNAVAILABLE, "External service error"),
    EXTERNAL_SERVICE_TIMEOUT("X002", HttpStatus.GATEWAY_TIMEOUT, "External service timeout"),
    ;

    companion object {
        /**
         * 코드 문자열로 ErrorCode를 찾습니다.
         */
        fun fromCode(code: String): ErrorCode? = entries.find { it.code == code }
    }
}
