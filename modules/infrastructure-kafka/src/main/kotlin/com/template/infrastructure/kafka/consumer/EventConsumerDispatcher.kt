package com.template.infrastructure.kafka.consumer

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.core.domain.event.DomainEvent
import io.cloudevents.CloudEvent
import io.cloudevents.core.CloudEventUtils
import io.cloudevents.jackson.PojoCloudEventDataMapper
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/**
 * CloudEvents를 적절한 컨슈머로 라우팅하는 중앙 디스패처.
 *
 * 이 컴포넌트는:
 * 1. Kafka에서 CloudEvents를 수신
 * 2. 이벤트 페이로드를 역직렬화
 * 3. 적절한 [DomainEventConsumer]로 라우팅
 * 4. 에러와 승인을 처리
 *
 * ## 설정
 *
 * 이 디스패처를 사용하려면 컨슈머 구현을 생성하고 등록하세요:
 *
 * ```kotlin
 * @Component
 * class MyEventConsumer : DomainEventConsumer<MyEvent>() {
 *     override val eventType = "com.template.my-event"
 *     override suspend fun handleEvent(event: MyEvent, metadata: EventMetadata) {
 *         // 이벤트 처리
 *     }
 * }
 * ```
 *
 * 디스패처는 등록된 컨슈머를 자동으로 검색하고 사용합니다.
 *
 * @see DomainEventConsumer
 * @see MultiEventConsumer
 */
@Component
@ConditionalOnProperty(
    prefix = "spring.kafka",
    name = ["bootstrap-servers"],
)
@Suppress("TooGenericExceptionCaught")
class EventConsumerDispatcher(
    private val singleEventConsumers: List<DomainEventConsumer<*>>,
    private val multiEventConsumers: List<MultiEventConsumer>,
    private val objectMapper: ObjectMapper,
    private val eventTypeRegistry: EventTypeRegistry,
) {
    /**
     * 도메인 이벤트 토픽을 수신하고 적절한 컨슈머로 디스패치합니다.
     *
     * `kafka.topics.domain-events` 속성을 통해 토픽 이름을 설정하세요.
     */
    @KafkaListener(
        topics = ["\${kafka.topics.domain-events:domain-events}"],
        containerFactory = "kafkaListenerContainerFactory",
    )
    fun onMessage(
        record: ConsumerRecord<String, CloudEvent>,
        acknowledgment: Acknowledgment?,
    ) {
        val cloudEvent = record.value()
        val eventType = cloudEvent.type
        val metadata = EventMetadata.from(cloudEvent)

        logger.debug {
            "이벤트 수신됨: type=$eventType, id=${metadata.eventId}, " +
                "topic=${record.topic()}, partition=${record.partition()}, offset=${record.offset()}"
        }

        try {
            runBlocking {
                dispatchEvent(cloudEvent, metadata)
            }
            acknowledgment?.acknowledge()
        } catch (e: Exception) {
            logger.error(e) {
                "이벤트 디스패치 실패: type=$eventType, id=${metadata.eventId}"
            }
            // 에러 핸들러가 재시도/DLT를 처리하도록 함
            throw e
        }
    }

    private suspend fun dispatchEvent(
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        val eventType = cloudEvent.type

        // 먼저 단일 이벤트 컨슈머 시도
        val singleConsumer = singleEventConsumers.find { it.canHandle(eventType) }
        if (singleConsumer != null) {
            dispatchToSingleConsumer(singleConsumer, cloudEvent, metadata)
            return
        }

        // 다중 이벤트 컨슈머 시도
        val multiConsumer = multiEventConsumers.find { it.canHandle(eventType) }
        if (multiConsumer != null) {
            dispatchToMultiConsumer(multiConsumer, cloudEvent, metadata)
            return
        }

        logger.warn { "이벤트 타입에 대한 컨슈머를 찾을 수 없음: $eventType" }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <E : DomainEvent> dispatchToSingleConsumer(
        consumer: DomainEventConsumer<E>,
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        try {
            if (!consumer.beforeHandle(metadata)) {
                logger.debug { "컨슈머가 이벤트를 건너뜀: type=${metadata.eventType}, id=${metadata.eventId}" }
                return
            }

            val eventClass =
                eventTypeRegistry.getEventClass(metadata.eventType)
                    ?: throw IllegalStateException("이벤트 타입에 등록된 클래스 없음: ${metadata.eventType}")

            val event = deserializeEvent(cloudEvent, eventClass) as E
            consumer.handleEvent(event, metadata)
            consumer.afterHandle(event, metadata)
        } catch (e: Exception) {
            consumer.onFailure(null, metadata, e)
            throw e
        }
    }

    private suspend fun dispatchToMultiConsumer(
        consumer: MultiEventConsumer,
        cloudEvent: CloudEvent,
        metadata: EventMetadata,
    ) {
        val eventClass =
            eventTypeRegistry.getEventClass(metadata.eventType)
                ?: throw IllegalStateException("이벤트 타입에 등록된 클래스 없음: ${metadata.eventType}")

        val event = deserializeEvent(cloudEvent, eventClass)
        consumer.handleEvent(event, metadata)
    }

    private fun deserializeEvent(
        cloudEvent: CloudEvent,
        eventClass: Class<out DomainEvent>,
    ): DomainEvent {
        val data =
            CloudEventUtils.mapData(
                cloudEvent,
                PojoCloudEventDataMapper.from(objectMapper, eventClass),
            )
        return data?.value ?: throw IllegalStateException("이벤트 데이터가 null임")
    }
}

/**
 * 이벤트 타입을 해당 클래스에 매핑하기 위한 레지스트리.
 *
 * 애플리케이션 시작 시 이벤트 타입을 등록하세요:
 *
 * ```kotlin
 * @Configuration
 * class EventTypeConfig {
 *     @Bean
 *     fun eventTypeRegistry() = EventTypeRegistry().apply {
 *         register("com.template.user.user-created", UserCreatedEvent::class.java)
 *         register("com.template.user.user-updated", UserUpdatedEvent::class.java)
 *     }
 * }
 * ```
 */
@Component
class EventTypeRegistry {
    private val registry = mutableMapOf<String, Class<out DomainEvent>>()

    /**
     * 이벤트 타입을 해당 클래스에 등록합니다.
     */
    fun register(
        eventType: String,
        eventClass: Class<out DomainEvent>,
    ) {
        registry[eventType] = eventClass
        logger.debug { "이벤트 타입 등록됨: $eventType -> ${eventClass.simpleName}" }
    }

    /**
     * Kotlin 클래스를 사용하여 이벤트 타입을 등록합니다.
     */
    final inline fun <reified E : DomainEvent> register(eventType: String) {
        register(eventType, E::class.java)
    }

    /**
     * 주어진 타입에 대한 이벤트 클래스를 가져옵니다.
     */
    fun getEventClass(eventType: String): Class<out DomainEvent>? = registry[eventType]

    /**
     * 등록된 모든 이벤트 타입을 반환합니다.
     */
    fun registeredTypes(): Set<String> = registry.keys.toSet()
}

/**
 * 도메인 이벤트 타입 등록을 위한 자동 설정.
 *
 * 이벤트 타입 매핑을 설정하려면 이 클래스를 확장하세요:
 *
 * ```kotlin
 * @Configuration
 * class UserEventTypeConfig : EventTypeAutoConfiguration() {
 *     override fun configure(registry: EventTypeRegistry) {
 *         registry.register<UserCreatedEvent>("com.template.user.user-created")
 *         registry.register<UserUpdatedEvent>("com.template.user.user-updated")
 *     }
 * }
 * ```
 */
abstract class EventTypeAutoConfiguration {
    abstract fun configure(registry: EventTypeRegistry)
}
