# ADR-0003: TSID 기반 ID 생성

## Status
Accepted

## Context

엔티티 식별자 생성 전략을 결정해야 했습니다. proposal.md의 Ground Rules에서 ID 타입으로 TSID를 명시했습니다.

고려한 대안:
1. **Auto-Increment (Long)**: DB 의존, 분산 환경 부적합
2. **UUID v4**: 정렬 불가, 인덱스 성능 저하
3. **UUID v7**: 시간순 정렬 가능, 128비트
4. **TSID (Time-Sorted ID)**: 64비트, 시간순 정렬, Snowflake 기반
5. **ULID**: 128비트, 문자열 표현 용이

## Decision

**TSID (Time-Sorted Unique Identifier)**를 사용합니다.

### 선택 이유

| 기준 | UUID v4 | UUID v7 | TSID | ULID |
|------|---------|---------|------|------|
| 크기 | 128비트 | 128비트 | 64비트 | 128비트 |
| 시간순 정렬 | X | O | O | O |
| DB 인덱스 효율 | 낮음 | 중간 | 높음 | 중간 |
| 분산 생성 | O | O | O | O |
| 충돌 확률 | 극히 낮음 | 극히 낮음 | 매우 낮음 | 극히 낮음 |

### TSID 구조 (64비트)

```
 42비트        10비트        12비트
+----------+----------+----------+
| timestamp| node_id  | sequence |
+----------+----------+----------+
```

- **timestamp (42비트)**: 밀리초 단위, ~139년 지원
- **node_id (10비트)**: 최대 1024개 노드
- **sequence (12비트)**: 노드당 밀리초당 4096개 ID

### 구현

```kotlin
object TsidGenerator {
    private val factory = TsidFactory.builder()
        .withNode(getNodeId())
        .build()

    fun next(): Long = factory.create().toLong()
}

@JvmInline
value class UserId(val value: Long) {
    companion object {
        fun generate(): UserId = UserId(TsidGenerator.next())
    }
}
```

### API 표현

```json
{
  "id": 4829102938123,
  "email": "user@example.com"
}
```

## Consequences

### Positive

- **DB 최적화**: Long 타입으로 B-Tree 인덱스 최적화
- **시간순 정렬**: 생성 시간순 자연 정렬
- **분산 생성**: 노드 ID로 충돌 없는 분산 생성
- **작은 크기**: 64비트로 저장/전송 효율적
- **proposal.md 준수**: Ground Rules 2.2 호환

### Negative

- **노드 ID 관리**: 분산 환경에서 노드 ID 할당 필요
- **시간 의존성**: 시스템 시간 변조 시 충돌 가능
- **가독성**: UUID보다 사람이 읽기 어려움

### 마이그레이션 고려사항

- 기존 Auto-Increment ID 시스템에서 마이그레이션 시 ID 범위 분리 필요
- TSID는 항상 양수이므로 기존 음수 ID와 충돌 없음

## References

- [proposal.md - Section 2.2 Data Type Standards](../proposal.md)
- [Tsid.kt](../../modules/common/src/main/kotlin/com/template/common/id/Tsid.kt)
- [TSID Creator Library](https://github.com/f4b6a3/tsid-creator)
