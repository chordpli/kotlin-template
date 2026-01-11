package com.template.infrastructure.kafka.consumer

import com.template.core.domain.event.CloudEventEnvelope
import com.template.core.domain.event.DomainEvent
import io.cloudevents.CloudEvent
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Kafka에서 도메인 이벤트를 소비하기 위한 추상 베이스 클래스.
 *
 * 내장된 에러 처리, 로깅, 멱등성 지원과 함께
 * CloudEvents 형식의 도메인 이벤트에 대한 구조화된 처리를 제공합니다.
 *
 * ## 사용법
 *
 * ```kotlin
 * @Component
 * class UserCreatedEventConsumer(
 *     private val notificationService: NotificationService
 * ) : DomainEventConsumer<UserCreatedEvent>() {
 *
 *     override val eventType = "com.template.user.user-created"
 *
 *     override suspend fun handleEvent(event: UserCreatedEvent, metadata: EventMetadata) {
 *         notificationService.sendWelcomeEmail(event.email)
 *     }
 * }
 * ```
 *
 * ## 멱등성
 *
 * 컨슈머는 멱등성 검사를 위해 [EventMetadata]를 통해 이벤트 ID를 제공합니다.
 * 이벤트 ID를 사용하여 [handleEvent] 메서드에서 멱등성을 구현하세요.
 *
 * @param E 이 컨슈머가 처리하는 도메인 이벤트 타입
 */
abstract class DomainEventConsumer<E : DomainEvent> {
    /**
     * 이 컨슈머가 처리하는 CloudEvents 이벤트 타입.
     *
     * 예시: "com.template.user.user-created"
     */
    abstract val eventType: String

    /**
     * 이 컨슈머의 컨슈머 그룹 ID.
     * 기본값은 eventType 기반 명명입니다.
     */
    open val consumerGroup: String
        get() = "${eventType.replace(".", "-")}-consumer"

    /**
     * 도메인 이벤트를 처리합니다.
     *
     * 여기에 비즈니스 로직을 구현하세요. 이 메서드는
     * 이벤트가 검증되고 역직렬화된 후에 호출됩니다.
     *
     * @param event 처리할 도메인 이벤트
     * @param metadata ID, 타임스탬프, 소스를 포함한 이벤트 메타데이터
     */
    abstract suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    )

    /**
     * 모든 재시도 후에도 이벤트 처리가 실패했을 때 호출됩니다.
     *
     * 커스텀 실패 처리를 구현하려면 오버라이드하세요 (예: 알림).
     *
     * @param event 처리에 실패한 이벤트
     * @param metadata 이벤트 메타데이터
     * @param exception 실패를 일으킨 예외
     */
    open suspend fun onFailure(
        event: E?,
        metadata: EventMetadata,
        exception: Throwable,
    ) {
        logger.error(exception) {
            "이벤트 처리 실패: type=$eventType, id=${metadata.eventId}"
        }
    }

    /**
     * 이벤트 처리 전에 호출됩니다.
     *
     * 전처리 로직을 구현하려면 오버라이드하세요 (예: 검증, 메트릭).
     *
     * @param metadata 이벤트 메타데이터
     * @return 처리를 계속하려면 true, 이 이벤트를 건너뛰려면 false
     */
    open suspend fun beforeHandle(metadata: EventMetadata): Boolean = true

    /**
     * 성공적인 이벤트 처리 후에 호출됩니다.
     *
     * 후처리 로직을 구현하려면 오버라이드하세요 (예: 메트릭, 로깅).
     *
     * @param event 처리된 이벤트
     * @param metadata 이벤트 메타데이터
     */
    open suspend fun afterHandle(
        event: E,
        metadata: EventMetadata,
    ) {
        logger.debug { "이벤트 성공적으로 처리됨: type=$eventType, id=${metadata.eventId}" }
    }

    /**
     * 이 컨슈머가 주어진 이벤트 타입을 처리해야 하는지 결정합니다.
     *
     * @param cloudEventType CloudEvents 타입 속성
     * @return 이 컨슈머가 이 이벤트 타입을 처리하면 true
     */
    fun canHandle(cloudEventType: String): Boolean = cloudEventType == eventType
}

/**
 * CloudEvent 엔벨로프에서 추출된 메타데이터.
 *
 * @property eventId 고유 이벤트 식별자 (멱등성용)
 * @property eventType CloudEvents 타입
 * @property source 이벤트 소스 URI
 * @property subject 이벤트 주제 (보통 Aggregate ID)
 * @property timestamp ISO-8601 형식의 이벤트 타임스탬프
 * @property correlationId 분산 추적을 위한 선택적 상관관계 ID
 * @property causationId 트리거 이벤트에 연결하는 선택적 원인 ID
 * @property headers Kafka 레코드의 추가 헤더
 */
data class EventMetadata(
    val eventId: String,
    val eventType: String,
    val source: String,
    val subject: String?,
    val timestamp: String?,
    val correlationId: String? = null,
    val causationId: String? = null,
    val headers: Map<String, String> = emptyMap(),
) {
    companion object {
        /**
         * CloudEvent에서 EventMetadata를 생성합니다.
         */
        fun from(cloudEvent: CloudEvent): EventMetadata =
            EventMetadata(
                eventId = cloudEvent.id,
                eventType = cloudEvent.type,
                source = cloudEvent.source.toString(),
                subject = cloudEvent.subject,
                timestamp = cloudEvent.time?.toString(),
                correlationId = cloudEvent.getExtension("correlationid")?.toString(),
                causationId = cloudEvent.getExtension("causationid")?.toString(),
            )

        /**
         * CloudEventEnvelope에서 EventMetadata를 생성합니다.
         */
        fun from(envelope: CloudEventEnvelope<*>): EventMetadata =
            EventMetadata(
                eventId = envelope.id,
                eventType = envelope.type,
                source = envelope.source,
                subject = envelope.subject,
                timestamp = envelope.time,
            )
    }
}

/**
 * 여러 이벤트 타입을 처리하는 컨슈머.
 *
 * 단일 컨슈머가 동일한 Aggregate 또는 도메인의
 * 관련 이벤트를 처리해야 할 때 사용합니다.
 *
 * ## 사용법
 *
 * ```kotlin
 * @Component
 * class UserEventConsumer : MultiEventConsumer() {
 *
 *     override val eventTypes = setOf(
 *         "com.template.user.user-created",
 *         "com.template.user.user-updated",
 *         "com.template.user.user-deleted"
 *     )
 *
 *     override suspend fun handleEvent(event: DomainEvent, metadata: EventMetadata) {
 *         when (event) {
 *             is UserCreatedEvent -> handleCreated(event)
 *             is UserUpdatedEvent -> handleUpdated(event)
 *             is UserDeletedEvent -> handleDeleted(event)
 *         }
 *     }
 * }
 * ```
 */
abstract class MultiEventConsumer {
    /**
     * 이 컨슈머가 처리하는 이벤트 타입 집합.
     */
    abstract val eventTypes: Set<String>

    /**
     * 컨슈머 그룹 ID.
     */
    abstract val consumerGroup: String

    /**
     * 지원되는 도메인 이벤트 중 하나를 처리합니다.
     */
    abstract suspend fun handleEvent(
        event: DomainEvent,
        metadata: EventMetadata,
    )

    /**
     * 이 컨슈머가 주어진 이벤트 타입을 처리하는지 결정합니다.
     */
    fun canHandle(eventType: String): Boolean = eventType in eventTypes
}
