package com.template.core.application.port.output

import com.template.core.domain.event.DomainEvent

/**
 * 도메인 이벤트를 발행하기 위한 출력 포트.
 *
 * 인프라스트럭처 어댑터가 이 인터페이스를 구현하여
 * 메시징 시스템(Kafka, RabbitMQ 등) 또는 Spring Events와 통합합니다.
 */
interface EventPublisher {
    /**
     * 단일 도메인 이벤트를 발행합니다.
     */
    fun publish(event: DomainEvent)

    /**
     * 다수의 도메인 이벤트를 발행합니다.
     */
    fun publishAll(events: List<DomainEvent>)
}
