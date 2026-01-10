package com.template.infrastructure.redis.lock

import com.template.infrastructure.redis.config.RedisProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.UUID

private val logger = KotlinLogging.logger {}

/**
 * Result of a lock acquisition attempt.
 */
sealed class LockResult {
    /**
     * Lock acquired successfully.
     */
    data class Acquired(
        val lockKey: String,
        val lockValue: String,
    ) : LockResult()

    /**
     * Failed to acquire lock.
     */
    data class Failed(
        val lockKey: String,
        val reason: String,
    ) : LockResult()
}

/**
 * Redis-based distributed lock implementation.
 *
 * Provides mutual exclusion across distributed services using Redis SET NX PX.
 *
 * Example usage:
 * ```kotlin
 * distributedLock.withLock("order:${orderId}") {
 *     // Critical section - only one instance can execute this at a time
 *     processOrder(orderId)
 * }
 * ```
 *
 * Important considerations:
 * - Lock is automatically released after timeout (default: 30s)
 * - Always use try-finally or withLock to ensure lock release
 * - Lock value is UUID to prevent accidental release by other processes
 */
@Component
@ConditionalOnProperty(
    name = ["app.redis.enabled"],
    havingValue = "true",
    matchIfMissing = true,
)
class DistributedLock(
    private val redisTemplate: StringRedisTemplate,
    private val redisProperties: RedisProperties,
) {
    companion object {
        private const val LOCK_PREFIX = "lock"
    }

    /**
     * Attempts to acquire a lock with the specified key.
     *
     * @param lockKey The lock identifier
     * @param timeout Lock expiration time (default from properties)
     * @return LockResult indicating success or failure
     */
    fun tryAcquire(
        lockKey: String,
        timeout: Duration = redisProperties.lock.defaultTimeout,
    ): LockResult {
        val fullKey = redisProperties.buildKey(LOCK_PREFIX, lockKey)
        val lockValue = UUID.randomUUID().toString()

        val acquired =
            redisTemplate
                .opsForValue()
                .setIfAbsent(fullKey, lockValue, timeout) ?: false

        return if (acquired) {
            logger.debug { "Lock acquired: key=$fullKey, value=$lockValue, timeout=$timeout" }
            LockResult.Acquired(fullKey, lockValue)
        } else {
            logger.debug { "Lock acquisition failed: key=$fullKey (already held)" }
            LockResult.Failed(fullKey, "Lock already held by another process")
        }
    }

    /**
     * Attempts to acquire a lock with retries.
     *
     * @param lockKey The lock identifier
     * @param timeout Lock expiration time
     * @param maxRetries Maximum number of retry attempts (default from properties)
     * @param retryInterval Time to wait between retries (default from properties)
     * @return LockResult indicating success or failure
     */
    fun tryAcquireWithRetry(
        lockKey: String,
        timeout: Duration = redisProperties.lock.defaultTimeout,
        maxRetries: Int = redisProperties.lock.maxRetries,
        retryInterval: Duration = redisProperties.lock.retryInterval,
    ): LockResult {
        repeat(maxRetries) { attempt ->
            when (val result = tryAcquire(lockKey, timeout)) {
                is LockResult.Acquired -> return result
                is LockResult.Failed -> {
                    if (attempt < maxRetries - 1) {
                        logger.debug {
                            "Lock retry ${attempt + 1}/$maxRetries for key=$lockKey, " +
                                "waiting ${retryInterval.toMillis()}ms"
                        }
                        Thread.sleep(retryInterval.toMillis())
                    }
                }
            }
        }

        val fullKey = redisProperties.buildKey(LOCK_PREFIX, lockKey)
        return LockResult.Failed(fullKey, "Max retries ($maxRetries) exceeded")
    }

    /**
     * Releases a lock.
     *
     * Only releases the lock if the lockValue matches (prevents releasing locks held by others).
     *
     * @param lockKey The full lock key (from LockResult.Acquired)
     * @param lockValue The lock value (from LockResult.Acquired)
     * @return true if lock was released, false otherwise
     */
    fun release(
        lockKey: String,
        lockValue: String,
    ): Boolean {
        // Use Lua script to ensure atomic check-and-delete
        val script =
            """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            else
                return 0
            end
            """.trimIndent()

        val result =
            redisTemplate.execute(
                org.springframework.data.redis.core.script
                    .DefaultRedisScript(script, Long::class.java),
                listOf(lockKey),
                lockValue,
            )

        val released = (result ?: 0L) == 1L
        if (released) {
            logger.debug { "Lock released: key=$lockKey" }
        } else {
            logger.warn { "Lock release failed: key=$lockKey (value mismatch or already expired)" }
        }

        return released
    }

    /**
     * Executes the given block while holding the lock.
     *
     * Automatically acquires and releases the lock.
     *
     * @param lockKey The lock identifier
     * @param timeout Lock expiration time
     * @param block The code to execute while holding the lock
     * @return The result of the block, or null if lock acquisition failed
     */
    fun <T> withLock(
        lockKey: String,
        timeout: Duration = redisProperties.lock.defaultTimeout,
        block: () -> T,
    ): T? =
        when (val result = tryAcquire(lockKey, timeout)) {
            is LockResult.Acquired -> {
                try {
                    block()
                } finally {
                    release(result.lockKey, result.lockValue)
                }
            }
            is LockResult.Failed -> {
                logger.warn { "withLock failed: ${result.reason}" }
                null
            }
        }

    /**
     * Executes the given block while holding the lock, with retries.
     *
     * @param lockKey The lock identifier
     * @param timeout Lock expiration time
     * @param maxRetries Maximum retry attempts
     * @param retryInterval Time between retries
     * @param block The code to execute while holding the lock
     * @return The result of the block, or null if lock acquisition failed
     */
    fun <T> withLockRetry(
        lockKey: String,
        timeout: Duration = redisProperties.lock.defaultTimeout,
        maxRetries: Int = redisProperties.lock.maxRetries,
        retryInterval: Duration = redisProperties.lock.retryInterval,
        block: () -> T,
    ): T? =
        when (val result = tryAcquireWithRetry(lockKey, timeout, maxRetries, retryInterval)) {
            is LockResult.Acquired -> {
                try {
                    block()
                } finally {
                    release(result.lockKey, result.lockValue)
                }
            }
            is LockResult.Failed -> {
                logger.warn { "withLockRetry failed: ${result.reason}" }
                null
            }
        }

    /**
     * Checks if a lock is currently held.
     *
     * @param lockKey The lock identifier
     * @return true if the lock exists
     */
    fun isLocked(lockKey: String): Boolean {
        val fullKey = redisProperties.buildKey(LOCK_PREFIX, lockKey)
        return redisTemplate.hasKey(fullKey)
    }
}
