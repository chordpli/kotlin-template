package com.template.infrastructure.outbox

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

/**
 * OutboxEvent 엔티티 리포지토리.
 *
 * 신뢰성 있는 이벤트 발행을 위한 outbox 이벤트 조회 및 관리 메서드를 제공합니다.
 */
interface OutboxRepository : JpaRepository<OutboxEvent, Long> {
    /**
     * 생성 시간순으로 정렬된 대기 중인 이벤트를 조회합니다.
     * outbox 프로세서가 발행할 이벤트를 가져오는 데 사용됩니다.
     *
     * @param limit 가져올 최대 이벤트 수
     * @return 대기 중인 outbox 이벤트 목록
     */
    @Query(
        """
        SELECT e FROM OutboxEvent e
        WHERE e.status = 'PENDING'
        ORDER BY e.id ASC
        LIMIT :limit
        """,
    )
    fun findPendingEvents(
        @Param("limit") limit: Int,
    ): List<OutboxEvent>

    /**
     * 재시도 가능한 실패 이벤트를 조회합니다.
     *
     * @param maxRetryCount 최대 재시도 횟수 임계값
     * @param limit 가져올 최대 이벤트 수
     * @return 재시도 대상인 실패한 outbox 이벤트 목록
     */
    @Query(
        """
        SELECT e FROM OutboxEvent e
        WHERE e.status = 'FAILED'
        AND e.retryCount < :maxRetryCount
        ORDER BY e.id ASC
        LIMIT :limit
        """,
    )
    fun findFailedEventsForRetry(
        @Param("maxRetryCount") maxRetryCount: Int,
        @Param("limit") limit: Int,
    ): List<OutboxEvent>

    /**
     * 이벤트를 처리 중 상태로 표시합니다 (낙관적 잠금 패턴).
     * 업데이트된 행 수를 반환합니다.
     *
     * @param ids 처리 중으로 표시할 이벤트 ID 목록
     * @return 업데이트된 행 수
     */
    @Modifying
    @Query(
        """
        UPDATE OutboxEvent e
        SET e.status = 'PROCESSING'
        WHERE e.id IN :ids
        AND e.status = 'PENDING'
        """,
    )
    fun markAsProcessing(
        @Param("ids") ids: List<Long>,
    ): Int

    /**
     * 지정된 시간보다 오래된 처리 완료 이벤트를 삭제합니다.
     * 성공적으로 처리된 이벤트 정리에 사용됩니다.
     *
     * @param before 이 시간 이전에 처리된 이벤트를 삭제
     * @return 삭제된 행 수
     */
    @Modifying
    @Query(
        """
        DELETE FROM OutboxEvent e
        WHERE e.status = 'PROCESSED'
        AND e.processedAt < :before
        """,
    )
    fun deleteProcessedEventsBefore(
        @Param("before") before: Instant,
    ): Int

    /**
     * 모니터링을 위해 상태별 이벤트 수를 계산합니다.
     *
     * @param status 계산할 상태
     * @return 해당 상태의 이벤트 수
     */
    fun countByStatus(status: OutboxStatus): Long

    /**
     * 디버깅/추적을 위해 Aggregate별 이벤트를 조회합니다.
     *
     * @param aggregateType Aggregate 타입
     * @param aggregateId Aggregate ID
     * @return 해당 Aggregate의 outbox 이벤트 목록
     */
    fun findByAggregateTypeAndAggregateIdOrderByIdDesc(
        aggregateType: String,
        aggregateId: String,
    ): List<OutboxEvent>
}
