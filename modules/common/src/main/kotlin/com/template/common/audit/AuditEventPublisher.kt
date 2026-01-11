package com.template.common.audit

/**
 * 감사 이벤트를 발행하기 위한 인터페이스.
 *
 * 구현체는 리스너에 의한 비동기 처리를 위해
 * 이벤트 버스에 이벤트를 발행해야 합니다.
 */
interface AuditEventPublisher {
    /**
     * 감사 이벤트를 발행합니다.
     */
    fun publish(event: AuditEvent)

    /**
     * 사용자 관련 감사 이벤트를 발행합니다.
     */
    fun publishUserAction(
        action: AuditAction,
        userId: Long,
        performedBy: Long,
        details: String? = null,
        ipAddress: String? = null,
    ) {
        publish(
            AuditEvent.forUser(
                action = action,
                userId = userId,
                performedBy = performedBy,
                details = details,
                ipAddress = ipAddress,
            ),
        )
    }
}
