package com.template.common.audit

import java.time.Instant

/**
 * 감사 로그 항목을 나타냅니다.
 *
 * 누가, 무엇을, 어떤 엔티티에, 언제 수행했는지를 기록합니다.
 */
data class AuditLog(
    val id: Long,
    val action: AuditAction,
    val entityType: String,
    val entityId: String,
    val performedBy: Long,
    val performedAt: Instant,
    val details: String? = null,
    val ipAddress: String? = null,
)

/**
 * 감사 로그 항목 생성 요청.
 */
data class AuditLogRequest(
    val action: AuditAction,
    val entityType: String,
    val entityId: String,
    val performedBy: Long,
    val details: String? = null,
    val ipAddress: String? = null,
)
