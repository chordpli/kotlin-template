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
 * CloudEvents 헤더와 함께 Outbox 이벤트를 Kafka로 발행합니다.
 *
 * 이 컴포넌트는 Outbox 프로세서로부터 OutboxEventPublished를 수신하고
 * 적절한 CloudEvents 헤더와 함께 Kafka 토픽으로 전달합니다.
 *
 * 활성화: app.event.publisher=kafka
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
        // CloudEvents 1.0 헤더 접두사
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
     * CloudEvents 헤더와 함께 Outbox 이벤트를 Kafka로 발행합니다.
     *
     * @param eventId 고유 이벤트 식별자
     * @param aggregateType Aggregate 타입 (예: "user", "order")
     * @param aggregateId 고유 Aggregate 식별자 (Kafka 키로 사용됨)
     * @param eventType 이벤트 타입 (예: "UserCreated")
     * @param payload JSON 직렬화된 이벤트 데이터
     * @param correlationId 추적을 위한 선택적 상관관계 ID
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
                null, // 파티션 (키에 기반하여 Kafka가 결정)
                aggregateId, // 순서 보장을 위한 키
                payload, // 값
            ).apply {
                // CloudEvents 헤더 추가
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
                logger.error(ex) { "Kafka로 이벤트 발행 실패: topic=$topic, key=$aggregateId" }
            } else {
                logger.debug {
                    "Kafka로 이벤트 발행됨: topic=$topic, partition=${result.recordMetadata.partition()}, " +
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
