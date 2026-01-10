package com.template.common.audit

import java.time.Instant

/**
 * 이벤트 기반 감사 로깅을 위한 감사 이벤트.
 *
 * 감사 대상 액션이 발생할 때 발행됩니다.
 * 리스너는 필요에 따라 영속화, 외부 시스템 전달 또는 처리를 수행할 수 있습니다.
 */
data class AuditEvent(
    val action: AuditAction,
    val entityType: String,
    val entityId: String,
    val performedBy: Long,
    val performedAt: Instant = Instant.now(),
    val details: String? = null,
    val ipAddress: String? = null,
) {
    companion object {
        /**
         * 사용자 엔티티에 대한 감사 이벤트를 생성합니다.
         */
        fun forUser(
            action: AuditAction,
            userId: Long,
            performedBy: Long,
            details: String? = null,
            ipAddress: String? = null,
        ): AuditEvent =
            AuditEvent(
                action = action,
                entityType = ENTITY_USER,
                entityId = userId.toString(),
                performedBy = performedBy,
                details = details,
                ipAddress = ipAddress,
            )

        const val ENTITY_USER = "USER"
        const val ENTITY_ORDER = "ORDER"
    }
}
