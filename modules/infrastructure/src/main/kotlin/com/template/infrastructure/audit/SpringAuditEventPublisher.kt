package com.template.infrastructure.audit

import com.template.common.audit.AuditEvent
import com.template.common.audit.AuditEventPublisher
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

/**
 * Spring-based implementation of AuditEventPublisher.
 *
 * Uses Spring's ApplicationEventPublisher to publish audit events.
 */
@Component
class SpringAuditEventPublisher(
    private val eventPublisher: ApplicationEventPublisher,
) : AuditEventPublisher {
    override fun publish(event: AuditEvent) {
        eventPublisher.publishEvent(event)
    }
}
