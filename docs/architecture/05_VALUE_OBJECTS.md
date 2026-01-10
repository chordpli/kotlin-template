# 5. Value Objects 및 데이터 타입 표준

본 문서는 [proposal.md의 Ground Rules](../proposal.md#2-ground-rules)에 정의된 데이터 타입 표준의 구현을 설명합니다.

## 5.1 데이터 타입 표준 개요

| 항목 | 타입 규약 | 예시 | 구현 위치 |
| :--- | :--- | :--- | :--- |
| **ID** | TSID (Long) | `4829102938123` | `com.template.common.id` |
| **시간** | Instant (UTC) | `2024-01-15T09:30:00Z` | Java Time API |
| **금액** | BigDecimal + Currency | `{ amount: 10000, currency: "KRW" }` | `com.template.common.money` |
| **페이징** | Cursor Based | `{ cursor: "...", size: 20 }` | `com.template.common.pagination` |

## 5.2 TSID (Time-Sorted ID)

### 설계 이유
- **UUID 대안**: 64비트로 더 컴팩트하며, 시간순 정렬 가능
- **DB 인덱싱 최적화**: B-Tree 인덱스에서 순차 삽입 성능 향상
- **URL 친화적**: Base62 인코딩 시 13자리 문자열

### 사용법
```kotlin
import com.template.common.id.TsidGenerator

// ID 생성
val userId = TsidGenerator.nextId()       // Long: 4829102938123
val orderId = TsidGenerator.nextString()  // String: "0HWGD2G98V8R7"

// Value Object로 래핑
data class UserId(val value: Long) : SingleValueObject<Long>
```

### 주의사항
- 분산 환경에서는 노드 ID 설정 필요
- 초당 4,096개 ID 생성 가능 (per worker)

## 5.3 Money Value Object

### 설계 원칙
1. **정밀도**: `BigDecimal` 사용으로 부동소수점 오차 방지
2. **불변성**: 모든 연산이 새로운 인스턴스 반환
3. **타입 안전성**: 서로 다른 통화 간 연산 시 예외 발생
4. **Private 생성자**: 팩토리 메서드를 통한 인스턴스 생성 강제

### 지원 통화
| 통화 | ISO 코드 | 기호 | 소수점 자릿수 |
| :--- | :--- | :--- | :--- |
| 한국 원화 | KRW | 원 | 0 |
| 미국 달러 | USD | $ | 2 |
| 유로 | EUR | € | 2 |
| 일본 엔화 | JPY | ¥ | 0 |

### 팩토리 메서드
```kotlin
import com.template.common.money.Money
import com.template.common.money.Currency

// 기본 생성 (KRW가 기본값)
val price = Money.of(10000)                      // 10,000 KRW
val price2 = Money.of(10000L)                    // Long 타입
val price3 = Money.of("10000")                   // String (정밀도 유지)

// 통화 지정
val usdPrice = Money.of(99.99, Currency.USD)     // $99.99
val eurPrice = Money.of(49.99, Currency.EUR)     // €49.99

// 편의 팩토리
val krw = Money.krw(10000)                       // 10,000 KRW
val usd = Money.usd(99.99)                       // $99.99
val eur = Money.eur(49.99)                       // €49.99

// Zero 값
val zero = Money.zero()                          // 0 KRW
val zeroUsd = Money.zero(Currency.USD)           // $0.00
```

### 산술 연산
```kotlin
val a = Money.krw(10000)
val b = Money.krw(3000)

// 기본 연산
val sum = a + b                    // 13,000 KRW
val diff = a - b                   // 7,000 KRW
val multiplied = a * 1.5           // 15,000 KRW
val divided = a / 4                // 2,500 KRW
val negated = -a                   // -10,000 KRW

// 컬렉션 합계
val total = Money.sum(listOf(
    Money.krw(1000),
    Money.krw(2000),
    Money.krw(3000)
))                                 // 6,000 KRW
```

### 비교 연산
```kotlin
val a = Money.krw(10000)
val b = Money.krw(5000)

// Comparable 구현
a > b                              // true
a >= b                             // true
a < b                              // false

// 상태 검사
a.isZero()                         // false
a.isPositive()                     // true
a.isNegative()                     // false

// 명시적 비교 메서드
a.isGreaterThan(b)                 // true
a.isLessThan(b)                    // false
```

### 유틸리티 메서드
```kotlin
val money = Money.krw(-5000)

// 절대값
money.abs()                        // 5,000 KRW

// 최소/최대
val min = a.min(b)                 // 5,000 KRW
val max = a.max(b)                 // 10,000 KRW

// Long 변환 (KRW, JPY처럼 소수점 없는 통화)
money.toLong()                     // -5000L
money.toLongRounded()              // 반올림 후 Long 변환
```

### 환율 변환
```kotlin
val krw = Money.krw(1000)
val rate = BigDecimal("0.00075")   // 1 KRW = 0.00075 USD

val usd = krw.convertTo(Currency.USD, rate)  // $0.75
```

### 포맷팅
```kotlin
val krw = Money.krw(10000)
val usd = Money.usd(99.99)

// 기본 포맷 (로케일 자동 적용)
krw.format()                       // "10,000원"
usd.format()                       // "$99.99"

// 심볼 제외
krw.format(includeSymbol = false)  // "10,000"

// 문자열 변환
krw.toString()                     // "KRW 10000"
```

### 통화 불일치 예외
```kotlin
val krw = Money.krw(10000)
val usd = Money.usd(100.0)

// 다른 통화 간 연산 시 예외 발생
krw + usd  // IllegalArgumentException: Currency mismatch: KRW vs USD
krw.compareTo(usd)  // IllegalArgumentException
```

## 5.4 Instant (시간)

### 설계 원칙
- **UTC 저장**: 모든 시간은 UTC로 저장 (KST 저장 금지)
- **Instant 타입**: `java.time.Instant` 사용
- **표현 분리**: 클라이언트에게 보여줄 때만 시간대 변환

### 사용법
```kotlin
import java.time.Instant
import java.time.ZoneId

// 현재 시간 (UTC)
val now = Instant.now()

// ISO 8601 형식
now.toString()  // "2024-01-15T09:30:00Z"

// 클라이언트 표시용 변환
val kst = now.atZone(ZoneId.of("Asia/Seoul"))
```

### JPA 매핑
```kotlin
@Entity
class Order(
    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    var completedAt: Instant? = null
)
```

## 5.5 Cursor 기반 페이지네이션

### 설계 이유
- **Offset 쿼리 지양**: 대용량 데이터에서 OFFSET은 성능 저하 유발
- **일관성 보장**: 페이지 간 이동 중 데이터 변경에 대응
- **무한 스크롤 지원**: 모바일 UX에 적합

### 구현 예시
```kotlin
data class CursorPage<T>(
    val data: List<T>,
    val cursor: String?,      // 다음 페이지 커서 (없으면 마지막 페이지)
    val hasNext: Boolean
)

// 요청
data class CursorRequest(
    val cursor: String? = null,
    val size: Int = 20
)
```

### API 응답 예시
```json
{
  "data": [...],
  "cursor": "eyJpZCI6MTAwLCJjcmVhdGVkQXQiOiIyMDI0LTAxLTE1VDA5OjMwOjAwWiJ9",
  "hasNext": true
}
```

## 5.6 Value Object 구현 패턴

### SingleValueObject 인터페이스
단일 값을 래핑하는 Value Object의 기반 인터페이스입니다.

```kotlin
interface SingleValueObject<T> {
    val value: T
}

// 구현 예시
@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.matches(EMAIL_REGEX)) { "Invalid email format: $value" }
    }

    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()
    }
}

@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long>
```

### 복합 Value Object
여러 값을 조합하는 Value Object입니다.

```kotlin
data class Address(
    val street: String,
    val city: String,
    val zipCode: String,
    val country: String
) {
    init {
        require(street.isNotBlank()) { "Street cannot be blank" }
        require(zipCode.matches(ZIPCODE_REGEX)) { "Invalid zip code" }
    }
}

data class DateRange(
    val start: Instant,
    val end: Instant
) {
    init {
        require(start.isBefore(end)) { "Start must be before end" }
    }

    fun contains(instant: Instant): Boolean =
        !instant.isBefore(start) && !instant.isAfter(end)
}
```

## 5.7 도메인별 Value Object 가이드

시나리오 구현 시 필요한 Value Object 예시입니다.

### Banking 시나리오
```kotlin
// 계좌번호
@JvmInline
value class AccountNumber(override val value: String) : SingleValueObject<String>

// 거래 금액 (Money 사용)
typealias TransactionAmount = Money

// 이자율
data class InterestRate(val value: BigDecimal) {
    init {
        require(value >= BigDecimal.ZERO) { "Interest rate cannot be negative" }
    }

    fun calculate(principal: Money, days: Int): Money {
        val dailyRate = value.divide(BigDecimal(365), 10, RoundingMode.HALF_UP)
        return principal * (dailyRate * BigDecimal(days))
    }
}
```

### Ticketing 시나리오
```kotlin
// 좌석 번호
data class SeatNumber(
    val section: String,
    val row: Int,
    val number: Int
) {
    override fun toString() = "$section-$row-$number"
}

// 티켓 가격 (Money 사용)
typealias TicketPrice = Money

// 예매 기간
data class ReservationPeriod(
    val openAt: Instant,
    val closeAt: Instant
) : DateRange(openAt, closeAt) {
    fun isOpen(): Boolean = contains(Instant.now())
}
```
