# ADR-0006: Cursor 기반 페이지네이션

## Status
Accepted

## Context

API에서 대용량 데이터를 페이징하는 방식을 결정해야 했습니다. proposal.md의 Ground Rules 2.2에서 Cursor 기반 페이지네이션을 명시했습니다.

고려한 대안:
1. **Offset Pagination**: `LIMIT 10 OFFSET 20`
   - 장점: 구현 단순
   - 단점: 깊은 페이지에서 성능 저하, 데이터 변경 시 중복/누락

2. **Cursor Pagination**: `WHERE id > :lastId LIMIT 10`
   - 장점: 일관된 성능, 실시간 데이터 안전
   - 단점: 특정 페이지 직접 이동 불가

3. **Keyset Pagination**: 다중 컬럼 커서
   - 장점: 정렬 조건 유연
   - 단점: 복잡한 구현

## Decision

**TSID 기반 Cursor Pagination**을 사용합니다.

### 요청 구조

```kotlin
data class CursorRequest(
    val cursor: Long? = null,     // 마지막 조회 ID (TSID)
    val limit: Int = 20,          // 페이지 크기
    val direction: Direction = FORWARD
)
```

### 응답 구조

```kotlin
data class CursorPage<T>(
    val items: List<T>,
    val pageInfo: PageInfo
)

data class PageInfo(
    val hasNextPage: Boolean,
    val hasPreviousPage: Boolean,
    val startCursor: String?,
    val endCursor: String?,
    val totalCount: Long? = null
)
```

### API 예시

**Request:**
```http
GET /api/v1/users?cursor=eyJpZCI6NDgyOTEwMjkzODEyM30&limit=20
```

**Response:**
```json
{
  "items": [...],
  "pageInfo": {
    "hasNextPage": true,
    "hasPreviousPage": true,
    "startCursor": "eyJpZCI6NDgyOTEwMjkzODEwMH0",
    "endCursor": "eyJpZCI6NDgyOTEwMjkzODEyM30",
    "totalCount": null
  }
}
```

### 쿼리 구현

```kotlin
fun findAllWithCursor(request: CursorRequest): CursorPage<User> {
    val query = queryFactory
        .selectFrom(user)
        .where(cursorCondition(request.cursor))
        .orderBy(user.id.desc())
        .limit(request.limit + 1)  // +1 for hasNext detection

    val items = query.fetch()
    val hasMore = items.size > request.limit

    return CursorPage.of(items, request, { it.id.value })
}
```

## Consequences

### Positive

- **일관된 성능**: 페이지 깊이와 무관한 O(1) 성능
- **실시간 안전**: 데이터 변경 시에도 중복/누락 없음
- **TSID 활용**: 시간순 정렬된 ID로 자연스러운 커서
- **proposal.md 준수**: Ground Rules 2.2 호환

### Negative

- **직접 페이지 이동 불가**: "50페이지로 이동" 같은 UX 불가
- **totalCount 비용**: 전체 개수 조회는 선택적 (성능 트레이드오프)
- **정렬 제한**: 커서 기준 컬럼으로만 정렬 가능

### 성능 비교

| 페이지 | Offset | Cursor |
|--------|--------|--------|
| 1 | 1ms | 1ms |
| 100 | 10ms | 1ms |
| 10,000 | 1000ms | 1ms |
| 100,000 | 10s+ | 1ms |

### 커서 인코딩

```kotlin
// 커서 생성 (TSID → Base64)
fun Long.toTsidString(): String =
    Base64.getUrlEncoder().encodeToString(this.toString().toByteArray())

// 커서 파싱 (Base64 → TSID)
fun String.parseTsid(): Long =
    String(Base64.getUrlDecoder().decode(this)).toLong()
```

## References

- [proposal.md - Section 2.2 Data Type Standards](../proposal.md)
- [CursorPage.kt](../../modules/common/src/main/kotlin/com/template/common/pagination/CursorPage.kt)
- [Slack Engineering - Evolving API Pagination](https://slack.engineering/evolving-api-pagination-at-slack/)
