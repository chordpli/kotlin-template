@file:Suppress("TooGenericExceptionCaught") // Outbox 프로세서는 이벤트 발행 중 모든 예외를 처리해야 함

package com.template.infrastructure.outbox

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.ApplicationEventPublisher
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

private val logger = KotlinLogging.logger {}

/**
 * Outbox 이벤트를 처리하고 발행합니다.
 *
 * 이 컴포넌트는 스케줄에 따라 다음 작업을 수행합니다:
 * 1. outbox 테이블에서 대기 중인 이벤트 조회
 * 2. Spring의 ApplicationEventPublisher로 발행
 *    (Kafka, RabbitMQ 등으로 대체 가능)
 * 3. 이벤트를 처리 완료 또는 실패로 표시
 * 4. 오래된 처리 완료 이벤트 정리
 *
 * 설정 (application.yml):
 * ```yaml
 * app:
 *   event:
 *     publisher: outbox
 *   outbox:
 *     enabled: true
 *     batch-size: 100
 *     retention-days: 7
 * ```
 */
@Component
@ConditionalOnProperty(
    name = ["app.outbox.enabled"],
    havingValue = "true",
    matchIfMissing = false,
)
open class OutboxProcessor(
    private val outboxRepository: OutboxRepository,
    private val applicationEventPublisher: ApplicationEventPublisher,
    private val outboxProperties: OutboxProperties,
) {
    /**
     * 대기 중인 outbox 이벤트를 처리합니다.
     * 기본적으로 5초마다 실행됩니다.
     */
    @Scheduled(fixedDelayString = "\${app.outbox.poll-interval-ms:5000}")
    @Transactional
    fun processPendingEvents() {
        val events = outboxRepository.findPendingEvents(outboxProperties.batchSize)
        if (events.isEmpty()) return

        logger.debug { "Processing ${events.size} pending outbox events" }

        // 처리 중으로 표시 (낙관적 잠금)
        val eventIds = events.map { it.id }
        val updated = outboxRepository.markAsProcessing(eventIds)
        if (updated == 0) {
            logger.debug { "Events already being processed by another instance" }
            return
        }

        events.forEach { event ->
            try {
                publishEvent(event)
                event.markAsProcessed()
                logger.debug { "Successfully processed outbox event: ${event.eventType}" }
            } catch (e: Exception) {
                logger.error(e) { "Failed to process outbox event: ${event.id}" }
                event.markAsFailed(e.message ?: "Unknown error")
            }
        }

        outboxRepository.saveAll(events)
    }

    /**
     * 최대 재시도 횟수를 초과하지 않은 실패 이벤트를 재시도합니다.
     * 기본적으로 1분마다 실행됩니다.
     */
    @Scheduled(fixedDelayString = "\${app.outbox.retry-interval-ms:60000}")
    @Transactional
    fun retryFailedEvents() {
        val events =
            outboxRepository.findFailedEventsForRetry(
                OutboxEvent.MAX_RETRY_COUNT,
                outboxProperties.batchSize,
            )
        if (events.isEmpty()) return

        logger.info { "Retrying ${events.size} failed outbox events" }

        events.forEach { event ->
            event.resetForRetry()
        }

        outboxRepository.saveAll(events)
    }

    /**
     * 오래된 처리 완료 이벤트를 정리합니다.
     * 기본적으로 1시간마다 실행됩니다.
     */
    @Scheduled(fixedDelayString = "\${app.outbox.cleanup-interval-ms:3600000}")
    @Transactional
    fun cleanupProcessedEvents() {
        val before = Instant.now().minus(outboxProperties.retentionDays.toLong(), ChronoUnit.DAYS)
        val deleted = outboxRepository.deleteProcessedEventsBefore(before)
        if (deleted > 0) {
            logger.info { "Cleaned up $deleted processed outbox events" }
        }
    }

    /**
     * 실제 메시지 브로커로 이벤트를 발행합니다.
     * Kafka, RabbitMQ 등과 통합하려면 이 메서드를 오버라이드하세요.
     */
    protected open fun publishEvent(event: OutboxEvent) {
        // 기본: Spring ApplicationEventPublisher로 발행
        // 운영 환경에서는 Kafka/RabbitMQ 발행으로 대체
        applicationEventPublisher.publishEvent(
            OutboxEventPublished(
                eventId = event.id,
                aggregateType = event.aggregateType,
                aggregateId = event.aggregateId,
                eventType = event.eventType,
                payload = event.payload,
            ),
        )
    }
}

/**
 * Outbox 이벤트가 처리될 때 발행되는 이벤트.
 * 추가 처리 또는 로깅을 위해 리스닝할 수 있습니다.
 */
data class OutboxEventPublished(
    val eventId: Long,
    val aggregateType: String,
    val aggregateId: String,
    val eventType: String,
    val payload: String,
)
