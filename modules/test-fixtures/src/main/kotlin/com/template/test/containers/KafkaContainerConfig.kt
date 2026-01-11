package com.template.test.containers

import org.testcontainers.kafka.ConfluentKafkaContainer
import org.testcontainers.utility.DockerImageName

/**
 * Kafka 컨테이너 테스트 설정.
 *
 * Kafka 통합 테스트를 위한 공유 컨테이너 제공.
 * Confluent Platform 이미지를 사용하여 Schema Registry 호환성 보장.
 *
 * ## 사용법
 *
 * JUnit 5 직접 사용:
 * ```kotlin
 * @Testcontainers
 * class MyKafkaIntegrationTest {
 *     companion object {
 *         @Container
 *         @JvmStatic
 *         val kafka = KafkaTestContainer.instance
 *     }
 *
 *     @DynamicPropertySource
 *     @JvmStatic
 *     fun configureProperties(registry: DynamicPropertyRegistry) {
 *         KafkaTestContainer.configureProperties(registry)
 *     }
 * }
 * ```
 *
 * 또는 추상 기본 클래스 사용:
 * ```kotlin
 * class MyKafkaIntegrationTest : AbstractKafkaIntegrationTest() {
 *     @Test
 *     fun `should publish and consume events`() {
 *         // 테스트 코드
 *     }
 * }
 * ```
 */
object KafkaTestContainer {
    private const val KAFKA_IMAGE = "confluentinc/cp-kafka:7.6.0"

    /**
     * 싱글톤 Kafka 컨테이너 인스턴스.
     * 테스트 간 재사용을 위해 싱글톤 패턴 사용.
     */
    @JvmStatic
    val instance: ConfluentKafkaContainer by lazy {
        ConfluentKafkaContainer(DockerImageName.parse(KAFKA_IMAGE))
            .withReuse(true)
            .also { it.start() }
    }

    /**
     * Spring Boot Kafka 속성 설정.
     *
     * @param registry 동적 속성 레지스트리
     */
    @JvmStatic
    fun configureProperties(registry: (String, () -> Any) -> Unit) {
        registry("spring.kafka.bootstrap-servers") { instance.bootstrapServers }
        registry("spring.kafka.consumer.auto-offset-reset") { "earliest" }
        registry("spring.kafka.consumer.group-id") { "test-group" }
        registry("spring.kafka.producer.key-serializer") {
            "org.apache.kafka.common.serialization.StringSerializer"
        }
        registry("spring.kafka.producer.value-serializer") {
            "org.apache.kafka.common.serialization.StringSerializer"
        }
        registry("spring.kafka.consumer.key-deserializer") {
            "org.apache.kafka.common.serialization.StringDeserializer"
        }
        registry("spring.kafka.consumer.value-deserializer") {
            "org.apache.kafka.common.serialization.StringDeserializer"
        }
    }

    /**
     * Kafka 부트스트랩 서버 주소 반환.
     */
    @JvmStatic
    val bootstrapServers: String
        get() = instance.bootstrapServers

    /**
     * Kafka 호스트 반환.
     */
    @JvmStatic
    val host: String
        get() = instance.host

    /**
     * Kafka 포트 반환.
     */
    @JvmStatic
    val port: Int
        get() = instance.firstMappedPort
}

/**
 * Kafka 컨테이너 팩토리.
 *
 * 공유 싱글톤 대신 테스트별로 격리된 컨테이너가 필요할 때 사용.
 */
object KafkaContainerFactory {
    private const val KAFKA_IMAGE = "confluentinc/cp-kafka:7.6.0"

    /**
     * 새 Kafka 컨테이너 생성.
     *
     * @return 설정된 ConfluentKafkaContainer
     */
    @JvmStatic
    fun create(): ConfluentKafkaContainer = ConfluentKafkaContainer(DockerImageName.parse(KAFKA_IMAGE))

    /**
     * 특정 토픽이 미리 생성된 Kafka 컨테이너 생성.
     *
     * @param topics 생성할 토픽 목록
     * @return 토픽이 설정된 ConfluentKafkaContainer
     */
    @JvmStatic
    fun createWithTopics(vararg topics: String): ConfluentKafkaContainer =
        ConfluentKafkaContainer(DockerImageName.parse(KAFKA_IMAGE))
            .withEnv(
                "KAFKA_CREATE_TOPICS",
                topics.joinToString(",") { "$it:1:1" },
            )
}
