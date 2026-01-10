package com.template.common.error

/**
 * 모든 도메인 오류의 기본 인터페이스.
 *
 * 모든 도메인 모듈에서 통합된 오류 처리를 가능하게 합니다.
 * 각 도메인 오류는 식별을 위한 고유 코드와
 * 로깅 및 디버깅을 위한 사람이 읽을 수 있는 메시지를 제공해야 합니다.
 *
 * 사용 예시:
 * ```kotlin
 * sealed interface OrderError : DomainError {
 *     data class NotFound(val orderId: OrderId) : OrderError {
 *         override val code = "ORDER_NOT_FOUND"
 *         override val message = "Order not found: ${orderId.value}"
 *     }
 * }
 * ```
 */
interface DomainError {
    /**
     * 프로그래밍적 처리를 위한 고유 오류 코드.
     * 규칙: DOMAIN_ERROR_TYPE (예: USER_NOT_FOUND, ORDER_INVALID_STATUS)
     */
    val code: String

    /**
     * 로깅 및 디버깅을 위한 사람이 읽을 수 있는 오류 메시지.
     */
    val message: String
}
