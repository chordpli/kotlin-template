package com.template.infrastructure.audit

import com.template.common.audit.AuditLog
import com.template.common.audit.AuditLogRequest
import com.template.common.audit.AuditService
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

/**
 * Implementation of AuditService using JPA persistence.
 *
 * Provides both synchronous and asynchronous audit logging capabilities.
 */
@Service
class AuditServiceImpl(
    private val auditLogRepository: AuditLogRepository,
) : AuditService {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    override fun log(request: AuditLogRequest): AuditLog {
        val entity =
            AuditLogJpaEntity.from(
                action = request.action,
                entityType = request.entityType,
                entityId = request.entityId,
                performedBy = request.performedBy,
                details = request.details,
                ipAddress = request.ipAddress,
            )

        val saved = auditLogRepository.save(entity)

        log.debug(
            "Audit log created: action={}, entityType={}, entityId={}, performedBy={}",
            request.action,
            request.entityType,
            request.entityId,
            request.performedBy,
        )

        return saved.toDomain()
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    override fun logAsync(request: AuditLogRequest) {
        try {
            log(request)
        } catch (e: Exception) {
            log.error(
                "Failed to create async audit log: action={}, entityType={}, entityId={}, error={}",
                request.action,
                request.entityType,
                request.entityId,
                e.message,
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findByEntity(
        entityType: String,
        entityId: String,
    ): List<AuditLog> =
        auditLogRepository
            .findByEntityTypeAndEntityIdOrderByPerformedAtDesc(entityType, entityId)
            .map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun findByPerformer(
        performedBy: Long,
        limit: Int,
    ): List<AuditLog> =
        auditLogRepository
            .findTopNByPerformedByOrderByPerformedAtDesc(
                performedBy,
                PageRequest.of(0, limit),
            ).map { it.toDomain() }
}
