package com.template.infrastructure.kafka.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Kafka 토픽 설정 속성.
 *
 * application.yml에서 설정:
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
    /** 자동 생성 토픽 이름의 접두사. */
    val topicPrefix: String = "com.template",
    /** 새 토픽의 기본 파티션 수. */
    val partitions: Int = 3,
    /** 새 토픽의 복제 팩터. */
    val replicationFactor: Short = 1,
    /** Dead Letter 토픽의 접미사. */
    val deadLetterSuffix: String = ".DLT",
    /** 커스텀 토픽 매핑 (aggregateType -> topicName). */
    val topics: Map<String, String> = emptyMap(),
) {
    /**
     * 주어진 Aggregate 타입에 대한 토픽 이름을 결정합니다.
     * 사용 가능한 경우 커스텀 매핑을 사용하고, 그렇지 않으면 접두사에서 생성합니다.
     */
    fun resolveTopic(aggregateType: String): String =
        topics[aggregateType.lowercase()]
            ?: "$topicPrefix.${aggregateType.lowercase()}"

    /**
     * 주어진 토픽에 대한 Dead Letter 토픽 이름을 결정합니다.
     */
    fun resolveDeadLetterTopic(topic: String): String = "$topic$deadLetterSuffix"
}
