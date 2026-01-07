package com.template.core.application.port.output

import com.template.core.domain.event.DomainEvent

/**
 * Output port for publishing domain events.
 *
 * Infrastructure adapters implement this to integrate with
 * messaging systems (Kafka, RabbitMQ, etc.) or Spring Events.
 */
interface EventPublisher {
    /**
     * Publishes a single domain event.
     */
    fun publish(event: DomainEvent)

    /**
     * Publishes multiple domain events.
     */
    fun publishAll(events: List<DomainEvent>)
}
