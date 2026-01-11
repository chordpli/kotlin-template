# ADR-0004: CloudEvents 1.0 표준 채택

## Status
Accepted

## Context

도메인 이벤트의 표준 포맷을 결정해야 했습니다. proposal.md의 Ground Rules 2.3에서 CloudEvents 1.0을 명시했습니다.

고려한 대안:
1. **커스텀 포맷**: 자유로운 설계, 표준화 부재
2. **CloudEvents 1.0**: CNCF 표준, 광범위한 지원
3. **AsyncAPI**: 문서화 중심, 런타임 표준 아님
4. **Avro/Protobuf**: 스키마 기반, 바이너리 포맷

## Decision

**CloudEvents 1.0** 표준을 도메인 이벤트의 기본 포맷으로 채택합니다.

### CloudEvents 구조

```json
{
  "specversion": "1.0",
  "type": "com.template.user.created",
  "source": "/api/v1/users/123456",
  "id": "4829102938123",
  "time": "2024-01-15T09:30:00Z",
  "datacontenttype": "application/json",
  "subject": "123456",
  "eventversion": 1,
  "correlationid": "7890123456789",
  "causationid": "1234567890123",
  "data": {
    "userId": 123456,
    "email": "user@example.com"
  }
}
```

### 도메인 이벤트 인터페이스

```kotlin
interface DomainEvent {
    val eventId: Long           // CloudEvents id
    val occurredAt: Instant     // CloudEvents time
    val aggregateType: String   // type 구성요소
    val aggregateId: String     // CloudEvents subject
    val version: Int            // eventversion extension
    val correlationId: Long?    // correlationid extension
    val causationId: Long?      // causationid extension

    fun toCloudEvent(): CloudEvent
}
```

### Extension Attributes

| 속성 | 용도 |
|------|------|
| `eventversion` | 스키마 버전 (Upcasting용) |
| `correlationid` | 분산 추적 ID |
| `causationid` | 인과관계 추적 |

## Consequences

### Positive

- **표준 호환**: CNCF CloudEvents 1.0 완전 호환
- **도구 생태계**: CloudEvents SDK, Knative, Kafka Connect 등 지원
- **스키마 진화**: eventversion으로 하위 호환 마이그레이션
- **분산 추적**: correlationId/causationId로 이벤트 체인 추적
- **proposal.md 준수**: Ground Rules 2.3 호환

### Negative

- **오버헤드**: 메타데이터로 인한 페이로드 증가
- **복잡도**: CloudEvents SDK 의존성
- **학습 곡선**: 표준 스펙 이해 필요

### 이벤트 버저닝 전략

```kotlin
sealed class UserCreatedEvent : AbstractDomainEvent() {
    // V1: 초기 버전
    data class V1(val userId: Long, val email: String) : UserCreatedEvent()

    // V2: 이름 필드 추가 (하위 호환)
    data class V2(
        val userId: Long,
        val email: String,
        val firstName: String,
        val lastName: String
    ) : UserCreatedEvent()
}
```

## References

- [proposal.md - Section 2.3 Event Standard](../proposal.md)
- [CloudEvents Specification](https://cloudevents.io/)
- [DomainEvent.kt](../../modules/core/src/main/kotlin/com/template/core/domain/event/DomainEvent.kt)
- [EventUpcaster.kt](../../modules/core/src/main/kotlin/com/template/core/domain/event/EventUpcaster.kt)
