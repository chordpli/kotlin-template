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
 * JPA 영속화를 사용하는 AuditService 구현체.
 *
 * 동기 및 비동기 감사 로깅 기능을 제공합니다.
 */
@Service
@Suppress("TooGenericExceptionCaught")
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
            "감사 로그 생성됨: action={}, entityType={}, entityId={}, performedBy={}",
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
                "비동기 감사 로그 생성 실패: action={}, entityType={}, entityId={}, error={}",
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
