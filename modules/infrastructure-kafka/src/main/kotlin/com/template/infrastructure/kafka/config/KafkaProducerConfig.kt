package com.template.infrastructure.kafka.config

import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.autoconfigure.kafka.KafkaProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.core.DefaultKafkaProducerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.core.ProducerFactory
import org.springframework.kafka.support.serializer.JsonSerializer

/**
 * Kafka 프로듀서 설정.
 *
 * String 키와 JSON 값 직렬화를 사용한 KafkaTemplate을 제공합니다.
 */
@Configuration
@ConditionalOnProperty(
    prefix = "spring.kafka",
    name = ["bootstrap-servers"],
)
class KafkaProducerConfig(
    private val properties: KafkaProperties,
) {
    @Bean
    fun producerFactory(): ProducerFactory<String, Any> {
        val configProps = properties.buildProducerProperties(null)
        return DefaultKafkaProducerFactory(
            configProps,
            StringSerializer(),
            JsonSerializer<Any>(),
        )
    }

    @Bean
    fun kafkaTemplate(): KafkaTemplate<String, Any> = KafkaTemplate(producerFactory())
}
