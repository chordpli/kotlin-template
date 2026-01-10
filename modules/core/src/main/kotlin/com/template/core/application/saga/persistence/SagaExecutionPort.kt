package com.template.core.application.saga.persistence

import com.template.core.application.saga.SagaContext
import java.time.Instant

/**
 * Saga 실행 영속화를 위한 포트 인터페이스
 * Hexagonal Architecture의 Output Port로 정의
 */
interface SagaExecutionPort {
    /**
     * 새로운 Saga 실행 시작을 기록
     * @return 생성된 실행 ID
     */
    suspend fun beginExecution(
        sagaName: String,
        context: SagaContext,
        totalSteps: Int,
        correlationId: String? = null,
    ): Long

    /**
     * Step 실행 시작 기록
     */
    suspend fun recordStepStarted(
        executionId: Long,
        stepIndex: Int,
        stepName: String,
        inputData: String? = null,
    )

    /**
     * Step 성공 완료 기록
     */
    suspend fun recordStepCompleted(
        executionId: Long,
        stepIndex: Int,
        outputData: String? = null,
        contextData: String? = null,
    )

    /**
     * Step 실패 기록
     */
    suspend fun recordStepFailed(
        executionId: Long,
        stepIndex: Int,
        error: Throwable,
    )

    /**
     * 보상 트랜잭션 시작 기록
     */
    suspend fun recordCompensationStarted(executionId: Long)

    /**
     * Step 보상 완료 기록
     */
    suspend fun recordStepCompensated(
        executionId: Long,
        stepIndex: Int,
    )

    /**
     * Step 보상 실패 기록
     */
    suspend fun recordStepCompensationFailed(
        executionId: Long,
        stepIndex: Int,
        error: Throwable,
    )

    /**
     * Saga 전체 완료 기록
     */
    suspend fun recordSagaCompleted(executionId: Long)

    /**
     * Saga 실패 기록 (보상 완료 후)
     */
    suspend fun recordSagaFailed(executionId: Long)

    /**
     * 보상 실패로 인한 최종 실패 기록
     */
    suspend fun recordCompensationFailed(
        executionId: Long,
        error: Throwable,
    )

    /**
     * 복구 대상 Saga 조회
     */
    suspend fun findIncompleteExecutions(
        before: Instant,
        limit: Int = 100,
    ): List<SagaRecoveryInfo>

    /**
     * 보상 재시도 대상 조회
     */
    suspend fun findFailedCompensations(
        maxRetries: Int,
        limit: Int = 50,
    ): List<SagaRecoveryInfo>

    /**
     * Saga 실행 상세 정보 조회
     */
    suspend fun getExecutionDetails(executionId: Long): SagaExecutionDetails?

    /**
     * 완료된 Saga 정리 (보관 기간 이후)
     */
    suspend fun cleanupCompletedExecutions(before: Instant): Int
}

/**
 * 복구에 필요한 Saga 정보
 */
data class SagaRecoveryInfo(
    val executionId: Long,
    val sagaName: String,
    val sagaId: String,
    val correlationId: String?,
    val status: SagaExecutionStatus,
    val lastCompletedStepIndex: Int,
    val totalSteps: Int,
    val contextData: String?,
    val recoveryAttempts: Int,
    val createdAt: Instant,
)

/**
 * Saga 실행 상세 정보
 */
data class SagaExecutionDetails(
    val executionId: Long,
    val sagaName: String,
    val sagaId: String,
    val correlationId: String?,
    val status: SagaExecutionStatus,
    val steps: List<SagaStepDetails>,
    val contextData: String?,
    val metadata: String?,
    val errorMessage: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/**
 * Step 실행 상세 정보
 */
data class SagaStepDetails(
    val stepIndex: Int,
    val stepName: String,
    val status: SagaStepStatus,
    val compensationStatus: SagaCompensationStatus,
    val inputData: String?,
    val outputData: String?,
    val errorMessage: String?,
    val startedAt: Instant?,
    val completedAt: Instant?,
)

/**
 * Saga 실행 상태
 */
enum class SagaExecutionStatus {
    /** 시작됨 */
    STARTED,

    /** 실행 중 */
    RUNNING,

    /** 성공 완료 */
    COMPLETED,

    /** 실패 (보상 완료) */
    FAILED,

    /** 보상 진행 중 */
    COMPENSATING,

    /** 보상 완료 */
    COMPENSATED,

    /** 보상 실패 */
    COMPENSATION_FAILED,

    /** 복구 대기 */
    PENDING_RECOVERY,
}

/**
 * Step 실행 상태
 */
enum class SagaStepStatus {
    /** 대기 */
    PENDING,

    /** 실행 중 */
    RUNNING,

    /** 완료 */
    COMPLETED,

    /** 실패 */
    FAILED,

    /** 건너뜀 */
    SKIPPED,
}

/**
 * Step 보상 상태
 */
enum class SagaCompensationStatus {
    /** 보상 불필요 (미실행) */
    NOT_REQUIRED,

    /** 보상 대기 */
    PENDING,

    /** 보상 진행 중 */
    RUNNING,

    /** 보상 완료 */
    COMPLETED,

    /** 보상 실패 */
    FAILED,
}
