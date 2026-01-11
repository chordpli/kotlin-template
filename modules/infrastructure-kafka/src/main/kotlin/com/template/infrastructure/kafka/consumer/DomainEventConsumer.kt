package com.template.infrastructure.kafka.consumer

import com.template.core.domain.event.CloudEventEnvelope
import com.template.core.domain.event.DomainEvent
import io.cloudevents.CloudEvent
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Abstract base for consuming domain events from Kafka.
 *
 * Provides structured handling of CloudEvents-formatted domain events
 * with built-in error handling, logging, and idempotency support.
 *
 * ## Usage
 *
 * ```kotlin
 * @Component
 * class UserCreatedEventConsumer(
 *     private val notificationService: NotificationService
 * ) : DomainEventConsumer<UserCreatedEvent>() {
 *
 *     override val eventType = "com.template.user.user-created"
 *
 *     override suspend fun handleEvent(event: UserCreatedEvent, metadata: EventMetadata) {
 *         notificationService.sendWelcomeEmail(event.email)
 *     }
 * }
 * ```
 *
 * ## Idempotency
 *
 * The consumer provides event ID through [EventMetadata] for idempotency checks.
 * Implement idempotency in your [handleEvent] method using the event ID.
 *
 * @param E The domain event type this consumer handles
 */
abstract class DomainEventConsumer<E : DomainEvent> {
    /**
     * The CloudEvents event type this consumer handles.
     *
     * Example: "com.template.user.user-created"
     */
    abstract val eventType: String

    /**
     * Consumer group ID for this consumer.
     * Defaults to eventType-based naming.
     */
    open val consumerGroup: String
        get() = "${eventType.replace(".", "-")}-consumer"

    /**
     * Handles the domain event.
     *
     * Implement your business logic here. This method is called
     * after the event has been validated and deserialized.
     *
     * @param event The domain event to handle
     * @param metadata Event metadata including ID, timestamp, source
     */
    abstract suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    )

    /**
     * Called when event handling fails after all retries.
     *
     * Override to implement custom failure handling (e.g., alerting).
     *
     * @param event The event that failed to process
     * @param metadata Event metadata
     * @param exception The exception that caused the failure
     */
    open suspend fun onFailure(
        event: E?,
        metadata: EventMetadata,
        exception: Throwable,
    ) {
        logger.error(exception) {
            "Failed to process event: type=$eventType, id=${metadata.eventId}"
        }
    }

    /**
     * Called before handling the event.
     *
     * Override to implement pre-processing logic (e.g., validation, metrics).
     *
     * @param metadata Event metadata
     * @return true to continue processing, false to skip this event
     */
    open suspend fun beforeHandle(metadata: EventMetadata): Boolean = true

    /**
     * Called after successful event handling.
     *
     * Override to implement post-processing logic (e.g., metrics, logging).
     *
     * @param event The processed event
     * @param metadata Event metadata
     */
    open suspend fun afterHandle(
        event: E,
        metadata: EventMetadata,
    ) {
        logger.debug { "Successfully processed event: type=$eventType, id=${metadata.eventId}" }
    }

    /**
     * Determines if this consumer should handle the given event type.
     *
     * @param cloudEventType The CloudEvents type attribute
     * @return true if this consumer handles this event type
     */
    fun canHandle(cloudEventType: String): Boolean = cloudEventType == eventType
}

/**
 * Metadata extracted from the CloudEvent envelope.
 *
 * @property eventId Unique event identifier (for idempotency)
 * @property eventType CloudEvents type
 * @property source Event source URI
 * @property subject Event subject (usually aggregate ID)
 * @property timestamp Event timestamp as ISO-8601 string
 * @property correlationId Optional correlation ID for distributed tracing
 * @property causationId Optional causation ID linking to triggering event
 * @property headers Additional headers from Kafka record
 */
data class EventMetadata(
    val eventId: String,
    val eventType: String,
    val source: String,
    val subject: String?,
    val timestamp: String?,
    val correlationId: String? = null,
    val causationId: String? = null,
    val headers: Map<String, String> = emptyMap(),
) {
    companion object {
        /**
         * Creates EventMetadata from a CloudEvent.
         */
        fun from(cloudEvent: CloudEvent): EventMetadata =
            EventMetadata(
                eventId = cloudEvent.id,
                eventType = cloudEvent.type,
                source = cloudEvent.source.toString(),
                subject = cloudEvent.subject,
                timestamp = cloudEvent.time?.toString(),
                correlationId = cloudEvent.getExtension("correlationid")?.toString(),
                causationId = cloudEvent.getExtension("causationid")?.toString(),
            )

        /**
         * Creates EventMetadata from a CloudEventEnvelope.
         */
        fun from(envelope: CloudEventEnvelope<*>): EventMetadata =
            EventMetadata(
                eventId = envelope.id,
                eventType = envelope.type,
                source = envelope.source,
                subject = envelope.subject,
                timestamp = envelope.time,
            )
    }
}

/**
 * Consumer that handles multiple event types.
 *
 * Use when a single consumer needs to handle related events
 * from the same aggregate or domain.
 *
 * ## Usage
 *
 * ```kotlin
 * @Component
 * class UserEventConsumer : MultiEventConsumer() {
 *
 *     override val eventTypes = setOf(
 *         "com.template.user.user-created",
 *         "com.template.user.user-updated",
 *         "com.template.user.user-deleted"
 *     )
 *
 *     override suspend fun handleEvent(event: DomainEvent, metadata: EventMetadata) {
 *         when (event) {
 *             is UserCreatedEvent -> handleCreated(event)
 *             is UserUpdatedEvent -> handleUpdated(event)
 *             is UserDeletedEvent -> handleDeleted(event)
 *         }
 *     }
 * }
 * ```
 */
abstract class MultiEventConsumer {
    /**
     * Set of event types this consumer handles.
     */
    abstract val eventTypes: Set<String>

    /**
     * Consumer group ID.
     */
    abstract val consumerGroup: String

    /**
     * Handles any of the supported domain events.
     */
    abstract suspend fun handleEvent(
        event: DomainEvent,
        metadata: EventMetadata,
    )

    /**
     * Determines if this consumer handles the given event type.
     */
    fun canHandle(eventType: String): Boolean = eventType in eventTypes
}
