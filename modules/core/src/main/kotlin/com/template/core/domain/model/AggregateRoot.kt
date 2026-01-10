package com.template.core.domain.model

import com.template.core.domain.event.DomainEvent
import kotlin.jvm.Transient

/**
 * Marker interface for aggregate roots.
 *
 * An aggregate is a cluster of domain objects that can be treated as a single unit.
 * The aggregate root is the only member of the aggregate that outside objects are
 * allowed to hold references to.
 *
 * Aggregates:
 * - Have a unique identity (extends Entity<ID>)
 * - Can emit domain events
 * - Enforce business invariants
 *
 * @param ID The type of the aggregate's identifier
 */
interface AggregateRoot<ID> : Entity<ID> {
    /**
     * Returns domain events that have occurred within this aggregate.
     * Events should be cleared after being published.
     */
    fun domainEvents(): List<DomainEvent>

    /**
     * Clears all domain events. Called after events are published.
     */
    fun clearDomainEvents()
}

/**
 * Base implementation of AggregateRoot with event management.
 *
 * Subclasses must provide the [id] property.
 *
 * @param ID The type of the aggregate's identifier
 */
abstract class AbstractAggregateRoot<ID> : AggregateRoot<ID> {
    @Transient
    private val recordedEvents: MutableList<DomainEvent> = mutableListOf()

    override fun domainEvents(): List<DomainEvent> = recordedEvents.toList()

    override fun clearDomainEvents() {
        recordedEvents.clear()
    }

    /**
     * Registers a domain event to be published.
     */
    protected fun registerEvent(event: DomainEvent) {
        recordedEvents.add(event)
    }
}
