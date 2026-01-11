package com.template.infrastructure.outbox

import com.template.infrastructure.persistence.MinimalBaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Index
import jakarta.persistence.Lob
import jakarta.persistence.Table
import java.time.Instant

/**
 * 신뢰성 있는 이벤트 발행을 위한 Outbox 패턴 엔티티.
 *
 * Outbox 패턴은 데이터베이스 변경과 이벤트 발행이 원자적으로 이루어지도록 보장합니다.
 * 이벤트는 먼저 동일한 트랜잭션 내에서 outbox 테이블에 저장된 후,
 * 별도의 프로세스에 의해 비동기적으로 발행됩니다.
 *
 * 장점:
 * - 전달 보장: 이벤트가 발행 전에 영속화됨
 * - 원자성: DB 변경과 이벤트 생성이 동일한 트랜잭션에서 수행
 * - 재시도 가능: 실패한 이벤트를 재시도할 수 있음
 * - 순서 보장: 이벤트가 생성 시간(TSID) 순서로 처리됨
 *
 * @see <a href="https://microservices.io/patterns/data/transactional-outbox.html">Transactional Outbox Pattern</a>
 */
@Entity
@Table(
    name = "outbox_events",
    indexes = [
        Index(name = "idx_outbox_status", columnList = "status"),
        Index(name = "idx_outbox_aggregate", columnList = "aggregateType, aggregateId"),
        Index(name = "idx_outbox_created", columnList = "createdAt"),
    ],
)
class OutboxEvent(
    id: Long,
    /** 이 이벤트를 생성한 Aggregate 타입. 예: "User", "Order", "Payment" */
    @Column(nullable = false, length = 100)
    val aggregateType: String,
    /** 이 이벤트를 생성한 Aggregate의 식별자 */
    @Column(nullable = false, length = 100)
    val aggregateId: String,
    /** CloudEvents 타입 속성. 예: "com.template.user.user-created" */
    @Column(nullable = false, length = 255)
    val eventType: String,
    /** 직렬화된 이벤트 페이로드 (JSON) */
    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    val payload: String,
    /** Outbox 이벤트의 현재 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: OutboxStatus = OutboxStatus.PENDING,
    /** 이벤트 생성 시각 (순서 정렬용) */
    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    /** 이벤트가 마지막으로 처리된 시각 */
    @Column
    var processedAt: Instant? = null,
    /** 재시도 횟수 */
    @Column(nullable = false)
    var retryCount: Int = 0,
    /** 처리 실패 시 오류 메시지 */
    @Column(length = 1000)
    var errorMessage: String? = null,
) : MinimalBaseEntity(id) {
    /**
     * 이벤트를 성공적으로 처리됨으로 표시합니다.
     */
    fun markAsProcessed() {
        status = OutboxStatus.PROCESSED
        processedAt = Instant.now()
        errorMessage = null
    }

    /**
     * 오류 상세와 함께 이벤트를 실패로 표시합니다.
     */
    fun markAsFailed(error: String) {
        status = OutboxStatus.FAILED
        processedAt = Instant.now()
        retryCount++
        errorMessage = error.take(MAX_ERROR_MESSAGE_LENGTH)
    }

    /**
     * 재시도를 위해 이벤트를 초기화합니다.
     */
    fun resetForRetry() {
        status = OutboxStatus.PENDING
        processedAt = null
    }

    companion object {
        const val MAX_RETRY_COUNT = 5
        private const val MAX_ERROR_MESSAGE_LENGTH = 1000
    }
}

/**
 * Outbox 이벤트의 상태.
 */
enum class OutboxStatus {
    /** 이벤트가 처리 대기 중 */
    PENDING,

    /** 이벤트가 현재 처리 중 */
    PROCESSING,

    /** 이벤트가 성공적으로 처리됨 */
    PROCESSED,

    /** 이벤트 처리 실패 */
    FAILED,
}
