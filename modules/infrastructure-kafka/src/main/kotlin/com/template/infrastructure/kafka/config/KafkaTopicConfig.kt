package com.template.infrastructure.kafka.config

import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.admin.NewTopic
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder

private val logger = KotlinLogging.logger {}

/**
 * Kafka 토픽 자동 생성 설정.
 *
 * 애플리케이션 시작 시 토픽이 존재하지 않으면 생성합니다.
 * 활성화: app.kafka.auto-create-topics=true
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
     * 일반 Aggregate 타입을 위한 기본 토픽.
     * 필요에 따라 추가 토픽을 위한 빈을 더 추가하세요.
     */
    @Bean
    fun defaultDomainTopics(): List<NewTopic> {
        val defaultAggregates = listOf("user", "order", "product", "payment")

        return defaultAggregates.flatMap { aggregate ->
            val mainTopic = topicProperties.resolveTopic(aggregate)
            val dltTopic = topicProperties.resolveDeadLetterTopic(mainTopic)

            logger.info { "Kafka 토픽 생성 중: $mainTopic, $dltTopic" }

            listOf(
                TopicBuilder
                    .name(mainTopic)
                    .partitions(topicProperties.partitions)
                    .replicas(topicProperties.replicationFactor.toInt())
                    .build(),
                TopicBuilder
                    .name(dltTopic)
                    .partitions(1) // DLT는 보통 1개의 파티션만 필요
                    .replicas(topicProperties.replicationFactor.toInt())
                    .build(),
            )
        }
    }
}
