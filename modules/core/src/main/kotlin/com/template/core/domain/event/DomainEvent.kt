package com.template.core.domain.event

import java.time.Instant
import java.util.UUID

/**
 * Base interface for all domain events.
 *
 * Domain events represent something that happened in the domain that domain experts
 * care about. They capture the result of business operations.
 *
 * Events:
 * - Are immutable
 * - Have a unique identifier
 * - Record when they occurred
 * - Describe what happened, not what should happen
 */
interface DomainEvent {
    /**
     * Unique identifier for this event instance.
     */
    val eventId: UUID

    /**
     * When the event occurred.
     */
    val occurredAt: Instant

    /**
     * The type of aggregate that produced this event.
     */
    val aggregateType: String

    /**
     * The identifier of the aggregate that produced this event.
     */
    val aggregateId: String
}

/**
 * Base implementation with common fields.
 */
abstract class AbstractDomainEvent(
    override val aggregateType: String,
    override val aggregateId: String,
) : DomainEvent {
    override val eventId: UUID = UUID.randomUUID()
    override val occurredAt: Instant = Instant.now()
}
