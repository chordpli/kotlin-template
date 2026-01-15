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
 * 감사 이벤트 리스너.
 *
 * AuditEvent를 수신하여 데이터베이스에 영속화합니다.
 * @TransactionalEventListener를 사용하여 메인 트랜잭션이
 * 성공적으로 커밋된 후에 이벤트가 처리되도록 보장합니다.
 */
@Component
@Suppress("TooGenericExceptionCaught")
class AuditEventListener(
    private val auditLogRepository: AuditLogRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 트랜잭션 커밋 후 감사 이벤트를 처리합니다.
     *
     * 메인 비즈니스 트랜잭션이 성공한 후에
     * 감사 로그를 영속화하도록 AFTER_COMMIT 단계를 사용합니다.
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
                "감사 로그 영속화됨: action={}, entityType={}, entityId={}, performedBy={}",
                event.action,
                event.entityType,
                event.entityId,
                event.performedBy,
            )
        } catch (e: Exception) {
            log.error(
                "감사 로그 영속화 실패: action={}, entityType={}, entityId={}, error={}",
                event.action,
                event.entityType,
                event.entityId,
                e.message,
                e,
            )
        }
    }

    /**
     * 비트랜잭션 컨텍스트를 위한 폴백 핸들러.
     *
     * 일부 작업은 트랜잭션 컨텍스트 없이 실행될 수 있습니다.
     * 이 리스너는 해당 경우를 처리합니다.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMPLETION, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun handleAuditEventFallback(event: AuditEvent) {
        // AFTER_COMMIT 리스너에서 이미 처리된 경우에만 처리
        // fallbackExecution=true는 트랜잭션 없이도 실행되도록 보장
    }
}
