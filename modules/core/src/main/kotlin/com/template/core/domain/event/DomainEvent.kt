package com.template.core.domain.event

import com.template.common.id.TsidGenerator
import io.cloudevents.CloudEvent
import io.cloudevents.core.builder.CloudEventBuilder
import java.net.URI
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/**
 * CloudEvents 1.0 사양을 따르는 모든 도메인 이벤트의 기본 인터페이스.
 *
 * CloudEvents는 이벤트 데이터를 공통된 방식으로 기술하기 위한 사양입니다.
 * 필수 속성:
 * - id: 이벤트를 식별 (문자열)
 * - source: 이벤트가 발생한 컨텍스트를 식별 (URI)
 * - specversion: CloudEvents 사양 버전 ("1.0")
 * - type: 이벤트 유형 (문자열)
 *
 * 사용되는 선택적 속성:
 * - datacontenttype: 데이터 값의 콘텐츠 타입
 * - subject: 이벤트의 주체를 설명 (Aggregate ID)
 * - time: 발생 시각의 타임스탬프
 *
 * 버전 관리를 위한 확장 속성:
 * - eventversion: 이 이벤트 타입의 스키마 버전 (하위 호환성용)
 * - correlationid: 서비스 간 관련 이벤트를 연관시키기 위한 ID
 * - causationid: 이 이벤트를 유발한 이벤트의 ID
 *
 * @see <a href="https://cloudevents.io/">CloudEvents Specification</a>
 */
interface DomainEvent {
    /**
     * 이 이벤트 인스턴스의 고유 식별자 (TSID).
     */
    val eventId: Long

    /**
     * 이벤트 발생 시각 (UTC).
     */
    val occurredAt: Instant

    /**
     * 이 이벤트를 생성한 Aggregate 유형.
     * CloudEvents 'type' 속성의 일부로 사용됩니다.
     */
    val aggregateType: String

    /**
     * 이 이벤트를 생성한 Aggregate의 식별자.
     * CloudEvents 'subject' 속성으로 사용됩니다.
     */
    val aggregateId: String

    /**
     * 이 이벤트 타입의 스키마 버전.
     *
     * 이벤트 스키마가 진화할 때 하위 호환성을 위해 사용됩니다.
     * 컨슈머는 이를 사용하여 적절한 역직렬화 로직을 적용할 수 있습니다.
     *
     * 버전 형식은 시맨틱 버저닝의 MAJOR 버전만 따릅니다.
     * - 이벤트 스키마에 호환되지 않는 변경이 있을 때 증가
     * - 기본값이 있는 새 필드 추가는 버전 증가 불필요
     *
     * 모든 이벤트의 기본값은 1입니다.
     */
    val version: Int
        get() = 1

    /**
     * 분산 추적을 위한 Correlation ID.
     *
     * 서비스 경계를 넘어 관련 이벤트를 연결합니다.
     * 들어오는 요청이나 부모 이벤트로부터 전파되어야 합니다.
     */
    val correlationId: Long?
        get() = null

    /**
     * 이 이벤트를 유발한 이벤트를 가리키는 Causation ID.
     *
     * 디버깅 및 감사를 위한 이벤트 체인을 생성합니다.
     * 외부 요청에 의해 트리거된 이벤트의 경우 null입니다.
     */
    val causationId: Long?
        get() = null

    /**
     * CloudEvents type 속성.
     * 형식: "com.template.{aggregateType}.{eventName}"
     */
    val eventType: String
        get() = "com.template.${aggregateType.lowercase()}.${
            this::class.simpleName
                ?.removeSuffix("Event")
                ?.lowercase()
                ?.replace(Regex("([a-z])([A-Z])"), "$1-$2")
                ?.lowercase()
        }"

    /**
     * CloudEvents source 속성.
     * 이벤트가 어디서 발생했는지 식별합니다.
     */
    val source: URI
        get() = URI.create("/api/v1/${aggregateType.lowercase()}s/$aggregateId")

    /**
     * 이 도메인 이벤트를 CloudEvents 1.0 CloudEvent로 변환합니다.
     *
     * 확장 속성 포함:
     * - eventversion: 하위 호환성을 위한 스키마 버전
     * - correlationid: 분산 추적 연관 ID
     * - causationid: 이벤트 인과 관계 체인
     */
    fun toCloudEvent(data: Any? = null): CloudEvent =
        CloudEventBuilder
            .v1()
            .withId(eventId.toString())
            .withSource(source)
            .withType(eventType)
            .withSubject(aggregateId)
            .withTime(OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
            .withDataContentType("application/json")
            .withExtension(EXTENSION_EVENT_VERSION, version)
            .apply {
                correlationId?.let { withExtension(EXTENSION_CORRELATION_ID, it.toString()) }
                causationId?.let { withExtension(EXTENSION_CAUSATION_ID, it.toString()) }
            }.build()

    companion object {
        /** 이벤트 스키마 버전을 위한 CloudEvents 확장 속성 */
        const val EXTENSION_EVENT_VERSION = "eventversion"

        /** Correlation ID를 위한 CloudEvents 확장 속성 */
        const val EXTENSION_CORRELATION_ID = "correlationid"

        /** Causation ID를 위한 CloudEvents 확장 속성 */
        const val EXTENSION_CAUSATION_ID = "causationid"
    }
}

/**
 * CloudEvents 1.0의 공통 필드를 가진 기본 구현체.
 *
 * 이벤트 ID로 TSID를 생성하고 현재 타임스탬프를 캡처합니다.
 * 이벤트 버저닝 및 분산 추적을 지원합니다.
 *
 * @param aggregateType Aggregate 유형 (예: "User", "Order")
 * @param aggregateId Aggregate 인스턴스 식별자
 * @param eventVersion 이 이벤트 타입의 스키마 버전 (기본값: 1)
 * @param eventCorrelationId 분산 추적을 위한 선택적 Correlation ID
 * @param eventCausationId 이 이벤트를 유발한 이벤트의 선택적 ID
 */
abstract class AbstractDomainEvent(
    override val aggregateType: String,
    override val aggregateId: String,
    private val eventVersion: Int = 1,
    private val eventCorrelationId: Long? = null,
    private val eventCausationId: Long? = null,
) : DomainEvent {
    override val eventId: Long = TsidGenerator.generate()
    override val occurredAt: Instant = Instant.now()
    override val version: Int get() = eventVersion
    override val correlationId: Long? get() = eventCorrelationId
    override val causationId: Long? get() = eventCausationId
}

/**
 * 도메인 이벤트 직렬화를 위한 CloudEvents 봉투(Envelope).
 *
 * 이 데이터 클래스는 버저닝 및 분산 추적을 위한 확장 속성을 포함하여
 * CloudEvents 1.0 JSON 포맷 구조를 나타냅니다.
 */
data class CloudEventEnvelope<T>(
    val specversion: String = "1.0",
    val id: String,
    val source: String,
    val type: String,
    val subject: String?,
    val time: String,
    val datacontenttype: String = "application/json",
    val data: T?,
    /** 확장: 이 이벤트 타입의 스키마 버전 */
    val eventversion: Int = 1,
    /** 확장: 분산 추적을 위한 Correlation ID */
    val correlationid: String? = null,
    /** 확장: 이벤트 체인 추적을 위한 Causation ID */
    val causationid: String? = null,
) {
    companion object {
        /**
         * DomainEvent로부터 CloudEventEnvelope를 생성합니다.
         */
        fun <T> from(
            event: DomainEvent,
            data: T?,
        ): CloudEventEnvelope<T> =
            CloudEventEnvelope(
                id = event.eventId.toString(),
                source = event.source.toString(),
                type = event.eventType,
                subject = event.aggregateId,
                time = event.occurredAt.toString(),
                data = data,
                eventversion = event.version,
                correlationid = event.correlationId?.toString(),
                causationid = event.causationId?.toString(),
            )
    }
}
