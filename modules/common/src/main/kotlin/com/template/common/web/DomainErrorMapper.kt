package com.template.common.web

import com.template.common.error.DomainError
import org.springframework.http.HttpStatus

/**
 * 도메인 오류를 HTTP 응답으로 변환하는 매퍼 인터페이스.
 *
 * 각 도메인 모듈은 도메인별 오류를 적절한 HTTP 상태 코드와
 * 오류 응답 형식으로 매핑하기 위해 자체 구현을 제공해야 합니다.
 *
 * 사용 예시:
 * ```kotlin
 * object UserErrorMapper : DomainErrorMapper<UserError> {
 *     override fun toHttpStatus(error: UserError): HttpStatus = when (error) {
 *         is UserError.NotFound -> HttpStatus.NOT_FOUND
 *         is UserError.DuplicateEmail -> HttpStatus.CONFLICT
 *         // ...
 *     }
 *     // ...
 * }
 * ```
 */
interface DomainErrorMapper<E : DomainError> {
    /**
     * 도메인 오류를 HTTP 상태 코드로 매핑합니다.
     */
    fun toHttpStatus(error: E): HttpStatus

    /**
     * RFC 7807 Problem Details를 위한 오류 타입 식별자를 반환합니다.
     * 일반적으로 "user-not-found"와 같은 URL 경로 세그먼트입니다.
     */
    fun toErrorType(error: E): String

    /**
     * 오류에 대한 사람이 읽을 수 있는 제목을 반환합니다.
     */
    fun toTitle(error: E): String
}
