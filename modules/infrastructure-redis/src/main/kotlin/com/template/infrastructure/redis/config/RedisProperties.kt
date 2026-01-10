package com.template.infrastructure.redis.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * Redis configuration properties.
 *
 * Example configuration:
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
data class RedisProperties(
    /**
     * Global key prefix for all Redis keys.
     */
    val keyPrefix: String = "template",
    /**
     * Default TTL for cache entries.
     */
    val defaultTtl: Duration = Duration.ofHours(1),
    /**
     * Per-cache TTL configuration.
     * Key: cache name, Value: TTL duration
     */
    val cacheTtl: Map<String, Duration> = emptyMap(),
    /**
     * Distributed lock configuration.
     */
    val lock: LockProperties = LockProperties(),
) {
    /**
     * Returns the TTL for a specific cache, or default if not configured.
     */
    fun getTtlForCache(cacheName: String): Duration = cacheTtl[cacheName] ?: defaultTtl

    /**
     * Builds a prefixed key.
     */
    fun buildKey(vararg parts: String): String = (listOf(keyPrefix) + parts).joinToString(":")
}

/**
 * Distributed lock properties.
 */
data class LockProperties(
    /**
     * Default lock timeout duration.
     */
    val defaultTimeout: Duration = Duration.ofSeconds(30),
    /**
     * Retry interval when lock acquisition fails.
     */
    val retryInterval: Duration = Duration.ofMillis(100),
    /**
     * Maximum number of retry attempts.
     */
    val maxRetries: Int = 3,
)
