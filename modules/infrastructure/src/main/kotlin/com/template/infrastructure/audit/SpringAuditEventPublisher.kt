package com.template.infrastructure.audit

import com.template.common.audit.AuditEvent
import com.template.common.audit.AuditEventPublisher
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

/**
 * Spring 기반 AuditEventPublisher 구현체.
 *
 * Spring의 ApplicationEventPublisher를 사용하여 감사 이벤트를 발행합니다.
 */
@Component
class SpringAuditEventPublisher(
    private val eventPublisher: ApplicationEventPublisher,
) : AuditEventPublisher {
    override fun publish(event: AuditEvent) {
        eventPublisher.publishEvent(event)
    }
}
