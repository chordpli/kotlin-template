package com.template.infrastructure.saga

import com.template.core.application.saga.persistence.SagaExecutionStatus
import com.template.jpa.entity.BaseEntityWithoutSoftDelete
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Index
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import java.time.Instant

/**
 * Saga 실행 이력 JPA 엔티티
 *
 * Saga 실행 상태를 영속화하여 크래시 복구 및 모니터링을 지원
 */
@Entity
@Table(
    name = "saga_executions",
    indexes = [
        Index(name = "idx_saga_executions_saga_id", columnList = "sagaId", unique = true),
        Index(name = "idx_saga_executions_status", columnList = "status"),
        Index(name = "idx_saga_executions_correlation_id", columnList = "correlationId"),
        Index(name = "idx_saga_executions_status_updated", columnList = "status, updatedAt"),
    ],
)
class SagaExecutionJpaEntity(
    /** Saga 타입 이름 (예: CreateOrderSaga) */
    @Column(nullable = false, length = 100)
    val sagaName: String,
    /** Saga 인스턴스 고유 식별자 */
    @Column(nullable = false, unique = true, length = 100)
    val sagaId: String,
    /** 연관 트랜잭션 추적용 ID */
    @Column(length = 100)
    val correlationId: String? = null,
    /** 전체 Step 수 */
    @Column(nullable = false)
    val totalSteps: Int,
    /** 현재 실행 중인 Step 인덱스 */
    @Column(nullable = false)
    var currentStepIndex: Int = 0,
    /** 마지막으로 성공한 Step 인덱스 (-1: 시작 전) */
    @Column(nullable = false)
    var lastCompletedStepIndex: Int = -1,
    /** 컨텍스트 데이터 (JSON) */
    @Column(columnDefinition = "TEXT")
    var contextData: String? = null,
    /** 메타데이터 (JSON) */
    @Column(columnDefinition = "TEXT")
    var metadata: String? = null,
    /** 에러 메시지 */
    @Column(columnDefinition = "TEXT")
    var errorMessage: String? = null,
    /** 복구 시도 횟수 */
    @Column(nullable = false)
    var recoveryAttempts: Int = 0,
    /** 보상 트랜잭션 시작 시간 */
    @Column
    var compensationStartedAt: Instant? = null,
    /** 완료 시간 */
    @Column
    var completedAt: Instant? = null,
) : BaseEntityWithoutSoftDelete() {
    /** Saga 실행 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: SagaExecutionStatus = SagaExecutionStatus.STARTED

    /** Step 실행 이력 */
    @OneToMany(mappedBy = "sagaExecution", cascade = [CascadeType.ALL], orphanRemoval = true)
    @OrderBy("stepIndex ASC")
    val steps: MutableList<SagaStepExecutionJpaEntity> = mutableListOf()

    /**
     * Step 실행 이력 추가
     */
    fun addStep(step: SagaStepExecutionJpaEntity) {
        steps.add(step)
        step.sagaExecution = this
    }

    /**
     * 특정 인덱스의 Step 조회
     */
    fun getStep(index: Int): SagaStepExecutionJpaEntity? = steps.find { it.stepIndex == index }
}
