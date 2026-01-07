package com.template.core.domain.model

import com.template.core.domain.event.DomainEvent

/**
 * Marker interface for aggregate roots.
 *
 * An aggregate is a cluster of domain objects that can be treated as a single unit.
 * The aggregate root is the only member of the aggregate that outside objects are
 * allowed to hold references to.
 *
 * Aggregates:
 * - Have a unique identity
 * - Can emit domain events
 * - Enforce business invariants
 */
interface AggregateRoot {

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
 */
abstract class AbstractAggregateRoot : AggregateRoot {

    @Transient
    private val _domainEvents: MutableList<DomainEvent> = mutableListOf()

    override fun domainEvents(): List<DomainEvent> = _domainEvents.toList()

    override fun clearDomainEvents() {
        _domainEvents.clear()
    }

    /**
     * Registers a domain event to be published.
     */
    protected fun registerEvent(event: DomainEvent) {
        _domainEvents.add(event)
    }
}
