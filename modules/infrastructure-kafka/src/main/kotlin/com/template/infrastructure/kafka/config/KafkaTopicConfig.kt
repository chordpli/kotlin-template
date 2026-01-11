package com.template.infrastructure.kafka.config

import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.admin.NewTopic
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder

private val logger = KotlinLogging.logger {}

/**
 * Kafka topic auto-creation configuration.
 *
 * Creates topics on application startup if they don't exist.
 * Enable with: app.kafka.auto-create-topics=true
 */
@Configuration
@ConditionalOnProperty(
    name = ["app.kafka.auto-create-topics"],
    havingValue = "true",
    matchIfMissing = false,
)
class KafkaTopicConfig(
    private val topicProperties: KafkaTopicProperties,
) {
    /**
     * Default topics for common aggregate types.
     * Add more beans for additional topics as needed.
     */
    @Bean
    fun defaultDomainTopics(): List<NewTopic> {
        val defaultAggregates = listOf("user", "order", "product", "payment")

        return defaultAggregates.flatMap { aggregate ->
            val mainTopic = topicProperties.resolveTopic(aggregate)
            val dltTopic = topicProperties.resolveDeadLetterTopic(mainTopic)

            logger.info { "Creating Kafka topics: $mainTopic, $dltTopic" }

            listOf(
                TopicBuilder
                    .name(mainTopic)
                    .partitions(topicProperties.partitions)
                    .replicas(topicProperties.replicationFactor.toInt())
                    .build(),
                TopicBuilder
                    .name(dltTopic)
                    .partitions(1) // DLT usually needs only 1 partition
                    .replicas(topicProperties.replicationFactor.toInt())
                    .build(),
            )
        }
    }
}
