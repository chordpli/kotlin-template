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
