package com.template.core.application.port.output

import com.template.core.domain.event.DomainEvent
import java.time.Instant

/**
 * Event Store Output Port for Event Sourcing.
 *
 * Provides persistence and retrieval of domain events for event-sourced aggregates.
 * This is an abstraction that can be implemented with various storage backends
 * (PostgreSQL, EventStoreDB, Kafka, etc.).
 *
 * ## Usage
 *
 * ```kotlin
 * class OrderEventStore(
 *     private val eventStore: EventStore
 * ) {
 *     fun save(order: Order) {
 *         val events = order.domainEvents()
 *         eventStore.append(
 *             aggregateType = "Order",
 *             aggregateId = order.id.value.toString(),
 *             events = events,
 *             expectedVersion = order.version
 *         )
 *     }
 *
 *     fun load(orderId: OrderId): Order {
 *         val events = eventStore.loadEvents(
 *             aggregateType = "Order",
 *             aggregateId = orderId.value.toString()
 *         )
 *         return Order.rehydrate(events)
 *     }
 * }
 * ```
 *
 * ## Event Sourcing Pattern
 *
 * Instead of storing current state, store the sequence of events that led to that state:
 * 1. Append new events to the store
 * 2. Rebuild aggregate state by replaying events
 * 3. Use snapshots for performance optimization
 *
 * @see DomainEvent
 * @see EventEnvelope
 */
interface EventStore {
    /**
     * Appends events to the event store for a specific aggregate.
     *
     * @param aggregateType Type of the aggregate (e.g., "Order", "User")
     * @param aggregateId Unique identifier of the aggregate instance
     * @param events List of domain events to append
     * @param expectedVersion Expected current version for optimistic concurrency
     *                        Pass -1 to skip version check (for new aggregates)
     * @throws OptimisticLockingException if expectedVersion doesn't match current version
     */
    fun append(
        aggregateType: String,
        aggregateId: String,
        events: List<DomainEvent>,
        expectedVersion: Long = -1,
    )

    /**
     * Loads all events for a specific aggregate.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate instance
     * @param fromVersion Starting version (exclusive), defaults to 0 (load all)
     * @return List of event envelopes in order of occurrence
     */
    fun loadEvents(
        aggregateType: String,
        aggregateId: String,
        fromVersion: Long = 0,
    ): List<EventEnvelope>

    /**
     * Loads events for an aggregate starting from a specific version.
     *
     * Useful for:
     * - Loading events after a snapshot
     * - Incremental event loading for long-lived aggregates
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate instance
     * @param fromVersion Starting version (exclusive)
     * @param toVersion Ending version (inclusive), null for all subsequent events
     * @return List of event envelopes in the specified range
     */
    fun loadEventRange(
        aggregateType: String,
        aggregateId: String,
        fromVersion: Long,
        toVersion: Long? = null,
    ): List<EventEnvelope>

    /**
     * Gets the current version of an aggregate.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate instance
     * @return Current version, or -1 if aggregate doesn't exist
     */
    fun getCurrentVersion(
        aggregateType: String,
        aggregateId: String,
    ): Long

    /**
     * Checks if an aggregate exists in the event store.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate instance
     * @return true if at least one event exists for this aggregate
     */
    fun exists(
        aggregateType: String,
        aggregateId: String,
    ): Boolean = getCurrentVersion(aggregateType, aggregateId) >= 0

    /**
     * Loads all events of a specific type across all aggregates.
     *
     * Useful for:
     * - Building read models/projections
     * - Event replay for analytics
     *
     * @param eventType Fully qualified event type (e.g., "com.template.user.UserCreatedEvent")
     * @param fromTimestamp Starting timestamp (inclusive), null for all events
     * @param limit Maximum number of events to return
     * @return List of event envelopes matching the criteria
     */
    fun loadEventsByType(
        eventType: String,
        fromTimestamp: Instant? = null,
        limit: Int = 1000,
    ): List<EventEnvelope>

    /**
     * Loads all events from a specific timestamp for all aggregates.
     *
     * Useful for:
     * - Catch-up subscriptions
     * - Rebuilding projections from a specific point
     *
     * @param fromTimestamp Starting timestamp (inclusive)
     * @param aggregateTypes Optional filter by aggregate types
     * @param limit Maximum number of events to return
     * @return List of event envelopes ordered by timestamp
     */
    fun loadEventsFromTimestamp(
        fromTimestamp: Instant,
        aggregateTypes: List<String>? = null,
        limit: Int = 1000,
    ): List<EventEnvelope>
}

/**
 * Envelope containing a domain event with metadata.
 *
 * Provides additional context around each stored event:
 * - Position in the event stream
 * - Storage timestamp
 * - Aggregate context
 *
 * @property event The actual domain event
 * @property aggregateType Type of the aggregate that produced this event
 * @property aggregateId Identifier of the aggregate instance
 * @property version Sequential version number within the aggregate stream
 * @property globalPosition Global sequential position across all streams (optional)
 * @property storedAt Timestamp when the event was persisted
 */
data class EventEnvelope(
    val event: DomainEvent,
    val aggregateType: String,
    val aggregateId: String,
    val version: Long,
    val globalPosition: Long? = null,
    val storedAt: Instant = Instant.now(),
)

/**
 * Exception thrown when optimistic locking fails during event append.
 *
 * This indicates that another process has modified the aggregate
 * since it was loaded, and the operation should be retried.
 */
class OptimisticLockingException(
    aggregateType: String,
    aggregateId: String,
    expectedVersion: Long,
    actualVersion: Long,
) : RuntimeException(
        "Optimistic locking failed for $aggregateType($aggregateId): " +
            "expected version $expectedVersion but found $actualVersion",
    )

/**
 * Exception thrown when an aggregate is not found in the event store.
 */
class AggregateNotFoundException(
    aggregateType: String,
    aggregateId: String,
) : RuntimeException(
        "Aggregate not found: $aggregateType($aggregateId)",
    )
