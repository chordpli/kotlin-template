@file:Suppress("TooGenericExceptionCaught") // Recovery processor must handle any exception

package com.template.infrastructure.saga

import com.template.core.application.saga.persistence.SagaExecutionPort
import com.template.core.application.saga.persistence.SagaExecutionStatus
import com.template.core.application.saga.persistence.SagaRecoveryInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

private val logger = KotlinLogging.logger {}

/**
 * Saga 복구 프로세서
 *
 * 주기적으로 실행되어 다음 작업을 수행:
 * - 미완료 Saga 탐지 및 복구 시도
 * - 실패한 보상 트랜잭션 재시도
 * - 완료된 Saga 이력 정리
 *
 * Configuration (application.yml):
 * ```yaml
 * app:
 *   saga:
 *     recovery:
 *       enabled: true
 *       poll-interval-ms: 30000
 *       compensation-retry-interval-ms: 60000
 *       stale-threshold: 5m
 *       batch-size: 100
 *       max-recovery-attempts: 3
 *       max-compensation-retries: 5
 *       retention-period: 30d
 *       cleanup-cron: "0 0 3 * * ?"
 * ```
 */
@Component
@EnableConfigurationProperties(SagaProperties::class)
@ConditionalOnProperty(
    prefix = "app.saga.recovery",
    name = ["enabled"],
    havingValue = "true",
    matchIfMissing = true,
)
class SagaRecoveryProcessor(
    private val sagaExecutionPort: SagaExecutionPort,
    private val sagaProperties: SagaProperties,
) {
    /**
     * 미완료 Saga 복구
     *
     * 일정 시간 이상 진행되지 않은 Saga를 탐지하여 복구 시도
     * - STARTED, RUNNING 상태: 보상 트랜잭션 시작
     * - COMPENSATING 상태: 보상 계속 진행
     * - PENDING_RECOVERY 상태: 복구 시도 횟수 확인 후 처리
     */
    @Scheduled(fixedDelayString = "\${app.saga.recovery.poll-interval-ms:30000}")
    @Transactional
    fun recoverIncompleteSagas() =
        runBlocking {
            val threshold = Instant.now().minus(sagaProperties.recovery.staleThreshold)
            val incompletes =
                sagaExecutionPort.findIncompleteExecutions(
                    before = threshold,
                    limit = sagaProperties.recovery.batchSize,
                )

            if (incompletes.isEmpty()) return@runBlocking

            logger.info { "Found ${incompletes.size} incomplete saga executions for recovery" }

            incompletes.forEach { info ->
                try {
                    recoverSaga(info)
                } catch (e: Exception) {
                    logger.error(e) { "Failed to recover saga ${info.sagaId}" }
                }
            }
        }

    /**
     * 실패한 보상 트랜잭션 재시도
     *
     * COMPENSATION_FAILED 상태인 Saga 중 최대 재시도 횟수 미만인 것들을
     * 찾아서 보상 트랜잭션을 재시도
     */
    @Scheduled(fixedDelayString = "\${app.saga.recovery.compensation-retry-interval-ms:60000}")
    @Transactional
    fun retryFailedCompensations() =
        runBlocking {
            val failedCompensations =
                sagaExecutionPort.findFailedCompensations(
                    maxRetries = sagaProperties.recovery.maxCompensationRetries,
                    limit = sagaProperties.recovery.batchSize,
                )

            if (failedCompensations.isEmpty()) return@runBlocking

            logger.info { "Found ${failedCompensations.size} sagas with failed compensations for retry" }

            failedCompensations.forEach { info ->
                try {
                    retryCompensation(info)
                } catch (e: Exception) {
                    logger.error(e) { "Failed to retry compensation for saga ${info.sagaId}" }
                }
            }
        }

    /**
     * 완료된 Saga 정리
     *
     * 보관 기간이 지난 완료된 Saga 이력을 삭제하여 DB 공간 확보
     * 기본: 매일 새벽 3시 실행
     */
    @Scheduled(cron = "\${app.saga.recovery.cleanup-cron:0 0 3 * * ?}")
    @Transactional
    fun cleanupCompletedSagas() =
        runBlocking {
            val before = Instant.now().minus(sagaProperties.recovery.retentionPeriod)
            val deleted = sagaExecutionPort.cleanupCompletedExecutions(before)

            if (deleted > 0) {
                logger.info { "Cleaned up $deleted completed saga executions" }
            }
        }

    private suspend fun recoverSaga(info: SagaRecoveryInfo) {
        logger.info {
            "Attempting to recover saga ${info.sagaId} " +
                "(name=${info.sagaName}, status=${info.status}, lastStep=${info.lastCompletedStepIndex})"
        }

        when (info.status) {
            SagaExecutionStatus.STARTED,
            SagaExecutionStatus.RUNNING,
            -> {
                // 진행 중이던 Saga가 중단됨 → 보상 트랜잭션 필요
                logger.warn {
                    "Saga ${info.sagaId} was interrupted at step ${info.lastCompletedStepIndex}. " +
                        "Compensation required."
                }
                // TODO: Saga 레지스트리에서 해당 Saga 타입을 찾아 보상 실행
                // sagaRegistry.getSaga(info.sagaName)?.compensate(info)
            }

            SagaExecutionStatus.COMPENSATING -> {
                // 보상 중 중단 → 보상 계속 진행
                logger.warn {
                    "Saga ${info.sagaId} compensation was interrupted. Resuming compensation."
                }
                // TODO: 중단된 지점부터 보상 계속
            }

            SagaExecutionStatus.PENDING_RECOVERY -> {
                // 복구 대기 상태 → 복구 시도 횟수 확인 후 처리
                if (info.recoveryAttempts >= sagaProperties.recovery.maxRecoveryAttempts) {
                    logger.error {
                        "Saga ${info.sagaId} exceeded max recovery attempts " +
                            "(${info.recoveryAttempts}). Manual intervention required."
                    }
                    // TODO: 알림 발송 (Slack, Email 등)
                    // alertService.sendAlert(SagaRecoveryFailedAlert(info))
                }
            }

            else -> {
                logger.warn { "Unexpected status ${info.status} for saga recovery: ${info.sagaId}" }
            }
        }
    }

    private suspend fun retryCompensation(info: SagaRecoveryInfo) {
        logger.info {
            "Retrying compensation for saga ${info.sagaId} (attempt ${info.recoveryAttempts + 1})"
        }

        // TODO: Saga 레지스트리에서 해당 Saga 타입을 찾아 보상 재실행
        // sagaRegistry.getSaga(info.sagaName)?.retryCompensation(info)
        // 실패 시 recoveryAttempts 증가됨
    }
}
