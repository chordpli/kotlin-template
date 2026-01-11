package com.template.core.application.port.output

import java.time.Instant

/**
 * Event Sourcing 최적화를 위한 Snapshot Store 출력 포트.
 *
 * 스냅샷은 재생할 이벤트 수를 줄여
 * 더 빠른 재구성을 가능하게 하는 Aggregate 상태의 주기적 캡처입니다.
 *
 * ## 전략
 *
 * 다음을 기반으로 스냅샷을 생성합니다:
 * - 이벤트 수 임계값 (예: 100개 이벤트마다)
 * - 시간 간격 (예: 매일)
 * - 명시적 트리거 (예: 주요 상태 변경 후)
 *
 * ## 사용법
 *
 * ```kotlin
 * class OrderRepository(
 *     private val eventStore: EventStore,
 *     private val snapshotStore: SnapshotStore
 * ) {
 *     fun load(orderId: OrderId): Order {
 *         val aggregateId = orderId.value.toString()
 *
 *         // 먼저 스냅샷에서 로드 시도
 *         val snapshot = snapshotStore.loadLatest("Order", aggregateId)
 *
 *         return if (snapshot != null) {
 *             // 스냅샷 + 이후 이벤트로 재구축
 *             val order = deserialize(snapshot.data)
 *             val events = eventStore.loadEvents("Order", aggregateId, snapshot.version)
 *             order.rehydrate(events)
 *         } else {
 *             // 모든 이벤트로 재구축
 *             val events = eventStore.loadEvents("Order", aggregateId)
 *             Order.rehydrate(events)
 *         }
 *     }
 *
 *     fun save(order: Order) {
 *         eventStore.append("Order", order.id.toString(), order.domainEvents())
 *
 *         // 임계값 초과 시 스냅샷 생성
 *         if (order.version % 100 == 0L) {
 *             snapshotStore.save(
 *                 aggregateType = "Order",
 *                 aggregateId = order.id.toString(),
 *                 version = order.version,
 *                 data = serialize(order)
 *             )
 *         }
 *     }
 * }
 * ```
 *
 * @see EventStore
 * @see Snapshot
 */
interface SnapshotStore {
    /**
     * Aggregate 상태의 스냅샷을 저장합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate의 고유 식별자
     * @param version 이 스냅샷이 생성된 시점의 이벤트 버전
     * @param data 직렬화된 Aggregate 상태
     * @param metadata 스냅샷에 대한 선택적 메타데이터
     */
    fun save(
        aggregateType: String,
        aggregateId: String,
        version: Long,
        data: ByteArray,
        metadata: Map<String, String> = emptyMap(),
    )

    /**
     * Aggregate의 최신 스냅샷을 로드합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate의 고유 식별자
     * @return 최신 스냅샷, 또는 스냅샷이 없으면 null
     */
    fun loadLatest(
        aggregateType: String,
        aggregateId: String,
    ): Snapshot?

    /**
     * 특정 버전 이하의 스냅샷을 로드합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate의 고유 식별자
     * @param maxVersion 고려할 최대 버전
     * @return 지정된 버전 이하의 스냅샷, 또는 null
     */
    fun loadAtVersion(
        aggregateType: String,
        aggregateId: String,
        maxVersion: Long,
    ): Snapshot?

    /**
     * Aggregate의 모든 스냅샷을 삭제합니다.
     *
     * Aggregate가 삭제되거나 정리할 때 호출됩니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate의 고유 식별자
     * @return 삭제된 스냅샷 수
     */
    fun deleteAll(
        aggregateType: String,
        aggregateId: String,
    ): Int

    /**
     * 특정 버전보다 오래된 스냅샷을 삭제합니다.
     *
     * 최근 스냅샷을 유지하면서 정리하는 데 유용합니다.
     *
     * @param aggregateType Aggregate 유형
     * @param aggregateId Aggregate의 고유 식별자
     * @param beforeVersion 이 버전보다 작은 스냅샷 삭제
     * @return 삭제된 스냅샷 수
     */
    fun deleteOlderThan(
        aggregateType: String,
        aggregateId: String,
        beforeVersion: Long,
    ): Int
}

/**
 * Aggregate 상태의 스냅샷을 나타냅니다.
 *
 * @property aggregateType Aggregate 유형
 * @property aggregateId Aggregate의 고유 식별자
 * @property version 이 스냅샷이 생성된 시점의 이벤트 버전
 * @property data 직렬화된 Aggregate 상태
 * @property metadata 스냅샷에 대한 추가 메타데이터
 * @property createdAt 스냅샷이 생성된 타임스탬프
 */
data class Snapshot(
    val aggregateType: String,
    val aggregateId: String,
    val version: Long,
    val data: ByteArray,
    val metadata: Map<String, String> = emptyMap(),
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Snapshot

        if (aggregateType != other.aggregateType) return false
        if (aggregateId != other.aggregateId) return false
        if (version != other.version) return false

        return true
    }

    override fun hashCode(): Int {
        var result = aggregateType.hashCode()
        result = 31 * result + aggregateId.hashCode()
        result = 31 * result + version.hashCode()
        return result
    }
}

/**
 * 스냅샷 전략 설정.
 *
 * @property eventCountThreshold 이 수의 이벤트 후 스냅샷 생성 (0 = 비활성화)
 * @property timeIntervalSeconds 이 초 후 스냅샷 생성 (0 = 비활성화)
 * @property retainCount Aggregate당 유지할 최근 스냅샷 수
 */
data class SnapshotStrategy(
    val eventCountThreshold: Int = 100,
    val timeIntervalSeconds: Long = 0,
    val retainCount: Int = 3,
) {
    companion object {
        /**
         * 기본 전략: 100개 이벤트마다 스냅샷, 3개 유지.
         */
        val DEFAULT = SnapshotStrategy()

        /**
         * 적극적 전략: 높은 이벤트 볼륨 Aggregate용.
         */
        val AGGRESSIVE = SnapshotStrategy(eventCountThreshold = 50, retainCount = 5)

        /**
         * 보수적 전략: 낮은 이벤트 볼륨 Aggregate용.
         */
        val CONSERVATIVE = SnapshotStrategy(eventCountThreshold = 500, retainCount = 2)

        /**
         * 비활성화 - 자동 스냅샷 없음.
         */
        val DISABLED = SnapshotStrategy(eventCountThreshold = 0, timeIntervalSeconds = 0)
    }

    /**
     * 이 전략에 따라 스냅샷을 생성해야 하는지 결정합니다.
     *
     * @param eventsSinceLastSnapshot 마지막 스냅샷 이후 이벤트 수
     * @param secondsSinceLastSnapshot 마지막 스냅샷 이후 초
     * @return 스냅샷을 생성해야 하면 true
     */
    fun shouldTakeSnapshot(
        eventsSinceLastSnapshot: Int,
        secondsSinceLastSnapshot: Long = 0,
    ): Boolean {
        if (eventCountThreshold > 0 && eventsSinceLastSnapshot >= eventCountThreshold) {
            return true
        }
        if (timeIntervalSeconds > 0 && secondsSinceLastSnapshot >= timeIntervalSeconds) {
            return true
        }
        return false
    }
}
