package com.template.infrastructure.saga

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.core.application.saga.SagaContext
import com.template.core.application.saga.persistence.SagaCompensationStatus
import com.template.core.application.saga.persistence.SagaExecutionDetails
import com.template.core.application.saga.persistence.SagaExecutionPort
import com.template.core.application.saga.persistence.SagaExecutionStatus
import com.template.core.application.saga.persistence.SagaRecoveryInfo
import com.template.core.application.saga.persistence.SagaStepDetails
import com.template.core.application.saga.persistence.SagaStepStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * Saga 실행 영속화 어댑터
 *
 * SagaExecutionPort 구현체로서 JPA를 통해 Saga 실행 상태를 영속화
 */
@Component
class SagaExecutionAdapter(
    private val repository: SagaExecutionJpaRepository,
    private val objectMapper: ObjectMapper,
) : SagaExecutionPort {
    @Transactional
    override suspend fun beginExecution(
        sagaName: String,
        context: SagaContext,
        totalSteps: Int,
        correlationId: String?,
    ): Long =
        withContext(Dispatchers.IO) {
            val entity =
                SagaExecutionJpaEntity(
                    sagaName = sagaName,
                    sagaId = context.sagaId,
                    correlationId = correlationId,
                    totalSteps = totalSteps,
                    contextData = serializeContextData(context),
                    metadata = objectMapper.writeValueAsString(context.metadata),
                )
            repository.save(entity).id
        }

    @Transactional
    override suspend fun recordStepStarted(
        executionId: Long,
        stepIndex: Int,
        stepName: String,
        inputData: String?,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            execution.status = SagaExecutionStatus.RUNNING
            execution.currentStepIndex = stepIndex

            val step =
                SagaStepExecutionJpaEntity(
                    stepName = stepName,
                    stepIndex = stepIndex,
                    inputData = inputData,
                    startedAt = Instant.now(),
                ).apply {
                    status = SagaStepStatus.RUNNING
                }
            execution.addStep(step)
            repository.save(execution)
        }

    @Transactional
    override suspend fun recordStepCompleted(
        executionId: Long,
        stepIndex: Int,
        outputData: String?,
        contextData: String?,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            val step =
                execution.getStep(stepIndex)
                    ?: throw IllegalArgumentException("Step not found: $stepIndex")

            step.status = SagaStepStatus.COMPLETED
            step.outputData = outputData
            step.completedAt = Instant.now()
            step.compensationStatus = SagaCompensationStatus.PENDING // 보상 필요할 수 있음

            execution.lastCompletedStepIndex = stepIndex
            contextData?.let { execution.contextData = it }

            repository.save(execution)
        }

    @Transactional
    override suspend fun recordStepFailed(
        executionId: Long,
        stepIndex: Int,
        error: Throwable,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            val step =
                execution.getStep(stepIndex)
                    ?: throw IllegalArgumentException("Step not found: $stepIndex")

            step.status = SagaStepStatus.FAILED
            step.errorMessage = error.message
            step.completedAt = Instant.now()

            execution.errorMessage = "${error::class.simpleName}: ${error.message}"

            repository.save(execution)
        }

    @Transactional
    override suspend fun recordCompensationStarted(executionId: Long): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            execution.status = SagaExecutionStatus.COMPENSATING
            execution.compensationStartedAt = Instant.now()

            // 완료된 Step들의 보상 상태를 PENDING으로 변경
            execution.steps
                .filter { it.status == SagaStepStatus.COMPLETED }
                .forEach { it.compensationStatus = SagaCompensationStatus.PENDING }

            repository.save(execution)
        }

    @Transactional
    override suspend fun recordStepCompensated(
        executionId: Long,
        stepIndex: Int,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            val step =
                execution.getStep(stepIndex)
                    ?: throw IllegalArgumentException("Step not found: $stepIndex")

            step.compensationStatus = SagaCompensationStatus.COMPLETED
            step.compensationCompletedAt = Instant.now()

            repository.save(execution)
        }

    @Transactional
    override suspend fun recordStepCompensationFailed(
        executionId: Long,
        stepIndex: Int,
        error: Throwable,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            val step =
                execution.getStep(stepIndex)
                    ?: throw IllegalArgumentException("Step not found: $stepIndex")

            step.compensationStatus = SagaCompensationStatus.FAILED
            step.errorMessage = "${error::class.simpleName}: ${error.message}"

            repository.save(execution)
        }

    @Transactional
    override suspend fun recordSagaCompleted(executionId: Long): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            execution.status = SagaExecutionStatus.COMPLETED
            execution.completedAt = Instant.now()
            repository.save(execution)
        }

    @Transactional
    override suspend fun recordSagaFailed(executionId: Long): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            execution.status = SagaExecutionStatus.FAILED
            execution.completedAt = Instant.now()
            repository.save(execution)
        }

    @Transactional
    override suspend fun recordCompensationFailed(
        executionId: Long,
        error: Throwable,
    ): Unit =
        withContext(Dispatchers.IO) {
            val execution =
                repository.findById(executionId).orElseThrow {
                    IllegalArgumentException("Saga execution not found: $executionId")
                }
            execution.status = SagaExecutionStatus.COMPENSATION_FAILED
            execution.errorMessage = "Compensation failed: ${error.message}"
            execution.completedAt = Instant.now()
            repository.save(execution)
        }

    @Transactional(readOnly = true)
    override suspend fun findIncompleteExecutions(
        before: Instant,
        limit: Int,
    ): List<SagaRecoveryInfo> =
        withContext(Dispatchers.IO) {
            val incompleteStatuses =
                listOf(
                    SagaExecutionStatus.STARTED,
                    SagaExecutionStatus.RUNNING,
                    SagaExecutionStatus.COMPENSATING,
                    SagaExecutionStatus.PENDING_RECOVERY,
                )

            repository
                .findIncompleteExecutions(
                    incompleteStatuses,
                    before,
                    PageRequest.of(0, limit),
                ).map { it.toRecoveryInfo() }
        }

    @Transactional(readOnly = true)
    override suspend fun findFailedCompensations(
        maxRetries: Int,
        limit: Int,
    ): List<SagaRecoveryInfo> =
        withContext(Dispatchers.IO) {
            repository
                .findForCompensationRetry(
                    SagaExecutionStatus.COMPENSATION_FAILED,
                    maxRetries,
                    PageRequest.of(0, limit),
                ).map { it.toRecoveryInfo() }
        }

    @Transactional(readOnly = true)
    override suspend fun getExecutionDetails(executionId: Long): SagaExecutionDetails? =
        withContext(Dispatchers.IO) {
            repository.findById(executionId).orElse(null)?.toDetails()
        }

    @Transactional
    override suspend fun cleanupCompletedExecutions(before: Instant): Int =
        withContext(Dispatchers.IO) {
            val completedStatuses =
                listOf(
                    SagaExecutionStatus.COMPLETED,
                    SagaExecutionStatus.FAILED,
                    SagaExecutionStatus.COMPENSATED,
                )
            repository.deleteCompletedBefore(completedStatuses, before)
        }

    private fun serializeContextData(context: SagaContext): String {
        // SagaContext에서 영속화할 데이터 추출
        val data =
            mutableMapOf<String, Any?>(
                "sagaId" to context.sagaId,
                "startedAt" to context.startedAt.toString(),
            )
        return objectMapper.writeValueAsString(data)
    }

    private fun SagaExecutionJpaEntity.toRecoveryInfo() =
        SagaRecoveryInfo(
            executionId = id,
            sagaName = sagaName,
            sagaId = sagaId,
            correlationId = correlationId,
            status = status,
            lastCompletedStepIndex = lastCompletedStepIndex,
            totalSteps = totalSteps,
            contextData = contextData,
            recoveryAttempts = recoveryAttempts,
            createdAt = createdAt,
        )

    private fun SagaExecutionJpaEntity.toDetails() =
        SagaExecutionDetails(
            executionId = id,
            sagaName = sagaName,
            sagaId = sagaId,
            correlationId = correlationId,
            status = status,
            steps = steps.map { it.toStepDetails() },
            contextData = contextData,
            metadata = metadata,
            errorMessage = errorMessage,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    private fun SagaStepExecutionJpaEntity.toStepDetails() =
        SagaStepDetails(
            stepIndex = stepIndex,
            stepName = stepName,
            status = status,
            compensationStatus = compensationStatus,
            inputData = inputData,
            outputData = outputData,
            errorMessage = errorMessage,
            startedAt = startedAt,
            completedAt = completedAt,
        )
}
