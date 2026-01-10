package com.template.infrastructure.audit

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * JPA Repository for AuditLogJpaEntity.
 */
@Repository
interface AuditLogRepository : JpaRepository<AuditLogJpaEntity, Long> {
    /**
     * Find audit logs by entity type and ID, ordered by performed_at descending.
     */
    fun findByEntityTypeAndEntityIdOrderByPerformedAtDesc(
        entityType: String,
        entityId: String,
    ): List<AuditLogJpaEntity>

    /**
     * Find audit logs by performer, ordered by performed_at descending.
     */
    fun findByPerformedByOrderByPerformedAtDesc(performedBy: Long): List<AuditLogJpaEntity>

    /**
     * Find top N audit logs by performer, ordered by performed_at descending.
     */
    fun findTopNByPerformedByOrderByPerformedAtDesc(
        performedBy: Long,
        limit: org.springframework.data.domain.Pageable,
    ): List<AuditLogJpaEntity>
}
