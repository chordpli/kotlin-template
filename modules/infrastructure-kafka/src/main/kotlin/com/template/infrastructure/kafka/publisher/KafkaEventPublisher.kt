package com.template.infrastructure.kafka.publisher

import com.template.core.application.port.output.EventPublisher
import com.template.core.domain.event.CloudEventEnvelope
import com.template.core.domain.event.DomainEvent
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
 * EventPublisher 포트를 구현하는 직접 Kafka 이벤트 발행자.
 *
 * CloudEvents 헤더와 함께 도메인 이벤트를 Kafka로 직접 발행합니다.
 * 트랜잭션 안전성을 위해 Outbox 패턴 사용을 고려하세요
 * (app.event.publisher=outbox 설정을 통해 활성화).
 *
 * 토픽 명명 규칙: {topicPrefix}.{aggregateType} (예: com.template.user)
 * 파티션 키: aggregateId (Aggregate당 순서 보장)
 *
 * 활성화: app.event.publisher=kafka-direct (kafka 모듈이 활성 상태일 때 기본값)
 */
@Component
@ConditionalOnProperty(
    name = ["app.event.publisher"],
    havingValue = "kafka-direct",
    matchIfMissing = true,
)
class KafkaEventPublisher(
    private val kafkaTemplate: KafkaTemplate<String, Any>,
    private val topicProperties: KafkaTopicProperties,
) : EventPublisher {
    companion object {
        // CloudEvents 1.0 헤더 이름 (Kafka용 ce_ 접두사 사용)
        private const val CE_SPECVERSION = "ce_specversion"
        private const val CE_ID = "ce_id"
        private const val CE_SOURCE = "ce_source"
        private const val CE_TYPE = "ce_type"
        private const val CE_SUBJECT = "ce_subject"
        private const val CE_TIME = "ce_time"
        private const val CE_DATACONTENTTYPE = "ce_datacontenttype"
        private const val CE_EVENTVERSION = "ce_eventversion"
        private const val CE_CORRELATIONID = "ce_correlationid"
        private const val CE_CAUSATIONID = "ce_causationid"
    }

    override fun publish(event: DomainEvent) {
        val envelope = CloudEventEnvelope.from(event, event)
        val topic = topicProperties.resolveTopic(event.aggregateType)

        val record = createProducerRecord(topic, event, envelope)

        kafkaTemplate.send(record).whenComplete { result, ex ->
            if (ex != null) {
                logger.error(ex) {
                    "이벤트 발행 실패: topic=$topic, type=${event.eventType}, " +
                        "aggregateId=${event.aggregateId}"
                }
                // 참고: 운영 환경에서는 재시도 또는 폴백 메커니즘 구현을 고려하세요
            } else {
                logger.debug {
                    "이벤트 발행됨: topic=$topic, partition=${result.recordMetadata.partition()}, " +
                        "offset=${result.recordMetadata.offset()}, type=${event.eventType}"
                }
            }
        }
    }

    override fun publishAll(events: List<DomainEvent>) {
        events.forEach { publish(it) }
    }

    private fun createProducerRecord(
        topic: String,
        event: DomainEvent,
        envelope: CloudEventEnvelope<DomainEvent>,
    ): ProducerRecord<String, Any> =
        ProducerRecord<String, Any>(
            topic,
            null, // 파티션 (키에 기반하여 Kafka가 결정)
            event.aggregateId, // 순서 보장을 위한 키
            envelope, // 값
        ).apply {
            // 상호 운용성을 위한 CloudEvents 헤더 추가
            headers().add(header(CE_SPECVERSION, envelope.specversion))
            headers().add(header(CE_ID, envelope.id))
            headers().add(header(CE_SOURCE, envelope.source))
            headers().add(header(CE_TYPE, envelope.type))
            envelope.subject?.let { headers().add(header(CE_SUBJECT, it)) }
            headers().add(header(CE_TIME, envelope.time))
            headers().add(header(CE_DATACONTENTTYPE, envelope.datacontenttype))
            headers().add(header(CE_EVENTVERSION, envelope.eventversion.toString()))
            envelope.correlationid?.let { headers().add(header(CE_CORRELATIONID, it)) }
            envelope.causationid?.let { headers().add(header(CE_CAUSATIONID, it)) }
        }

    private fun header(
        key: String,
        value: String,
    ): RecordHeader = RecordHeader(key, value.toByteArray(StandardCharsets.UTF_8))
}
