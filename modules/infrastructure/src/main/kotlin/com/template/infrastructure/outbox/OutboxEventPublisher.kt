package com.template.infrastructure.outbox

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.common.id.TsidGenerator
import com.template.core.application.port.output.EventPublisher
import com.template.core.domain.event.CloudEventEnvelope
import com.template.core.domain.event.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

/**
 * Outbox 패턴을 사용하는 EventPublisher 구현체.
 *
 * 이벤트를 메시지 브로커에 직접 발행하는 대신,
 * 도메인 변경과 동일한 트랜잭션 내에서 outbox 테이블에 이벤트를 저장합니다.
 *
 * 별도의 프로세스(OutboxProcessor)가 outbox 테이블에서 이벤트를 읽어
 * 실제 메시지 브로커에 발행합니다.
 *
 * 장점:
 * - 원자성(Atomic): 이벤트 생성이 동일한 트랜잭션의 일부
 * - 신뢰성(Reliable): 이벤트가 발행 전에 영속화됨
 * - 복구 가능(Recoverable): 실패한 이벤트를 재시도할 수 있음
 *
 * 사용법:
 * ```kotlin
 * @Service
 * class MyService(
 *     private val eventPublisher: EventPublisher, // OutboxEventPublisher가 주입됨
 * ) {
 *     @Transactional
 *     fun doSomething() {
 *         // ... 도메인 로직 ...
 *         eventPublisher.publish(event) // outbox 테이블에 저장됨
 *     }
 * }
 * ```
 */
@Component
@ConditionalOnProperty(
    name = ["app.event.publisher"],
    havingValue = "outbox",
)
class OutboxEventPublisher(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper,
) : EventPublisher {
    @Transactional
    override fun publish(event: DomainEvent) {
        val outboxEvent = createOutboxEvent(event)
        outboxRepository.save(outboxEvent)
        logger.debug { "Event stored in outbox: ${event.eventType} for ${event.aggregateType}/${event.aggregateId}" }
    }

    @Transactional
    override fun publishAll(events: List<DomainEvent>) {
        if (events.isEmpty()) return

        val outboxEvents = events.map { createOutboxEvent(it) }
        outboxRepository.saveAll(outboxEvents)
        logger.debug { "Stored ${events.size} events in outbox" }
    }

    private fun createOutboxEvent(event: DomainEvent): OutboxEvent {
        val envelope = CloudEventEnvelope.from(event, event)
        val payload = objectMapper.writeValueAsString(envelope)

        return OutboxEvent(
            id = TsidGenerator.generate(),
            aggregateType = event.aggregateType,
            aggregateId = event.aggregateId,
            eventType = event.eventType,
            payload = payload,
        )
    }
}
