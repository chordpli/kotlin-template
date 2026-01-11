package com.template.core.domain.model

import com.template.core.domain.event.DomainEvent
import kotlin.jvm.Transient

/**
 * Aggregate Root를 위한 마커 인터페이스.
 *
 * Aggregate는 하나의 단위로 취급할 수 있는 도메인 객체의 클러스터입니다.
 * Aggregate Root는 외부 객체가 참조를 가질 수 있는
 * Aggregate의 유일한 멤버입니다.
 *
 * Aggregate:
 * - 고유한 식별자를 가짐 (Entity<ID>를 확장)
 * - 도메인 이벤트를 발생시킬 수 있음
 * - 비즈니스 불변식을 강제함
 *
 * @param ID Aggregate 식별자의 타입
 */
interface AggregateRoot<ID> : Entity<ID> {
    /**
     * 이 Aggregate 내에서 발생한 도메인 이벤트를 반환합니다.
     * 이벤트는 발행 후 클리어되어야 합니다.
     */
    fun domainEvents(): List<DomainEvent>

    /**
     * 모든 도메인 이벤트를 클리어합니다. 이벤트가 발행된 후 호출됩니다.
     */
    fun clearDomainEvents()
}

/**
 * 이벤트 관리 기능이 포함된 AggregateRoot의 기본 구현체.
 *
 * 서브클래스는 [id] 속성을 제공해야 합니다.
 *
 * @param ID Aggregate 식별자의 타입
 */
abstract class AbstractAggregateRoot<ID> : AggregateRoot<ID> {
    @Transient
    private val recordedEvents: MutableList<DomainEvent> = mutableListOf()

    override fun domainEvents(): List<DomainEvent> = recordedEvents.toList()

    override fun clearDomainEvents() {
        recordedEvents.clear()
    }

    /**
     * 발행할 도메인 이벤트를 등록합니다.
     */
    protected fun registerEvent(event: DomainEvent) {
        recordedEvents.add(event)
    }
}
