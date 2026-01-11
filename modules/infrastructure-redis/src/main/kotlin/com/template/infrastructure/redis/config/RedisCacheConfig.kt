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
 * Redis cache configuration with per-cache TTL support.
 *
 * Enables Spring's @Cacheable, @CacheEvict, @CachePut annotations.
 *
 * Example usage:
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
     * Creates a RedisCacheManager with per-cache TTL configuration.
     */
    @Bean
    @Primary
    fun cacheManager(connectionFactory: RedisConnectionFactory): CacheManager {
        val defaultConfig = createCacheConfiguration(redisProperties.defaultTtl)

        // Build per-cache configurations with specific TTLs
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
     * Creates cache configuration with the specified TTL.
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
