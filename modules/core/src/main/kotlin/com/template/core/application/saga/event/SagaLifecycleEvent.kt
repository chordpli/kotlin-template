package com.template.core.application.saga.event

import com.template.common.id.TsidGenerator
import com.template.core.domain.event.DomainEvent
import java.net.URI
import java.time.Instant

/**
 * Saga 라이프사이클 이벤트 - CloudEvents 1.0 호환
 * 모니터링 및 알림 시스템 연동용
 *
 * Note: sagaCorrelationId는 Saga 실행 컨텍스트 추적용 (String)
 *       DomainEvent.correlationId는 분산 트레이싱용 (Long/TSID)
 */
sealed interface SagaLifecycleEvent : DomainEvent {
    val sagaId: String
    val sagaName: String

    /** Saga 실행 컨텍스트 추적용 ID (비즈니스 레벨) */
    val sagaCorrelationId: String?
    val executionId: Long

    override val aggregateType: String
        get() = "saga"

    override val aggregateId: String
        get() = sagaId

    override val source: URI
        get() = URI.create("/saga/${sagaName.lowercase()}/$sagaId")
}

/**
 * Saga 실행 시작 이벤트
 */
data class SagaStartedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val totalSteps: Int,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.started"
}

/**
 * Saga Step 완료 이벤트
 */
data class SagaStepCompletedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val stepIndex: Int,
    val stepName: String,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.step-completed"
}

/**
 * Saga 전체 완료 이벤트
 */
data class SagaCompletedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val totalDurationMs: Long,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.completed"
}

/**
 * Saga 실패 이벤트 (보상 트랜잭션 포함)
 */
data class SagaFailedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val failedAtStep: Int,
    val errorMessage: String,
    val compensationSucceeded: Boolean,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.failed"
}

/**
 * Saga 보상 실패 이벤트 - 수동 개입 필요
 */
data class SagaCompensationFailedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val failedCompensationStep: Int,
    val errorMessage: String,
    val requiresManualIntervention: Boolean = true,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.compensation-failed"
}

/**
 * Saga 복구 시도 이벤트
 */
data class SagaRecoveryAttemptedEvent(
    override val sagaId: String,
    override val sagaName: String,
    override val sagaCorrelationId: String?,
    override val executionId: Long,
    val attemptNumber: Int,
    val recoveryType: RecoveryType,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : SagaLifecycleEvent {
    override val eventType: String = "com.template.saga.recovery-attempted"
}

/**
 * 복구 유형
 */
enum class RecoveryType {
    /** 중단된 지점부터 재개 */
    RESUME,

    /** 보상 트랜잭션 실행 */
    COMPENSATE,
}
