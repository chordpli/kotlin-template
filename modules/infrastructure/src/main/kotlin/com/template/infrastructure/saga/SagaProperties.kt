package com.template.infrastructure.saga

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * Saga 관련 설정 프로퍼티
 */
@ConfigurationProperties(prefix = "app.saga")
data class SagaProperties(
    val recovery: RecoveryProperties = RecoveryProperties(),
) {
    /**
     * Saga 복구 관련 설정
     */
    @Suppress("MagicNumber")
    data class RecoveryProperties(
        /** 복구 기능 활성화 여부 */
        val enabled: Boolean = true,
        /** 미완료 Saga 탐지 주기 (ms) */
        val pollIntervalMs: Long = 30_000,
        /** 보상 재시도 주기 (ms) */
        val compensationRetryIntervalMs: Long = 60_000,
        /** 미완료로 판단하는 임계 시간 */
        val staleThreshold: Duration = Duration.ofMinutes(5),
        /** 한 번에 처리할 최대 Saga 수 */
        val batchSize: Int = 100,
        /** 최대 복구 시도 횟수 */
        val maxRecoveryAttempts: Int = 3,
        /** 최대 보상 재시도 횟수 */
        val maxCompensationRetries: Int = 5,
        /** 완료된 Saga 보관 기간 */
        val retentionPeriod: Duration = Duration.ofDays(30),
        /** 정리 작업 cron 표현식 (기본: 매일 새벽 3시) */
        val cleanupCron: String = "0 0 3 * * ?",
    )
}
