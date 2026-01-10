package com.template.infrastructure.audit

import com.template.common.audit.AuditAction
import com.template.common.audit.AuditLog
import com.template.jpa.entity.MinimalBaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant

/**
 * JPA Entity for audit logs.
 *
 * Indexes are created for common query patterns:
 * - By entity type and ID (for entity history)
 * - By performer (for user activity)
 * - By performed_at (for time-based queries)
 */
@Entity
@Table(
    name = "audit_logs",
    indexes = [
        Index(name = "idx_audit_entity", columnList = "entity_type, entity_id"),
        Index(name = "idx_audit_performer", columnList = "performed_by"),
        Index(name = "idx_audit_performed_at", columnList = "performed_at"),
    ],
)
class AuditLogJpaEntity(
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    val action: AuditAction,
    @Column(name = "entity_type", nullable = false, length = 100)
    val entityType: String,
    @Column(name = "entity_id", nullable = false, length = 100)
    val entityId: String,
    @Column(name = "performed_by", nullable = false)
    val performedBy: Long,
    @Column(name = "performed_at", nullable = false)
    val performedAt: Instant = Instant.now(),
    @Column(columnDefinition = "TEXT")
    val details: String? = null,
    @Column(name = "ip_address", length = 45)
    val ipAddress: String? = null,
) : MinimalBaseEntity() {
    fun toDomain(): AuditLog =
        AuditLog(
            id = id,
            action = action,
            entityType = entityType,
            entityId = entityId,
            performedBy = performedBy,
            performedAt = performedAt,
            details = details,
            ipAddress = ipAddress,
        )

    companion object {
        fun from(
            action: AuditAction,
            entityType: String,
            entityId: String,
            performedBy: Long,
            details: String? = null,
            ipAddress: String? = null,
        ): AuditLogJpaEntity =
            AuditLogJpaEntity(
                action = action,
                entityType = entityType,
                entityId = entityId,
                performedBy = performedBy,
                performedAt = Instant.now(),
                details = details,
                ipAddress = ipAddress,
            )
    }
}
