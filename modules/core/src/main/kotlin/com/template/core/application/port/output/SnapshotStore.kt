package com.template.core.application.port.output

import java.time.Instant

/**
 * Snapshot Store Output Port for Event Sourcing optimization.
 *
 * Snapshots are periodic captures of aggregate state that allow
 * faster reconstruction by reducing the number of events to replay.
 *
 * ## Strategy
 *
 * Take snapshots based on:
 * - Event count threshold (e.g., every 100 events)
 * - Time interval (e.g., daily)
 * - Explicit triggers (e.g., after major state changes)
 *
 * ## Usage
 *
 * ```kotlin
 * class OrderRepository(
 *     private val eventStore: EventStore,
 *     private val snapshotStore: SnapshotStore
 * ) {
 *     fun load(orderId: OrderId): Order {
 *         val aggregateId = orderId.value.toString()
 *
 *         // Try to load from snapshot first
 *         val snapshot = snapshotStore.loadLatest("Order", aggregateId)
 *
 *         return if (snapshot != null) {
 *             // Rebuild from snapshot + subsequent events
 *             val order = deserialize(snapshot.data)
 *             val events = eventStore.loadEvents("Order", aggregateId, snapshot.version)
 *             order.rehydrate(events)
 *         } else {
 *             // Rebuild from all events
 *             val events = eventStore.loadEvents("Order", aggregateId)
 *             Order.rehydrate(events)
 *         }
 *     }
 *
 *     fun save(order: Order) {
 *         eventStore.append("Order", order.id.toString(), order.domainEvents())
 *
 *         // Take snapshot if threshold exceeded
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
     * Saves a snapshot of aggregate state.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate
     * @param version Event version at which this snapshot was taken
     * @param data Serialized aggregate state
     * @param metadata Optional metadata about the snapshot
     */
    fun save(
        aggregateType: String,
        aggregateId: String,
        version: Long,
        data: ByteArray,
        metadata: Map<String, String> = emptyMap(),
    )

    /**
     * Loads the latest snapshot for an aggregate.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate
     * @return Latest snapshot or null if no snapshot exists
     */
    fun loadLatest(
        aggregateType: String,
        aggregateId: String,
    ): Snapshot?

    /**
     * Loads a snapshot at or before a specific version.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate
     * @param maxVersion Maximum version to consider
     * @return Snapshot at or before the specified version, or null
     */
    fun loadAtVersion(
        aggregateType: String,
        aggregateId: String,
        maxVersion: Long,
    ): Snapshot?

    /**
     * Deletes all snapshots for an aggregate.
     *
     * Called when an aggregate is deleted or for cleanup.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate
     * @return Number of snapshots deleted
     */
    fun deleteAll(
        aggregateType: String,
        aggregateId: String,
    ): Int

    /**
     * Deletes snapshots older than a specific version.
     *
     * Useful for cleanup while keeping recent snapshots.
     *
     * @param aggregateType Type of the aggregate
     * @param aggregateId Unique identifier of the aggregate
     * @param beforeVersion Delete snapshots with version less than this
     * @return Number of snapshots deleted
     */
    fun deleteOlderThan(
        aggregateType: String,
        aggregateId: String,
        beforeVersion: Long,
    ): Int
}

/**
 * Represents a snapshot of aggregate state.
 *
 * @property aggregateType Type of the aggregate
 * @property aggregateId Unique identifier of the aggregate
 * @property version Event version at which this snapshot was taken
 * @property data Serialized aggregate state
 * @property metadata Additional metadata about the snapshot
 * @property createdAt Timestamp when the snapshot was created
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
 * Configuration for snapshot strategy.
 *
 * @property eventCountThreshold Take snapshot after this many events (0 = disabled)
 * @property timeIntervalSeconds Take snapshot after this many seconds (0 = disabled)
 * @property retainCount Number of recent snapshots to retain per aggregate
 */
data class SnapshotStrategy(
    val eventCountThreshold: Int = 100,
    val timeIntervalSeconds: Long = 0,
    val retainCount: Int = 3,
) {
    companion object {
        /**
         * Default strategy: snapshot every 100 events, retain 3 snapshots.
         */
        val DEFAULT = SnapshotStrategy()

        /**
         * Aggressive strategy for high-event-volume aggregates.
         */
        val AGGRESSIVE = SnapshotStrategy(eventCountThreshold = 50, retainCount = 5)

        /**
         * Conservative strategy for low-event-volume aggregates.
         */
        val CONSERVATIVE = SnapshotStrategy(eventCountThreshold = 500, retainCount = 2)

        /**
         * Disabled - no automatic snapshots.
         */
        val DISABLED = SnapshotStrategy(eventCountThreshold = 0, timeIntervalSeconds = 0)
    }

    /**
     * Determines if a snapshot should be taken based on this strategy.
     *
     * @param eventsSinceLastSnapshot Number of events since last snapshot
     * @param secondsSinceLastSnapshot Seconds since last snapshot
     * @return true if a snapshot should be taken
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
