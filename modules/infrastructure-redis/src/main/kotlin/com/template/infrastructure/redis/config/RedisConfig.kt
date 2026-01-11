package com.template.infrastructure.redis.config

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.StringRedisSerializer

/**
 * Redis 핵심 설정.
 *
 * JSON 직렬화를 사용하는 RedisTemplate 빈을 제공합니다.
 */
@Configuration
@EnableConfigurationProperties(RedisProperties::class)
@ConditionalOnProperty(
    name = ["app.redis.enabled"],
    havingValue = "true",
    matchIfMissing = true,
)
class RedisConfig(
    private val objectMapper: ObjectMapper,
) {
    /**
     * String 키와 JSON 직렬화된 값을 사용하는 RedisTemplate.
     */
    @Bean
    fun redisTemplate(connectionFactory: RedisConnectionFactory): RedisTemplate<String, Any> {
        val template = RedisTemplate<String, Any>()
        template.connectionFactory = connectionFactory

        val jsonSerializer = GenericJackson2JsonRedisSerializer(objectMapper)

        template.keySerializer = StringRedisSerializer()
        template.valueSerializer = jsonSerializer
        template.hashKeySerializer = StringRedisSerializer()
        template.hashValueSerializer = jsonSerializer
        template.afterPropertiesSet()

        return template
    }

    // StringRedisTemplate은 Spring Boot에서 자동 설정됩니다.
}
