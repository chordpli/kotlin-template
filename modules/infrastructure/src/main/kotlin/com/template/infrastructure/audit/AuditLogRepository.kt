package com.template.infrastructure.audit

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * AuditLogJpaEntity JPA 리포지토리.
 */
@Repository
interface AuditLogRepository : JpaRepository<AuditLogJpaEntity, Long> {
    /**
     * 엔티티 타입과 ID로 감사 로그를 조회하고, 수행 시간 역순으로 정렬합니다.
     */
    fun findByEntityTypeAndEntityIdOrderByPerformedAtDesc(
        entityType: String,
        entityId: String,
    ): List<AuditLogJpaEntity>

    /**
     * 수행자로 감사 로그를 조회하고, 수행 시간 역순으로 정렬합니다.
     */
    fun findByPerformedByOrderByPerformedAtDesc(performedBy: Long): List<AuditLogJpaEntity>

    /**
     * 수행자별 상위 N개의 감사 로그를 조회하고, 수행 시간 역순으로 정렬합니다.
     */
    fun findTopNByPerformedByOrderByPerformedAtDesc(
        performedBy: Long,
        limit: org.springframework.data.domain.Pageable,
    ): List<AuditLogJpaEntity>
}
