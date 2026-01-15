package com.template.infrastructure.redis.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * Redis 설정 프로퍼티.
 *
 * 설정 예시:
 * ```yaml
 * app:
 *   redis:
 *     key-prefix: "template"
 *     default-ttl: 1h
 *     cache-ttl:
 *       users: 30m
 *       sessions: 24h
 *     lock:
 *       default-timeout: 30s
 *       retry-interval: 100ms
 *       max-retries: 3
 * ```
 */
@ConfigurationProperties(prefix = "app.redis")
@Suppress("MagicNumber")
data class RedisProperties(
    /**
     * 모든 Redis 키에 적용되는 전역 접두사.
     */
    val keyPrefix: String = "template",
    /**
     * 캐시 항목의 기본 TTL.
     */
    val defaultTtl: Duration = Duration.ofHours(1),
    /**
     * 캐시별 TTL 설정.
     * Key: 캐시 이름, Value: TTL 기간
     */
    val cacheTtl: Map<String, Duration> = emptyMap(),
    /**
     * 분산 락 설정.
     */
    val lock: LockProperties = LockProperties(),
) {
    /**
     * 특정 캐시의 TTL을 반환하거나, 설정되지 않은 경우 기본값을 반환합니다.
     */
    fun getTtlForCache(cacheName: String): Duration = cacheTtl[cacheName] ?: defaultTtl

    /**
     * 접두사가 포함된 키를 생성합니다.
     */
    fun buildKey(vararg parts: String): String = (listOf(keyPrefix) + parts).joinToString(":")
}

/**
 * 분산 락 프로퍼티.
 */
data class LockProperties(
    /**
     * 기본 락 타임아웃 기간.
     */
    val defaultTimeout: Duration = Duration.ofSeconds(30),
    /**
     * 락 획득 실패 시 재시도 간격.
     */
    val retryInterval: Duration = Duration.ofMillis(100),
    /**
     * 최대 재시도 횟수.
     */
    val maxRetries: Int = 3,
)
