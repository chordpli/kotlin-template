package com.template.core.application.port.output

import com.template.core.domain.event.DomainEvent
import java.time.Instant

/**
 * Event Sourcing을 위한 Event Store 출력 포트.
 *
 * Event Sourced Aggregate를 위한 도메인 이벤트의 영속화와 조회를 제공합니다.
 * 다양한 스토리지 백엔드(PostgreSQL, EventStoreDB, Kafka 등)로
 * 구현할 수 있는 추상화입니다.
 *
 * ## 사용법
 *
 * ```kotlin
 * class OrderEventStore(
 *     private val eventStore: EventStore
 * ) {
 *     fun save(order: Order) {
 *         val events = order.domainEvents()
 *         eventStore.append(
 *             aggregateType = "Order",
 *             aggregateId = order.id.value.toString(),
 *             events = events,
 *             expectedVersion = order.version
 *         )
 *     }
 *
 *     fun load(orderId: OrderId): Order {
 *         val events = eventStore.loadEvents(
 *             aggregateType = "Order",
 *             aggregateId = orderId.value.toString()
 *         )
 *         return Order.rehydrate(events)
 *     }
 * }
 * ```
 *
 * ## Event Sourcing 패턴
 *
 * 현재 상태를 저장하는 대신, 그 상태에 이르게 한 이벤트의 시퀀스를 저장합니다:
 * 1. 새로운 이벤트를 스토어에 추가
 * 2. 이벤트를 재생하여 Aggregate 상태 재구축
 * 3. 성능 최적화를 위해 스냅샷 사용
 *
 * @see DomainEvent
 * @see EventEnvelope
 */
interface EventStore {
    /**
     * 특정 Aggregate에 대한 이벤트를 Event Store에 추가합니다.
     *
     * @param aggregateType Aggregate 유형 (예: "Order", "User")
     * @param aggregateId Aggregate 인스턴스의 고유 식별자
     * @param events 추가할 도메인 이벤트 목록
     * @param expectedVersion 낙관적 동시성을 위한 예상 현재 버전
     *                        새 Aggregate의 경우 버전 체크를 건너뛰려면 -1 전달
     * @throws OptimisticLockingException expectedVersion이 현재 버전과 일치하지 않을 경우
     */
    fun append(
        aggregateType: String,
        aggregateId: String,
        events: List<DomainEvent>,
        expectedVersion: Long = -1,
    )

    /**
     * 특정 Aggregate의 모든 이벤트를 로드합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate 인스턴스의 고유 식별자
     * @param fromVersion 시작 버전 (배타적), 기본값 0 (모두 로드)
     * @return 발생 순서대로 정렬된 이벤트 엔벨로프 목록
     */
    fun loadEvents(
        aggregateType: String,
        aggregateId: String,
        fromVersion: Long = 0,
    ): List<EventEnvelope>

    /**
     * 특정 버전부터 Aggregate의 이벤트를 로드합니다.
     *
     * 다음 용도로 유용합니다:
     * - 스냅샷 이후의 이벤트 로딩
     * - 오래된 Aggregate의 점진적 이벤트 로딩
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate 인스턴스의 고유 식별자
     * @param fromVersion 시작 버전 (배타적)
     * @param toVersion 종료 버전 (포함), 이후 모든 이벤트는 null
     * @return 지정된 범위의 이벤트 엔벨로프 목록
     */
    fun loadEventRange(
        aggregateType: String,
        aggregateId: String,
        fromVersion: Long,
        toVersion: Long? = null,
    ): List<EventEnvelope>

    /**
     * Aggregate의 현재 버전을 가져옵니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate 인스턴스의 고유 식별자
     * @return 현재 버전, 또는 Aggregate가 존재하지 않으면 -1
     */
    fun getCurrentVersion(
        aggregateType: String,
        aggregateId: String,
    ): Long

    /**
     * Event Store에 Aggregate가 존재하는지 확인합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate 인스턴스의 고유 식별자
     * @return 이 Aggregate에 대한 이벤트가 하나 이상 존재하면 true
     */
    fun exists(
        aggregateType: String,
        aggregateId: String,
    ): Boolean = getCurrentVersion(aggregateType, aggregateId) >= 0

    /**
     * 모든 Aggregate에서 특정 유형의 이벤트를 모두 로드합니다.
     *
     * 다음 용도로 유용합니다:
     * - 읽기 모델/프로젝션 구축
     * - 분석을 위한 이벤트 재생
     *
     * @param eventType 정규화된 이벤트 유형 (예: "com.template.user.UserCreatedEvent")
     * @param fromTimestamp 시작 타임스탬프 (포함), 모든 이벤트는 null
     * @param limit 반환할 최대 이벤트 수
     * @return 조건에 맞는 이벤트 엔벨로프 목록
     */
    fun loadEventsByType(
        eventType: String,
        fromTimestamp: Instant? = null,
        limit: Int = 1000,
    ): List<EventEnvelope>

    /**
     * 모든 Aggregate에서 특정 타임스탬프 이후의 이벤트를 로드합니다.
     *
     * 다음 용도로 유용합니다:
     * - 캐치업 구독
     * - 특정 지점부터 프로젝션 재구축
     *
     * @param fromTimestamp 시작 타임스탬프 (포함)
     * @param aggregateTypes Aggregate 유형별 선택적 필터
     * @param limit 반환할 최대 이벤트 수
     * @return 타임스탬프 순으로 정렬된 이벤트 엔벨로프 목록
     */
    fun loadEventsFromTimestamp(
        fromTimestamp: Instant,
        aggregateTypes: List<String>? = null,
        limit: Int = 1000,
    ): List<EventEnvelope>
}

/**
 * 메타데이터와 함께 도메인 이벤트를 포함하는 엔벨로프.
 *
 * 저장된 각 이벤트에 대한 추가 컨텍스트를 제공합니다:
 * - 이벤트 스트림에서의 위치
 * - 저장 타임스탬프
 * - Aggregate 컨텍스트
 *
 * @property event 실제 도메인 이벤트
 * @property aggregateType 이 이벤트를 생성한 Aggregate 유형
 * @property aggregateId Aggregate 인스턴스의 식별자
 * @property version Aggregate 스트림 내의 순차 버전 번호
 * @property globalPosition 모든 스트림에서의 전역 순차 위치 (선택적)
 * @property storedAt 이벤트가 영속화된 타임스탬프
 */
data class EventEnvelope(
    val event: DomainEvent,
    val aggregateType: String,
    val aggregateId: String,
    val version: Long,
    val globalPosition: Long? = null,
    val storedAt: Instant = Instant.now(),
)

/**
 * 이벤트 추가 시 낙관적 잠금이 실패할 때 발생하는 예외.
 *
 * 다른 프로세스가 Aggregate가 로드된 이후에 수정했음을 나타내며,
 * 작업을 재시도해야 합니다.
 */
class OptimisticLockingException(
    aggregateType: String,
    aggregateId: String,
    expectedVersion: Long,
    actualVersion: Long,
) : RuntimeException(
        "$aggregateType($aggregateId)에 대한 낙관적 잠금 실패: " +
            "예상 버전 $expectedVersion, 실제 버전 $actualVersion",
    )

/**
 * Event Store에서 Aggregate를 찾을 수 없을 때 발생하는 예외.
 */
class AggregateNotFoundException(
    aggregateType: String,
    aggregateId: String,
) : RuntimeException(
        "Aggregate를 찾을 수 없음: $aggregateType($aggregateId)",
    )
