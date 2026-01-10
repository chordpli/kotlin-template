package com.template.infrastructure.kafka.publisher

import com.template.infrastructure.kafka.config.KafkaTopicProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.header.internals.RecordHeader
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.event.EventListener
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import java.time.Instant

private val logger = KotlinLogging.logger {}

/**
 * 발행된 Outbox 이벤트를 나타내는 이벤트.
 * Outbox 모듈과 Kafka 모듈 간의 브리지 역할을 합니다.
 */
data class OutboxEventPublished(
    val eventId: Long,
    val aggregateType: String,
    val aggregateId: String,
    val eventType: String,
    val payload: String,
    val correlationId: String? = null,
)

/**
 * Outbox 이벤트를 Kafka로 연결합니다.
 *
 * Outbox 프로세서로부터 OutboxEventPublished 이벤트를 수신하고
 * CloudEvents 헤더와 함께 Kafka로 전달합니다.
 *
 * 이는 트랜잭셔널 Outbox 패턴 통합을 제공합니다:
 * 1. 도메인 이벤트가 Outbox 테이블에 저장됨 (트랜잭션)
 * 2. OutboxProcessor가 폴링하고 OutboxEventPublished 발행
 * 3. 이 브리지가 Kafka로 전달
 *
 * 활성화: app.event.publisher=outbox-kafka
 */
@Component
@ConditionalOnProperty(
    name = ["app.event.publisher"],
    havingValue = "outbox-kafka",
    matchIfMissing = false,
)
class OutboxKafkaBridge(
    private val kafkaTemplate: KafkaTemplate<String, Any>,
    private val topicProperties: KafkaTopicProperties,
) {
    companion object {
        // CloudEvents 1.0 헤더 이름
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
     * OutboxEventPublished를 처리하고 Kafka로 전달합니다.
     */
    @EventListener
    fun handleOutboxEvent(event: OutboxEventPublished) {
        val topic = topicProperties.resolveTopic(event.aggregateType)

        val record =
            ProducerRecord<String, Any>(
                topic,
                null, // 파티션
                event.aggregateId, // 키
                event.payload, // 값 (이미 JSON 직렬화됨)
            ).apply {
                headers().add(header(CE_SPECVERSION, "1.0"))
                headers().add(header(CE_ID, event.eventId.toString()))
                headers().add(header(CE_SOURCE, "urn:template:${event.aggregateType}"))
                headers().add(header(CE_TYPE, "com.template.${event.aggregateType}.${event.eventType}"))
                headers().add(header(CE_SUBJECT, event.aggregateId))
                headers().add(header(CE_TIME, Instant.now().toString()))
                headers().add(header(CE_DATACONTENTTYPE, "application/json"))
                event.correlationId?.let { headers().add(header(CE_CORRELATIONID, it)) }
            }

        kafkaTemplate.send(record).whenComplete { result, ex ->
            if (ex != null) {
                logger.error(ex) {
                    "Outbox 이벤트를 Kafka로 전달 실패: " +
                        "eventId=${event.eventId}, topic=$topic, type=${event.eventType}"
                }
                // 참고: Outbox 이벤트는 이미 처리된 것으로 표시되었습니다.
                // 보상 메커니즘이나 알림 구현을 고려하세요.
            } else {
                logger.debug {
                    "Outbox 이벤트를 Kafka로 전달함: " +
                        "eventId=${event.eventId}, topic=$topic, " +
                        "partition=${result.recordMetadata.partition()}, " +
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
