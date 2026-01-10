package com.template.infrastructure.saga

import com.template.core.application.saga.persistence.SagaExecutionStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

/**
 * Saga 실행 JPA Repository
 */
interface SagaExecutionJpaRepository : JpaRepository<SagaExecutionJpaEntity, Long> {
    /**
     * SagaId로 실행 이력 조회
     */
    fun findBySagaId(sagaId: String): SagaExecutionJpaEntity?

    /**
     * 미완료 Saga 실행 조회 (복구 대상)
     *
     * @param statuses 조회할 상태 목록
     * @param before 이 시간 이전에 업데이트된 Saga만 조회
     * @param limit 최대 조회 건수
     */
    @Query(
        """
        SELECT e FROM SagaExecutionJpaEntity e
        WHERE e.status IN :statuses
        AND e.updatedAt < :before
        ORDER BY e.updatedAt ASC
        """,
    )
    fun findIncompleteExecutions(
        @Param("statuses") statuses: List<SagaExecutionStatus>,
        @Param("before") before: Instant,
        @Param("limit") limit: org.springframework.data.domain.Pageable,
    ): List<SagaExecutionJpaEntity>

    /**
     * 보상 재시도 대상 Saga 조회
     *
     * @param status COMPENSATION_FAILED 상태
     * @param maxRetries 최대 재시도 횟수
     * @param limit 최대 조회 건수
     */
    @Query(
        """
        SELECT e FROM SagaExecutionJpaEntity e
        WHERE e.status = :status
        AND e.recoveryAttempts < :maxRetries
        ORDER BY e.updatedAt ASC
        """,
    )
    fun findForCompensationRetry(
        @Param("status") status: SagaExecutionStatus,
        @Param("maxRetries") maxRetries: Int,
        @Param("limit") limit: org.springframework.data.domain.Pageable,
    ): List<SagaExecutionJpaEntity>

    /**
     * 완료된 Saga 정리 (보관 기간 이후)
     *
     * @param completedStatuses 정리 대상 상태 목록
     * @param before 이 시간 이전에 완료된 Saga만 삭제
     * @return 삭제된 건수
     */
    @Modifying
    @Query(
        """
        DELETE FROM SagaExecutionJpaEntity e
        WHERE e.status IN :completedStatuses
        AND e.completedAt < :before
        """,
    )
    fun deleteCompletedBefore(
        @Param("completedStatuses") completedStatuses: List<SagaExecutionStatus>,
        @Param("before") before: Instant,
    ): Int
}
