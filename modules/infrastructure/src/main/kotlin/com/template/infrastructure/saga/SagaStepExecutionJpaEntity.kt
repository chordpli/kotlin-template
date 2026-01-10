package com.template.infrastructure.saga

import com.template.core.application.saga.persistence.SagaCompensationStatus
import com.template.core.application.saga.persistence.SagaStepStatus
import com.template.jpa.entity.BaseEntityWithoutSoftDelete
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant

/**
 * Saga Step 실행 이력 JPA 엔티티
 *
 * 각 Step의 실행 상태와 보상 상태를 추적
 */
@Entity
@Table(
    name = "saga_step_executions",
    indexes = [
        Index(name = "idx_saga_steps_execution_id", columnList = "saga_execution_id"),
        Index(name = "idx_saga_steps_status", columnList = "status"),
        Index(name = "idx_saga_steps_compensation_status", columnList = "compensationStatus"),
    ],
)
class SagaStepExecutionJpaEntity(
    /** Step 이름 */
    @Column(nullable = false, length = 100)
    val stepName: String,
    /** Step 실행 순서 인덱스 */
    @Column(nullable = false)
    val stepIndex: Int,
    /** 입력 데이터 (JSON) */
    @Column(columnDefinition = "TEXT")
    var inputData: String? = null,
    /** 출력 데이터 (JSON) */
    @Column(columnDefinition = "TEXT")
    var outputData: String? = null,
    /** 에러 메시지 */
    @Column(columnDefinition = "TEXT")
    var errorMessage: String? = null,
    /** Step 실행 시작 시간 */
    @Column
    var startedAt: Instant? = null,
    /** Step 실행 완료 시간 */
    @Column
    var completedAt: Instant? = null,
    /** 보상 시작 시간 */
    @Column
    var compensationStartedAt: Instant? = null,
    /** 보상 완료 시간 */
    @Column
    var compensationCompletedAt: Instant? = null,
) : BaseEntityWithoutSoftDelete() {
    /** 소속 Saga 실행 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saga_execution_id", nullable = false)
    var sagaExecution: SagaExecutionJpaEntity? = null

    /** Step 실행 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: SagaStepStatus = SagaStepStatus.PENDING

    /** Step 보상 상태 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var compensationStatus: SagaCompensationStatus = SagaCompensationStatus.NOT_REQUIRED
}
