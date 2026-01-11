package com.template.infrastructure.kafka.consumer

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.core.domain.event.DomainEvent
import io.cloudevents.CloudEvent
import io.cloudevents.core.CloudEventUtils
import io.cloudevents.jackson.PojoCloudEventDataMapper
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/**
 * Central dispatcher for routing CloudEvents to appropriate consumers.
 *
 * This component:
 * 1. Receives CloudEvents from Kafka
 * 2. Deserializes the event payload
 * 3. Routes to the appropriate [DomainEventConsumer]
 * 4. Handles errors and acknowledgment
 *
 * ## Configuration
 *
 * To use this dispatcher, create consumer implementations and register them:
 *
 * ```kotlin
 * @Component
 * class MyEventConsumer : DomainEventConsumer<MyEvent>() {
 *     override val eventType = "com.template.my-event"
 *     override suspend fun handleEvent(event: MyEvent, metadata: EventMetadata) {
 *         // Handle event
 *     }
 * }
 * ```
 *
 * The dispatcher will automatically discover and use registered consumers.
 *
 * @see DomainEventConsumer
 * @see MultiEventConsumer
 */
@Component
@ConditionalOnProperty(
    prefix = "spring.kafka",
    name = ["bootstrap-servers"],
)
class EventConsumerDispatcher(
    private val singleEventConsumers: List<DomainEventConsumer<*>>,
    private val multiEventConsumers: List<MultiEventConsumer>,
    private val objectMapper: ObjectMapper,
    private val eventTypeRegistry: EventTypeRegistry,
) {
    /**
     * Listens to the domain events topic and dispatches to appropriate consumers.
     *
     * Configure the topic name via `kafka.topics.domain-events` property.
     */
    @KafkaListener(
        topics = ["\${kafka.topics.domain-events:domain-events}"],
        containerFactory = "kafkaListenerContainerFactory",
    )
    fun onMessage(
        record: ConsumerRecord<String, CloudEvent>,
        acknowledgment: Acknowledgment?,
    ) {
        val cloudEvent = record.value()
        val eventType = cloudEvent.type
        val metadata = EventMetadata.from(cloudEvent)

        logger.debug {
            "Received event: type=$eventType, id=${metadata.eventId}, " +
                "topic=${record.topic()}, partition=${record.partition()}, offset=${record.offset()}"
        }

        try {
            runBlocking {
                dispatchEvent(cloudEvent, metadata)
            }
            acknowledgment?.acknowledge()
        } catch (e: Exception) {
            logger.error(e) {
                "Failed to dispatch event: type=$eventType, id=${metadata.eventId}"
            }
            // Let the error handler deal with retry/DLT
            throw e
        }
    }

    private suspend fun dispatchEvent(
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        val eventType = cloudEvent.type

        // Try single event consumers first
        val singleConsumer = singleEventConsumers.find { it.canHandle(eventType) }
        if (singleConsumer != null) {
            dispatchToSingleConsumer(singleConsumer, cloudEvent, metadata)
            return
        }

        // Try multi-event consumers
        val multiConsumer = multiEventConsumers.find { it.canHandle(eventType) }
        if (multiConsumer != null) {
            dispatchToMultiConsumer(multiConsumer, cloudEvent, metadata)
            return
        }

        logger.warn { "No consumer found for event type: $eventType" }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <E : DomainEvent> dispatchToSingleConsumer(
        consumer: DomainEventConsumer<E>,
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        try {
            if (!consumer.beforeHandle(metadata)) {
                logger.debug { "Consumer skipped event: type=${metadata.eventType}, id=${metadata.eventId}" }
                return
            }

            val eventClass =
                eventTypeRegistry.getEventClass(metadata.eventType)
                    ?: throw IllegalStateException("No class registered for event type: ${metadata.eventType}")

            val event = deserializeEvent(cloudEvent, eventClass) as E
            consumer.handleEvent(event, metadata)
            consumer.afterHandle(event, metadata)
        } catch (e: Exception) {
            consumer.onFailure(null, metadata, e)
            throw e
        }
    }

    private suspend fun dispatchToMultiConsumer(
        consumer: MultiEventConsumer,
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        val eventClass =
            eventTypeRegistry.getEventClass(metadata.eventType)
                ?: throw IllegalStateException("No class registered for event type: ${metadata.eventType}")

        val event = deserializeEvent(cloudEvent, eventClass)
        consumer.handleEvent(event, metadata)
    }

    private fun deserializeEvent(
        cloudEvent: CloudEvent,
        eventClass: Class<out DomainEvent>,
    ): DomainEvent {
        val data =
            CloudEventUtils.mapData(
                cloudEvent,
                PojoCloudEventDataMapper.from(objectMapper, eventClass),
            )
        return data?.value ?: throw IllegalStateException("Event data is null")
    }
}

/**
 * Registry for mapping event types to their corresponding classes.
 *
 * Register event types at application startup:
 *
 * ```kotlin
 * @Configuration
 * class EventTypeConfig {
 *     @Bean
 *     fun eventTypeRegistry() = EventTypeRegistry().apply {
 *         register("com.template.user.user-created", UserCreatedEvent::class.java)
 *         register("com.template.user.user-updated", UserUpdatedEvent::class.java)
 *     }
 * }
 * ```
 */
@Component
class EventTypeRegistry {
    private val registry = mutableMapOf<String, Class<out DomainEvent>>()

    /**
     * Registers an event type to its class.
     */
    fun register(
        eventType: String,
        eventClass: Class<out DomainEvent>,
    ) {
        registry[eventType] = eventClass
        logger.debug { "Registered event type: $eventType -> ${eventClass.simpleName}" }
    }

    /**
     * Registers an event type using Kotlin class.
     */
    final inline fun <reified E : DomainEvent> register(eventType: String) {
        register(eventType, E::class.java)
    }

    /**
     * Gets the event class for a given type.
     */
    fun getEventClass(eventType: String): Class<out DomainEvent>? = registry[eventType]

    /**
     * Returns all registered event types.
     */
    fun registeredTypes(): Set<String> = registry.keys.toSet()
}

/**
 * Auto-configuration for registering domain event types.
 *
 * Extend this class to configure event type mappings:
 *
 * ```kotlin
 * @Configuration
 * class UserEventTypeConfig : EventTypeAutoConfiguration() {
 *     override fun configure(registry: EventTypeRegistry) {
 *         registry.register<UserCreatedEvent>("com.template.user.user-created")
 *         registry.register<UserUpdatedEvent>("com.template.user.user-updated")
 *     }
 * }
 * ```
 */
abstract class EventTypeAutoConfiguration {
    abstract fun configure(registry: EventTypeRegistry)
}
