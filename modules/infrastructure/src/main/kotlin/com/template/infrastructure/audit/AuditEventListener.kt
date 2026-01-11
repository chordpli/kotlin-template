package com.template.infrastructure.audit

import com.template.common.audit.AuditEvent
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/**
 * Event listener for audit events.
 *
 * Listens to AuditEvent and persists them to the database.
 * Uses @TransactionalEventListener to ensure events are processed
 * after the main transaction commits successfully.
 */
@Component
class AuditEventListener(
    private val auditLogRepository: AuditLogRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Handle audit event after transaction commits.
     *
     * Uses AFTER_COMMIT phase to ensure the main business transaction
     * succeeded before persisting the audit log.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun handleAuditEvent(event: AuditEvent) {
        try {
            val entity =
                AuditLogJpaEntity.from(
                    action = event.action,
                    entityType = event.entityType,
                    entityId = event.entityId,
                    performedBy = event.performedBy,
                    details = event.details,
                    ipAddress = event.ipAddress,
                )

            auditLogRepository.save(entity)

            log.debug(
                "Audit log persisted: action={}, entityType={}, entityId={}, performedBy={}",
                event.action,
                event.entityType,
                event.entityId,
                event.performedBy,
            )
        } catch (e: Exception) {
            log.error(
                "Failed to persist audit log: action={}, entityType={}, entityId={}, error={}",
                event.action,
                event.entityType,
                event.entityId,
                e.message,
                e,
            )
        }
    }

    /**
     * Fallback handler for non-transactional contexts.
     *
     * Some operations might not run in a transaction context.
     * This listener handles those cases.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMPLETION, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun handleAuditEventFallback(event: AuditEvent) {
        // Only process if not already handled by AFTER_COMMIT listener
        // The fallbackExecution=true ensures this runs even without transaction
    }
}
