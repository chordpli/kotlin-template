package com.template.infrastructure.redis.cache

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.infrastructure.redis.config.RedisProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration
import kotlin.reflect.KClass

private val logger = KotlinLogging.logger {}

/**
 * 타입 안전한 캐시 작업을 제공하는 일반 캐시 서비스.
 *
 * 프로그래밍 방식의 캐시 접근으로 Spring의 @Cacheable 어노테이션을 보완합니다.
 *
 * 사용 예:
 * ```kotlin
 * // 간단한 조회/저장
 * cacheService.set("user:123", user, Duration.ofMinutes(30))
 * val user = cacheService.get("user:123", User::class)
 *
 * // 조회 또는 계산
 * val user = cacheService.getOrSet("user:123", User::class, Duration.ofMinutes(30)) {
 *     userRepository.findById(123)
 * }
 *
 * // 대량 작업
 * val users = cacheService.multiGet(listOf("user:1", "user:2", "user:3"), User::class)
 * ```
 */
@Component
@ConditionalOnProperty(
    name = ["app.redis.enabled"],
    havingValue = "true",
    matchIfMissing = true,
)
@Suppress("TooGenericExceptionCaught") // 캐시 장애가 애플리케이션 로직에 영향을 주지 않도록 모든 예외를 처리합니다 (Fail-Safe)
class CacheService(
    private val redisTemplate: RedisTemplate<String, Any>,
    private val redisProperties: RedisProperties,
    private val objectMapper: ObjectMapper,
) {
    private companion object {
        const val REDIS_TTL_KEY_NOT_FOUND = -2L
        const val REDIS_TTL_NO_EXPIRY = -1L
    }

    /**
     * 캐시에서 값을 가져옵니다.
     *
     * @param key 캐시 키 (접두사가 붙음)
     * @param type 예상되는 타입
     * @return 캐시된 값, 또는 찾을 수 없는 경우 null
     */
    fun <T : Any> get(
        key: String,
        type: KClass<T>,
    ): T? {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            val value = redisTemplate.opsForValue().get(fullKey)
            value?.let { convertValue(it, type) }
        } catch (e: Exception) {
            logger.warn(e) { "캐시 조회 실패: key=$fullKey" }
            null
        }
    }

    /**
     * TTL과 함께 값을 캐시에 저장합니다.
     *
     * @param key 캐시 키 (접두사가 붙음)
     * @param value 캐시할 값
     * @param ttl 만료 시간 (기본값은 속성에서 가져옴)
     */
    fun set(
        key: String,
        value: Any,
        ttl: Duration = redisProperties.defaultTtl,
    ) {
        val fullKey = redisProperties.buildKey("data", key)
        try {
            redisTemplate.opsForValue().set(fullKey, value, ttl)
            logger.debug { "캐시 저장: key=$fullKey, ttl=$ttl" }
        } catch (e: Exception) {
            logger.warn(e) { "캐시 저장 실패: key=$fullKey" }
        }
    }

    /**
     * 캐시에서 값을 가져오거나, 없는 경우 계산하여 저장합니다.
     *
     * @param key 캐시 키
     * @param type 예상되는 타입
     * @param ttl 새 항목에 대한 만료 시간
     * @param loader 캐시되지 않은 경우 값을 계산하는 함수
     * @return 캐시된 값 또는 계산된 값
     */
    fun <T : Any> getOrSet(
        key: String,
        type: KClass<T>,
        ttl: Duration = redisProperties.defaultTtl,
        loader: () -> T?,
    ): T? {
        // 캐시에서 먼저 조회 시도
        get(key, type)?.let { return it }

        // 계산 후 캐시
        return loader()?.also { value ->
            set(key, value, ttl)
        }
    }

    /**
     * 캐시에서 값을 삭제합니다.
     *
     * @param key 캐시 키
     * @return 키가 삭제된 경우 true
     */
    fun delete(key: String): Boolean {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            val deleted = redisTemplate.delete(fullKey)
            logger.debug { "캐시 삭제: key=$fullKey, deleted=$deleted" }
            deleted
        } catch (e: Exception) {
            logger.warn(e) { "캐시 삭제 실패: key=$fullKey" }
            false
        }
    }

    /**
     * 패턴과 일치하는 여러 키를 삭제합니다.
     *
     * @param pattern 키 패턴 (예: "user:*")
     * @return 삭제된 키의 수
     */
    fun deleteByPattern(pattern: String): Long {
        val fullPattern = redisProperties.buildKey("data", pattern)
        return try {
            val keys = redisTemplate.keys(fullPattern)
            if (keys.isNotEmpty()) {
                val deleted = redisTemplate.delete(keys)
                logger.debug { "패턴으로 캐시 삭제: pattern=$fullPattern, deleted=$deleted" }
                deleted
            } else {
                0L
            }
        } catch (e: Exception) {
            logger.warn(e) { "패턴으로 캐시 삭제 실패: pattern=$fullPattern" }
            0L
        }
    }

    /**
     * 캐시에서 여러 값을 가져옵니다.
     *
     * @param keys 캐시 키 목록
     * @param type 예상되는 타입
     * @return 키와 값의 맵 (발견된 키만 포함)
     */
    fun <T : Any> multiGet(
        keys: List<String>,
        type: KClass<T>,
    ): Map<String, T> {
        if (keys.isEmpty()) return emptyMap()

        val fullKeys = keys.map { redisProperties.buildKey("data", it) }
        return try {
            val values = redisTemplate.opsForValue().multiGet(fullKeys) ?: emptyList()
            keys
                .zip(values)
                .mapNotNull { (key, value) ->
                    value?.let { key to convertValue(it, type) }
                }.toMap()
        } catch (e: Exception) {
            logger.warn(e) { "캐시 multiGet 실패: keys=${keys.size}" }
            emptyMap()
        }
    }

    /**
     * 여러 값을 캐시에 저장합니다.
     *
     * @param entries 키와 값의 맵
     * @param ttl 만료 시간
     */
    fun multiSet(
        entries: Map<String, Any>,
        ttl: Duration = redisProperties.defaultTtl,
    ) {
        if (entries.isEmpty()) return

        try {
            entries.forEach { (key, value) ->
                set(key, value, ttl)
            }
            logger.debug { "캐시 multiSet: count=${entries.size}, ttl=$ttl" }
        } catch (e: Exception) {
            logger.warn(e) { "캐시 multiSet 실패: count=${entries.size}" }
        }
    }

    /**
     * 키가 캐시에 존재하는지 확인합니다.
     *
     * @param key 캐시 키
     * @return 키가 존재하면 true
     */
    fun exists(key: String): Boolean {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            redisTemplate.hasKey(fullKey)
        } catch (e: Exception) {
            logger.warn(e) { "캐시 존재 확인 실패: key=$fullKey" }
            false
        }
    }

    /**
     * 기존 키의 만료 시간을 설정합니다.
     *
     * @param key 캐시 키
     * @param ttl 새로운 만료 시간
     * @return 타임아웃이 설정된 경우 true
     */
    fun expire(
        key: String,
        ttl: Duration,
    ): Boolean {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            redisTemplate.expire(fullKey, ttl) == true
        } catch (e: Exception) {
            logger.warn(e) { "캐시 만료 설정 실패: key=$fullKey" }
            false
        }
    }

    /**
     * 키의 남은 TTL을 가져옵니다.
     *
     * @param key 캐시 키
     * @return TTL(초), TTL이 없으면 -1, 키가 없으면 -2
     */
    fun getTtl(key: String): Long {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            redisTemplate.getExpire(fullKey)
        } catch (e: Exception) {
            logger.warn(e) { "캐시 TTL 조회 실패: key=$fullKey" }
            REDIS_TTL_KEY_NOT_FOUND
        }
    }

    /**
     * 숫자 값을 증가시킵니다.
     *
     * @param key 캐시 키
     * @param delta 증가량 (기본값: 1)
     * @return 증가 후의 새로운 값
     */
    fun increment(
        key: String,
        delta: Long = 1,
    ): Long? {
        val fullKey = redisProperties.buildKey("data", key)
        return try {
            redisTemplate.opsForValue().increment(fullKey, delta)
        } catch (e: Exception) {
            logger.warn(e) { "캐시 증가 실패: key=$fullKey" }
            null
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> convertValue(
        value: Any,
        type: KClass<T>,
    ): T =
        when {
            type.java.isInstance(value) -> value as T
            else -> objectMapper.convertValue(value, type.java)
        }
}
