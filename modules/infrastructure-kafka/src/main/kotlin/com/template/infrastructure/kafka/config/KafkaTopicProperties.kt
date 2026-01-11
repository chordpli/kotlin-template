package com.template.infrastructure.kafka.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Configuration properties for Kafka topics.
 *
 * Configure in application.yml:
 * ```yaml
 * app:
 *   kafka:
 *     topic-prefix: com.template
 *     partitions: 3
 *     replication-factor: 1
 *     dead-letter-suffix: .DLT
 *     topics:
 *       user: com.template.user
 *       order: com.template.order
 * ```
 */
@ConfigurationProperties(prefix = "app.kafka")
data class KafkaTopicProperties(
    /** Prefix for auto-generated topic names. */
    val topicPrefix: String = "com.template",
    /** Default number of partitions for new topics. */
    val partitions: Int = 3,
    /** Replication factor for new topics. */
    val replicationFactor: Short = 1,
    /** Suffix for dead letter topics. */
    val deadLetterSuffix: String = ".DLT",
    /** Custom topic mappings (aggregateType -> topicName). */
    val topics: Map<String, String> = emptyMap(),
) {
    /**
     * Resolves the topic name for a given aggregate type.
     * Uses custom mapping if available, otherwise generates from prefix.
     */
    fun resolveTopic(aggregateType: String): String =
        topics[aggregateType.lowercase()]
            ?: "$topicPrefix.${aggregateType.lowercase()}"

    /**
     * Resolves the dead letter topic name for a given topic.
     */
    fun resolveDeadLetterTopic(topic: String): String = "$topic$deadLetterSuffix"
}
