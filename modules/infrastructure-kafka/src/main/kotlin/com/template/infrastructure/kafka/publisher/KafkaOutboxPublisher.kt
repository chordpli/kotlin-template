package com.template.infrastructure.kafka.publisher

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.infrastructure.kafka.config.KafkaTopicProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.header.internals.RecordHeader
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets

private val logger = KotlinLogging.logger {}

/**
 * Publishes outbox events to Kafka with CloudEvents headers.
 *
 * This component listens to OutboxEventPublished from the Outbox processor
 * and forwards them to Kafka topics with proper CloudEvents headers.
 *
 * Enable with: app.event.publisher=kafka
 */
@Component
@ConditionalOnProperty(
    name = ["app.event.publisher"],
    havingValue = "kafka",
    matchIfMissing = false,
)
class KafkaOutboxPublisher(
    private val kafkaTemplate: KafkaTemplate<String, Any>,
    private val topicProperties: KafkaTopicProperties,
    private val objectMapper: ObjectMapper,
) {
    companion object {
        // CloudEvents 1.0 header prefixes
        private const val CE_SPECVERSION = "ce_specversion"
        private const val CE_ID = "ce_id"
        private const val CE_SOURCE = "ce_source"
        private const val CE_TYPE = "ce_type"
        private const val CE_SUBJECT = "ce_subject"
        private const val CE_TIME = "ce_time"
        private const val CE_DATACONTENTTYPE = "ce_datacontenttype"
        private const val CE_CORRELATIONID = "ce_correlationid"
    }

    /**
     * Publishes an outbox event to Kafka with CloudEvents headers.
     *
     * @param eventId Unique event identifier
     * @param aggregateType Type of aggregate (e.g., "user", "order")
     * @param aggregateId Unique aggregate identifier (used as Kafka key)
     * @param eventType Type of event (e.g., "UserCreated")
     * @param payload JSON serialized event data
     * @param correlationId Optional correlation ID for tracing
     */
    fun publish(
        eventId: String,
        aggregateType: String,
        aggregateId: String,
        eventType: String,
        payload: String,
        correlationId: String? = null,
    ) {
        val topic = topicProperties.resolveTopic(aggregateType)

        val record =
            ProducerRecord<String, Any>(
                topic,
                null, // partition (let Kafka decide based on key)
                aggregateId, // key for ordering
                payload, // value
            ).apply {
                // Add CloudEvents headers
                headers().add(header(CE_SPECVERSION, "1.0"))
                headers().add(header(CE_ID, eventId))
                headers().add(header(CE_SOURCE, "urn:template:$aggregateType"))
                headers().add(header(CE_TYPE, "com.template.$aggregateType.$eventType"))
                headers().add(header(CE_SUBJECT, aggregateId))
                headers().add(
                    header(
                        CE_TIME,
                        java.time.Instant
                            .now()
                            .toString(),
                    ),
                )
                headers().add(header(CE_DATACONTENTTYPE, "application/json"))
                correlationId?.let { headers().add(header(CE_CORRELATIONID, it)) }
            }

        kafkaTemplate.send(record).whenComplete { result, ex ->
            if (ex != null) {
                logger.error(ex) { "Failed to publish event to Kafka: topic=$topic, key=$aggregateId" }
            } else {
                logger.debug {
                    "Published event to Kafka: topic=$topic, partition=${result.recordMetadata.partition()}, " +
                        "offset=${result.recordMetadata.offset()}"
                }
            }
        }
    }

    private fun header(
        key: String,
        value: String,
    ): RecordHeader = RecordHeader(key, value.toByteArray(StandardCharsets.UTF_8))
}
