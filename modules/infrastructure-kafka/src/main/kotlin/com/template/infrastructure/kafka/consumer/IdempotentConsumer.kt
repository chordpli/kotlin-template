package com.template.infrastructure.kafka.consumer

import com.template.core.domain.event.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import java.time.Instant

private val logger = KotlinLogging.logger {}

/**
 * Abstract base for idempotent event consumers.
 *
 * Ensures each event is processed exactly once by tracking processed event IDs.
 * Uses a pluggable [IdempotencyStore] for persistence.
 *
 * ## How it works
 *
 * 1. Before processing, checks if event ID exists in the store
 * 2. If exists, skips processing (already handled)
 * 3. If not exists, processes the event
 * 4. After successful processing, marks event ID as processed
 *
 * ## Usage
 *
 * ```kotlin
 * @Component
 * class PaymentEventConsumer(
 *     idempotencyStore: IdempotencyStore
 * ) : IdempotentDomainEventConsumer<PaymentCompletedEvent>(idempotencyStore) {
 *
 *     override val eventType = "com.template.payment.payment-completed"
 *
 *     override suspend fun processEvent(event: PaymentCompletedEvent, metadata: EventMetadata) {
 *         // This will only execute once per unique event ID
 *         paymentService.confirmPayment(event.paymentId)
 *     }
 * }
 * ```
 *
 * @param E The domain event type
 * @see IdempotencyStore
 */
abstract class IdempotentDomainEventConsumer<E : DomainEvent>(
    private val idempotencyStore: IdempotencyStore,
) : DomainEventConsumer<E>() {
    /**
     * How long to retain processed event IDs.
     * Override to customize retention period.
     */
    open val retentionPeriod: Duration = Duration.ofDays(7)

    /**
     * Processes the event if not already processed.
     *
     * Implement your business logic here instead of [handleEvent].
     */
    abstract suspend fun processEvent(
        event: E,
        metadata: EventMetadata,
    )

    /**
     * Called when a duplicate event is detected.
     *
     * Override for custom duplicate handling (e.g., logging, metrics).
     */
    open suspend fun onDuplicate(metadata: EventMetadata) {
        logger.debug { "Skipping duplicate event: type=$eventType, id=${metadata.eventId}" }
    }

    final override suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    ) {
        val eventId = metadata.eventId
        val consumerKey = "$consumerGroup:$eventId"

        // Check if already processed
        if (idempotencyStore.isProcessed(consumerKey)) {
            onDuplicate(metadata)
            return
        }

        try {
            // Process the event
            processEvent(event, metadata)

            // Mark as processed
            idempotencyStore.markProcessed(consumerKey, retentionPeriod)

            logger.debug { "Processed event: type=$eventType, id=$eventId" }
        } catch (e: Exception) {
            // Don't mark as processed on failure
            logger.error(e) { "Failed to process event: type=$eventType, id=$eventId" }
            throw e
        }
    }
}

/**
 * Store for tracking processed event IDs.
 *
 * Implementations can use various backends:
 * - Redis (recommended for distributed systems)
 * - Database
 * - In-memory (for testing only)
 *
 * @see InMemoryIdempotencyStore
 */
interface IdempotencyStore {
    /**
     * Checks if an event ID has been processed.
     *
     * @param key Unique key (usually consumer-group:event-id)
     * @return true if the event has been processed
     */
    suspend fun isProcessed(key: String): Boolean

    /**
     * Marks an event ID as processed.
     *
     * @param key Unique key
     * @param ttl How long to retain this marker
     */
    suspend fun markProcessed(
        key: String,
        ttl: Duration,
    )

    /**
     * Removes a processed marker.
     *
     * Useful for testing or manual intervention.
     *
     * @param key Unique key
     */
    suspend fun remove(key: String)
}

/**
 * In-memory implementation of [IdempotencyStore].
 *
 * **For testing only** - not suitable for production as it doesn't
 * persist across restarts or work in distributed environments.
 */
class InMemoryIdempotencyStore : IdempotencyStore {
    private val store = mutableMapOf<String, Instant>()

    override suspend fun isProcessed(key: String): Boolean {
        val expiry = store[key] ?: return false
        if (Instant.now().isAfter(expiry)) {
            store.remove(key)
            return false
        }
        return true
    }

    override suspend fun markProcessed(
        key: String,
        ttl: Duration,
    ) {
        store[key] = Instant.now().plus(ttl)
    }

    override suspend fun remove(key: String) {
        store.remove(key)
    }

    /**
     * Clears all stored entries.
     * Useful for testing.
     */
    fun clear() {
        store.clear()
    }

    /**
     * Returns the number of stored entries.
     */
    fun size(): Int = store.size
}

/**
 * Decorator that adds idempotency to any [DomainEventConsumer].
 *
 * Use when you can't extend [IdempotentDomainEventConsumer]:
 *
 * ```kotlin
 * @Bean
 * fun idempotentUserConsumer(
 *     delegate: UserCreatedEventConsumer,
 *     store: IdempotencyStore
 * ) = IdempotencyDecorator(delegate, store)
 * ```
 */
class IdempotencyDecorator<E : DomainEvent>(
    private val delegate: DomainEventConsumer<E>,
    private val idempotencyStore: IdempotencyStore,
    private val retentionPeriod: Duration = Duration.ofDays(7),
) : DomainEventConsumer<E>() {
    override val eventType: String get() = delegate.eventType
    override val consumerGroup: String get() = delegate.consumerGroup

    override suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    ) {
        val key = "$consumerGroup:${metadata.eventId}"

        if (idempotencyStore.isProcessed(key)) {
            logger.debug { "Skipping duplicate event: type=$eventType, id=${metadata.eventId}" }
            return
        }

        delegate.handleEvent(event, metadata)
        idempotencyStore.markProcessed(key, retentionPeriod)
    }

    override suspend fun onFailure(
        event: E?,
        metadata: EventMetadata,
        exception: Throwable,
    ) {
        delegate.onFailure(event, metadata, exception)
    }

    override suspend fun beforeHandle(metadata: EventMetadata): Boolean = delegate.beforeHandle(metadata)

    override suspend fun afterHandle(
        event: E,
        metadata: EventMetadata,
    ) = delegate.afterHandle(event, metadata)
}
