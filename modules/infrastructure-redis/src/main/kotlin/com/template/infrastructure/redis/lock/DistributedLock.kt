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
 * 락 획득 시도 결과.
 */
sealed class LockResult {
    /**
     * 락 획득 성공.
     */
    data class Acquired(
        val lockKey: String,
        val lockValue: String,
    ) : LockResult()

    /**
     * 락 획득 실패.
     */
    data class Failed(
        val lockKey: String,
        val reason: String,
    ) : LockResult()
}

/**
 * Redis 기반 분산 락 구현체.
 *
 * Redis SET NX PX를 사용하여 분산 서비스 간 상호 배제를 제공합니다.
 *
 * 사용 예시:
 * ```kotlin
 * distributedLock.withLock("order:${orderId}") {
 *     // 임계 영역 - 한 번에 하나의 인스턴스만 실행 가능
 *     processOrder(orderId)
 * }
 * ```
 *
 * 주요 고려사항:
 * - 락은 타임아웃 후 자동으로 해제됩니다 (기본값: 30초)
 * - 락 해제를 보장하려면 항상 try-finally 또는 withLock을 사용하세요
 * - 다른 프로세스에 의한 실수로 인한 해제를 방지하기 위해 락 값으로 UUID를 사용합니다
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
     * 지정된 키로 락 획득을 시도합니다.
     *
     * @param lockKey 락 식별자
     * @param timeout 락 만료 시간 (기본값은 프로퍼티에서 가져옴)
     * @return 성공 또는 실패를 나타내는 LockResult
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
            logger.debug { "락 획득: key=$fullKey, value=$lockValue, timeout=$timeout" }
            LockResult.Acquired(fullKey, lockValue)
        } else {
            logger.debug { "락 획득 실패: key=$fullKey (이미 점유됨)" }
            LockResult.Failed(fullKey, "다른 프로세스가 이미 락을 점유 중")
        }
    }

    /**
     * 재시도와 함께 락 획득을 시도합니다.
     *
     * @param lockKey 락 식별자
     * @param timeout 락 만료 시간
     * @param maxRetries 최대 재시도 횟수 (기본값은 프로퍼티에서 가져옴)
     * @param retryInterval 재시도 간 대기 시간 (기본값은 프로퍼티에서 가져옴)
     * @return 성공 또는 실패를 나타내는 LockResult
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
                            "락 재시도 ${attempt + 1}/$maxRetries key=$lockKey, " +
                                "${retryInterval.toMillis()}ms 대기 중"
                        }
                        Thread.sleep(retryInterval.toMillis())
                    }
                }
            }
        }

        val fullKey = redisProperties.buildKey(LOCK_PREFIX, lockKey)
        return LockResult.Failed(fullKey, "최대 재시도 횟수($maxRetries) 초과")
    }

    /**
     * 락을 해제합니다.
     *
     * lockValue가 일치하는 경우에만 락을 해제합니다 (다른 프로세스가 점유한 락 해제 방지).
     *
     * @param lockKey 전체 락 키 (LockResult.Acquired에서 가져옴)
     * @param lockValue 락 값 (LockResult.Acquired에서 가져옴)
     * @return 락이 해제되면 true, 그렇지 않으면 false
     */
    fun release(
        lockKey: String,
        lockValue: String,
    ): Boolean {
        // 원자적 확인 및 삭제를 위한 Lua 스크립트 사용
        val script =
            """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            else
                return 0
            end
            """.trimIndent()

        val result: Long? =
            redisTemplate.execute(
                org.springframework.data.redis.core.script
                    .DefaultRedisScript(script, Long::class.java),
                listOf(lockKey),
                lockValue,
            )

        val released = (result ?: 0L) == 1L
        if (released) {
            logger.debug { "락 해제됨: key=$lockKey" }
        } else {
            logger.warn { "락 해제 실패: key=$lockKey (값 불일치 또는 이미 만료됨)" }
        }

        return released
    }

    /**
     * 락을 점유한 상태에서 주어진 블록을 실행합니다.
     *
     * 락 획득 및 해제를 자동으로 처리합니다.
     *
     * @param lockKey 락 식별자
     * @param timeout 락 만료 시간
     * @param block 락을 점유한 상태에서 실행할 코드
     * @return 블록의 실행 결과, 락 획득 실패 시 null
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
                logger.warn { "withLock 실패: ${result.reason}" }
                null
            }
        }

    /**
     * 재시도와 함께 락을 점유한 상태에서 주어진 블록을 실행합니다.
     *
     * @param lockKey 락 식별자
     * @param timeout 락 만료 시간
     * @param maxRetries 최대 재시도 횟수
     * @param retryInterval 재시도 간 대기 시간
     * @param block 락을 점유한 상태에서 실행할 코드
     * @return 블록의 실행 결과, 락 획득 실패 시 null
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
                logger.warn { "withLockRetry 실패: ${result.reason}" }
                null
            }
        }

    /**
     * 현재 락이 점유되어 있는지 확인합니다.
     *
     * @param lockKey 락 식별자
     * @return 락이 존재하면 true
     */
    fun isLocked(lockKey: String): Boolean {
        val fullKey = redisProperties.buildKey(LOCK_PREFIX, lockKey)
        return redisTemplate.hasKey(fullKey)
    }
}
