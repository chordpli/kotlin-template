package com.template.infrastructure.persistence

import com.template.core.application.port.output.EventPublisher
import com.template.core.domain.event.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/**
 * Spring Events 기반 EventPublisher 구현체.
 *
 * Spring의 ApplicationEventPublisher를 통해 도메인 이벤트를 발행합니다.
 * 다음 환경에 적합한 간단한 인메모리 구현체입니다:
 * - 개발 및 테스트 환경
 * - 단일 인스턴스 배포
 * - 최종 일관성(Eventual Consistency)이 필요하지 않은 시나리오
 *
 * 다중 인스턴스를 사용하는 운영 환경에서는 application properties에서
 * `app.event.publisher=outbox`를 설정하여 OutboxEventPublisher를 사용하세요.
 *
 * @see com.template.infrastructure.outbox.OutboxEventPublisher
 */
@Component
@ConditionalOnProperty(
    name = ["app.event.publisher"],
    havingValue = "spring",
    matchIfMissing = true,
)
class SpringEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher,
) : EventPublisher {
    override fun publish(event: DomainEvent) {
        logger.debug {
            "Publishing event: ${event.javaClass.simpleName} " +
                "for ${event.aggregateType}(${event.aggregateId})"
        }
        applicationEventPublisher.publishEvent(event)
    }

    override fun publishAll(events: List<DomainEvent>) {
        events.forEach { publish(it) }
    }
}
