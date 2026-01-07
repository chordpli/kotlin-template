package com.template.infrastructure.persistence

import com.template.core.application.port.output.EventPublisher
import com.template.core.domain.event.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/**
 * Spring Events-based implementation of EventPublisher.
 *
 * Publishes domain events through Spring's ApplicationEventPublisher.
 * For production, consider integrating with Kafka, RabbitMQ, or other
 * messaging systems.
 */
@Component
class SpringEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher,
) : EventPublisher {
    override fun publish(event: DomainEvent) {
        logger.debug {
            "Publishing event: ${event.javaClass.simpleName} " +
                "for ${event.aggregateType}(${event.aggregateId})"
        }
        applicationEventPublisher.publishEvent(event)
    }

    override fun publishAll(events: List<DomainEvent>) {
        events.forEach { publish(it) }
    }
}
