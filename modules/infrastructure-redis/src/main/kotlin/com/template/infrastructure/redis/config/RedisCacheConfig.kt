package com.template.infrastructure.redis.config

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.data.redis.cache.RedisCacheConfiguration
import org.springframework.data.redis.cache.RedisCacheManager
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer

/**
 * 캐시별 TTL을 지원하는 Redis 캐시 설정.
 *
 * Spring의 @Cacheable, @CacheEvict, @CachePut 어노테이션을 활성화합니다.
 *
 * 사용 예시:
 * ```kotlin
 * @Cacheable(cacheNames = ["users"], key = "#userId")
 * fun findUser(userId: String): User
 *
 * @CacheEvict(cacheNames = ["users"], key = "#userId")
 * fun deleteUser(userId: String)
 * ```
 */
@Configuration
@EnableCaching
@EnableConfigurationProperties(RedisProperties::class)
@ConditionalOnProperty(
    name = ["app.redis.enabled"],
    havingValue = "true",
    matchIfMissing = true,
)
class RedisCacheConfig(
    private val redisProperties: RedisProperties,
    private val objectMapper: ObjectMapper,
) {
    /**
     * 캐시별 TTL 설정을 포함한 RedisCacheManager를 생성합니다.
     */
    @Bean
    @Primary
    fun cacheManager(connectionFactory: RedisConnectionFactory): CacheManager {
        val defaultConfig = createCacheConfiguration(redisProperties.defaultTtl)

        // 특정 TTL을 가진 캐시별 설정 구성
        val cacheConfigurations =
            redisProperties.cacheTtl.mapValues { (_, ttl) ->
                createCacheConfiguration(ttl)
            }

        return RedisCacheManager
            .builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .transactionAware()
            .build()
    }

    /**
     * 지정된 TTL로 캐시 설정을 생성합니다.
     */
    private fun createCacheConfiguration(ttl: java.time.Duration): RedisCacheConfiguration =
        RedisCacheConfiguration
            .defaultCacheConfig()
            .entryTtl(ttl)
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    StringRedisSerializer(),
                ),
            ).serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    GenericJackson2JsonRedisSerializer(objectMapper),
                ),
            ).prefixCacheNameWith("${redisProperties.keyPrefix}:cache:")
            .disableCachingNullValues()
}
