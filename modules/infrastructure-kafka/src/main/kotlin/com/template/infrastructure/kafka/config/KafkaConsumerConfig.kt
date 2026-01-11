package com.template.infrastructure.kafka.config

import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.common.serialization.StringDeserializer
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.autoconfigure.kafka.KafkaProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.annotation.EnableKafka
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory
import org.springframework.kafka.core.ConsumerFactory
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.CommonErrorHandler
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.kafka.support.serializer.JsonDeserializer
import org.springframework.util.backoff.FixedBackOff

private val logger = KotlinLogging.logger {}

/**
 * 에러 처리 및 DLT 지원을 포함한 Kafka 컨슈머 설정.
 *
 * 특징:
 * - 신뢰할 수 있는 패키지 설정을 포함한 JSON 역직렬화
 * - 지수 백오프를 사용한 재시도
 * - 실패한 메시지를 위한 Dead Letter Topic (DLT)
 * - 동시성 설정
 */
@EnableKafka
@Configuration
@ConditionalOnProperty(
    prefix = "spring.kafka",
    name = ["bootstrap-servers"],
)
class KafkaConsumerConfig(
    private val properties: KafkaProperties,
    private val topicProperties: KafkaTopicProperties,
) {
    companion object {
        /** DLT로 보내기 전 최대 재시도 횟수. */
        private const val MAX_RETRY_ATTEMPTS = 3L

        /** 재시도 간격 (밀리초). */
        private const val RETRY_INTERVAL_MS = 1000L
    }

    @Bean
    fun consumerFactory(): ConsumerFactory<String, Any> {
        val configProps = properties.buildConsumerProperties(null)

        val jsonDeserializer =
            JsonDeserializer<Any>().apply {
                // 역직렬화를 위한 신뢰할 수 있는 패키지 설정
                // 운영 환경에서는 정확한 패키지를 지정하세요: "com.template.core.domain.event"
                addTrustedPackages("com.template.*")
            }

        return DefaultKafkaConsumerFactory(
            configProps,
            StringDeserializer(),
            jsonDeserializer,
        )
    }

    /**
     * 실패한 메시지를 재시도하고 최대 시도 횟수 후 DLT로 보내는 에러 핸들러.
     */
    @Bean
    fun kafkaErrorHandler(kafkaTemplate: KafkaTemplate<String, Any>): CommonErrorHandler {
        val recoverer =
            DeadLetterPublishingRecoverer(kafkaTemplate) { record, _ ->
                val originalTopic = record.topic()
                val dltTopic = topicProperties.resolveDeadLetterTopic(originalTopic)
                logger.warn { "실패한 메시지를 DLT로 전송: $dltTopic (key=${record.key()})" }
                org.apache.kafka.common
                    .TopicPartition(dltTopic, record.partition())
            }

        return DefaultErrorHandler(
            recoverer,
            FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRY_ATTEMPTS),
        ).apply {
            // 재시도 시도 로깅
            setRetryListeners({ record, ex, attempt ->
                logger.warn { "재시도 시도 $attempt topic=${record.topic()}, key=${record.key()}: ${ex.message}" }
            })
        }
    }

    @Bean
    fun kafkaListenerContainerFactory(
        kafkaErrorHandler: CommonErrorHandler,
    ): ConcurrentKafkaListenerContainerFactory<String, Any> =
        ConcurrentKafkaListenerContainerFactory<String, Any>().apply {
            consumerFactory = consumerFactory()
            setCommonErrorHandler(kafkaErrorHandler)

            // 파티션 수에 기반한 동시성 구성
            setConcurrency(topicProperties.partitions)

            // 필요한 경우 배치 리스너 활성화
            // isBatchListener = true
        }
}
