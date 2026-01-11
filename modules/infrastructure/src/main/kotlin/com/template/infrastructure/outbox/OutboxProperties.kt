package com.template.infrastructure.outbox

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Outbox 패턴 설정 프로퍼티.
 *
 * application.yml에서 설정:
 * ```yaml
 * app:
 *   outbox:
 *     enabled: true
 *     batch-size: 100
 *     retention-days: 7
 *     poll-interval-ms: 5000
 *     retry-interval-ms: 60000
 *     cleanup-interval-ms: 3600000
 * ```
 */
@ConfigurationProperties(prefix = "app.outbox")
data class OutboxProperties(
    /** Outbox 프로세서 활성화 여부 */
    val enabled: Boolean = false,
    /** 각 배치에서 처리할 이벤트 수 */
    val batchSize: Int = 100,
    /** 처리된 이벤트 보관 일수 */
    val retentionDays: Int = 7,
    /** 새 이벤트 폴링 간격 (밀리초) */
    val pollIntervalMs: Long = 5000,
    /** 실패한 이벤트 재시도 간격 (밀리초) */
    val retryIntervalMs: Long = 60000,
    /** 정리 작업 실행 간격 (밀리초) */
    val cleanupIntervalMs: Long = 3600000,
)
