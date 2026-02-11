# Common Module - AGENTS.md

프로젝트 전체에서 사용하는 공통 유틸리티 모듈이에요. TSID 생성, Result 타입, 페이지네이션, Money 등 핵심 도구들을 제공해요.

> **중요**: 이 모듈도 **Spring 의존성이 없어야 해요**. 순수 Kotlin + 최소 라이브러리만!

## 이 모듈이 하는 일

```yaml
Module:
  Name: Common
  Type: Utility Module
  Package: com.template.common
  Spring Allowed: ❌ NO

Provides:
  ID Generation:
    - TsidGenerator: 64비트 시간순 정렬 ID

  Error Handling:
    - Result<T, E>: 함수형 에러 처리
    - DomainError: 에러 인터페이스

  Pagination:
    - CursorRequest/CursorPage: 커서 기반 페이징

  Value Types:
    - Money: 금액 계산 (BigDecimal)
    - Currency: 통화

  Security:
    - CurrentUser: 현재 사용자 정보
    - MaskingUtils: 개인정보 마스킹 (이메일, 전화번호, 이름)
```

## 디렉토리 구조

```
modules/common/
└── src/main/kotlin/com/template/common/
    ├── id/
    │   └── Tsid.kt              # TSID 생성기
    ├── result/
    │   └── Result.kt            # Result 모나드
    ├── error/
    │   └── DomainError.kt       # 에러 인터페이스
    ├── pagination/
    │   └── CursorPage.kt        # 커서 페이지네이션
    ├── money/
    │   └── Money.kt             # 금액 Value Object
    ├── audit/
    │   └── ...                  # 감사 로그
    └── security/
        ├── CurrentUser.kt       # 현재 사용자
        └── MaskingUtils.kt      # 개인정보 마스킹 유틸
```

## 주요 파일들과 특징

### Tsid.kt (ID 생성)

UUID 대신 사용하는 **64비트 시간순 정렬 ID**예요.

```kotlin
object TsidGenerator {
    private val factory = TsidFactory.builder()
        .withNodeBits(10)  // 최대 1024 노드 지원
        .build()

    fun generate(): Long = factory.create().toLong()

    fun generateTsid(): Tsid = factory.create()

    fun toString(id: Long): String = Tsid.from(id).toString()

    fun fromString(tsidString: String): Long = Tsid.from(tsidString).toLong()

    fun getTimestamp(id: Long): Long = Tsid.from(id).instant.toEpochMilli()
}

// 확장 함수
fun Long.toTsidString(): String = TsidGenerator.toString(this)
fun String.parseTsid(): Long = TsidGenerator.fromString(this)
```

**TSID vs UUID 비교**:

| 특성 | TSID | UUID |
|------|------|------|
| 크기 | 64비트 (Long) | 128비트 (String) |
| 정렬 | 시간순 정렬 가능 | 랜덤 |
| 인덱스 | B+Tree 최적화 | 인덱스 단편화 |
| 표현 | 13자 문자열 | 36자 문자열 |
| 생성 속도 | ~100만/초 | ~50만/초 |

**사용 예시**:
```kotlin
// ID Value Object에서 사용
@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long> {
    companion object {
        fun generate(): UserId = UserId(TsidGenerator.generate())
    }
}

// 문자열 변환
val id = UserId.generate()
val str = id.value.toTsidString()  // "0HZGWA2FCGT7X"
val back = str.parseTsid()         // Long 값
```

### Result.kt (에러 처리)

예외 대신 사용하는 **명시적 에러 처리** 타입이에요.

```kotlin
sealed class Result<out T, out E> {
    data class Success<T>(val value: T) : Result<T, Nothing>()
    data class Failure<E>(val error: E) : Result<Nothing, E>()

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    companion object {
        fun <T> success(value: T): Result<T, Nothing> = Success(value)
        fun <E> failure(error: E): Result<Nothing, E> = Failure(error)

        fun <T, E> fromNullable(value: T?, error: () -> E): Result<T, E> =
            value?.let { success(it) } ?: failure(error())

        inline fun <T> catching(block: () -> T): Result<T, Throwable> =
            try { success(block()) } catch (e: Throwable) { failure(e) }
    }
}
```

**핵심 확장 함수들**:

```kotlin
// 값 추출
fun <T, E> Result<T, E>.getOrNull(): T?
fun <T, E> Result<T, E>.errorOrNull(): E?
fun <T, E> Result<T, E>.getOrDefault(default: T): T
fun <T, E> Result<T, E>.getOrElse(default: (E) -> T): T

// 변환
fun <T, E, R> Result<T, E>.map(transform: (T) -> R): Result<R, E>
fun <T, E, F> Result<T, E>.mapError(transform: (E) -> F): Result<T, F>
fun <T, E, R> Result<T, E>.flatMap(transform: (T) -> Result<R, E>): Result<R, E>

// 사이드 이펙트
fun <T, E> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E>
fun <T, E> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E>

// 폴드
fun <T, E, R> Result<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R

// 조합
fun <A, B, E> Result<A, E>.zip(other: Result<B, E>): Result<Pair<A, B>, E>
```

**사용 예시**:

```kotlin
// UseCase에서 반환
fun execute(command: CreateUserCommand): Result<User, UserError> {
    if (userRepository.existsByEmail(command.email)) {
        return Result.failure(UserError.DuplicateEmail(command.email))
    }
    val user = User.create(...)
    return Result.success(userRepository.save(user))
}

// Controller에서 처리
val result = createUserUseCase.execute(command)

return result.fold(
    onSuccess = { user -> ResponseEntity.ok(UserResponse.from(user)) },
    onFailure = { error -> handleError(error) }
)

// 체이닝
userRepository.findById(userId)
    .toResult { UserError.NotFound(userId) }
    .flatMap { user -> user.activate() }
    .map { user -> userRepository.save(user) }
    .onSuccess { logger.info("User activated") }
    .onFailure { logger.warn("Activation failed: $it") }
```

### CursorPage.kt (페이지네이션)

Offset 대신 **커서 기반 페이지네이션**을 제공해요.

```kotlin
data class CursorRequest(
    val cursor: Long? = null,           // 시작 위치 (TSID)
    val limit: Int = DEFAULT_LIMIT,     // 가져올 개수 (1-100)
    val direction: Direction = FORWARD, // 방향
) {
    init {
        require(limit in MIN_LIMIT..MAX_LIMIT) {
            "Limit must be between $MIN_LIMIT and $MAX_LIMIT"
        }
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MIN_LIMIT = 1
        const val MAX_LIMIT = 100
    }
}

data class CursorPage<T>(
    val items: List<T>,
    val pageInfo: PageInfo,
) {
    data class PageInfo(
        val hasNextPage: Boolean,
        val hasPreviousPage: Boolean,
        val startCursor: String?,   // 첫 아이템 TSID
        val endCursor: String?,     // 마지막 아이템 TSID
        val totalCount: Long? = null, // 선택적 (성능상 생략 가능)
    )
}
```

**Cursor vs Offset 비교**:

| 특성 | Cursor | Offset |
|------|--------|--------|
| 대용량 성능 | O(1) | O(n) |
| 데이터 변경 시 | 안정적 | 중복/누락 발생 |
| 무한 스크롤 | 최적 | 비효율 |
| 페이지 점프 | 불가 | 가능 |

### Money.kt (금액)

**정밀한 금액 계산**을 위한 Value Object예요.

```kotlin
data class Money(
    val amount: BigDecimal,
    val currency: Currency,
) : Comparable<Money> {

    // 연산자 오버로딩
    operator fun plus(other: Money): Money { ... }
    operator fun minus(other: Money): Money { ... }
    operator fun times(multiplier: Number): Money { ... }
    operator fun div(divisor: Number): Money { ... }

    // 비교
    fun isZero(): Boolean
    fun isPositive(): Boolean
    fun isNegative(): Boolean

    // 유틸리티
    fun abs(): Money
    fun min(other: Money): Money
    fun max(other: Money): Money

    // 형식화
    fun format(locale: Locale = Locale.KOREA, includeSymbol: Boolean = true): String

    companion object {
        fun of(amount: Long, currency: Currency = Currency.DEFAULT): Money
        fun krw(amount: Long): Money  // 원화 편의 메서드
        fun usd(amount: Double): Money
        fun zero(currency: Currency = Currency.DEFAULT): Money
        fun sum(monies: Collection<Money>): Money
    }
}
```

**왜 BigDecimal인가?**:
```kotlin
// ❌ Double 사용 시 정밀도 문제
val price = 0.1 + 0.2  // 0.30000000000000004

// ✅ BigDecimal 사용
val price = Money.of(100) + Money.of(200)  // 정확히 300원
```

## 코딩 패턴과 주의사항

### DO (반드시 따라야 할 패턴)

| 패턴 | 설명 | 예시 |
|------|------|------|
| **TSID 사용** | 모든 ID는 TSID | `TsidGenerator.generate()` |
| **Result 반환** | 실패 가능한 함수 | `fun execute(): Result<T, E>` |
| **불변 객체** | data class + val | `data class Money(val amount: ...)` |
| **확장 함수 활용** | 유틸리티 함수 | `Long.toTsidString()` |

### DON'T (절대 하지 말아야 할 것)

| 안티패턴 | 문제점 | 올바른 방법 |
|----------|--------|------------|
| `UUID.randomUUID()` | 정렬 불가, 인덱스 비효율 | `TsidGenerator.generate()` |
| `throw exception` | 암묵적 에러 | `Result.failure()` |
| `Double` for money | 정밀도 손실 | `BigDecimal` |
| `result.getOrNull()!!` | NPE 위험 | `result.getOrElse { ... }` |

## Dependencies

```kotlin
// build.gradle.kts
dependencies {
    // TSID 라이브러리만
    implementation(libs.hypersistence.tsid)

    // 테스트
    testImplementation(libs.bundles.testing.unit)
}
```

**허용되는 의존성**:
- `hypersistence-tsid` (TSID 생성)
- Kotlin stdlib

**금지되는 의존성**:
- Spring Framework
- JPA/Hibernate

## Testing Guidelines

```kotlin
class TsidGeneratorTest {
    @Test
    fun `생성된 TSID는 양수여야 함`() {
        val id = TsidGenerator.generate()
        assertThat(id).isPositive()
    }

    @Test
    fun `연속 생성된 TSID는 증가해야 함`() {
        val ids = (1..100).map { TsidGenerator.generate() }
        assertThat(ids).isSorted()
    }

    @Test
    fun `문자열 변환 왕복이 동일해야 함`() {
        val original = TsidGenerator.generate()
        val str = original.toTsidString()
        val back = str.parseTsid()
        assertThat(back).isEqualTo(original)
    }
}

class ResultTest {
    @Test
    fun `Success의 map은 변환된 Success를 반환해야 함`() {
        val result: Result<Int, String> = Result.success(5)
        val mapped = result.map { it * 2 }
        assertThat(mapped.getOrNull()).isEqualTo(10)
    }

    @Test
    fun `Failure의 map은 동일한 Failure를 반환해야 함`() {
        val result: Result<Int, String> = Result.failure("error")
        val mapped = result.map { it * 2 }
        assertThat(mapped.isFailure).isTrue()
        assertThat(mapped.errorOrNull()).isEqualTo("error")
    }
}
```

## 주의해야 할 점들

| 문제 | 원인 | 해결 |
|------|------|------|
| TSID 충돌 | 동일 노드 ID | 환경별 노드 ID 설정 |
| Result 언래핑 실수 | `!!` 사용 | `getOrElse`, `fold` 사용 |
| Money 통화 혼합 | 다른 통화 연산 | 통화 검증 로직 추가 |
| 페이지 크기 초과 | limit 검증 없음 | CursorRequest init 블록 검증 |

## AI 어시스턴트를 위한 교훈

### 교훈 1: Result.getOrNull()!! 안티패턴

**문제 상황**:
- `Result.getOrNull()!!` 사용으로 Failure 케이스에서 NPE 발생

**잘못된 접근**:
```kotlin
// ❌ NPE 위험!
val user = createUserUseCase.execute(command).getOrNull()!!
```

**올바른 접근**:
```kotlin
// ✅ fold 사용
val response = createUserUseCase.execute(command).fold(
    onSuccess = { ResponseEntity.ok(it) },
    onFailure = { handleError(it) }
)

// ✅ getOrElse 사용
val user = createUserUseCase.execute(command).getOrElse {
    throw handleError(it)
}
```

### 교훈 2: TSID 노드 ID 충돌

**문제 상황**:
- 로컬에서 여러 인스턴스 실행 시 동일한 TSID 생성
- 결과: Primary Key 충돌

**해결**:
```kotlin
// application.yml에서 노드 ID 설정
tsid:
  node-id: ${TSID_NODE_ID:0}  # 환경변수로 분리

// 또는 인스턴스 인덱스 사용
tsid:
  node-id: ${HOSTNAME:0}
```

### 교훈 3: Money 통화 혼합 연산

**문제 상황**:
- 다른 통화끼리 연산 시도로 잘못된 금액 계산

**올바른 접근**:
```kotlin
// Money 클래스 내부
operator fun plus(other: Money): Money {
    require(this.currency == other.currency) {
        "Cannot add different currencies: ${this.currency} vs ${other.currency}"
    }
    return Money(amount + other.amount, currency)
}
```

## 변경 히스토리

| 날짜 | 변경 내용 | 영향 |
|------|----------|------|
| 2025-01-18 | AGENTS.md 초기 작성 | 문서화 |

## 관련 문서

- [Root AGENTS.md](../../agents.md) - 전체 프로젝트 가이드
- [modules/core/AGENTS.md](../core/AGENTS.md) - 헥사고날 추상화
- [modules/domains/user/AGENTS.md](../domains/user/AGENTS.md) - 참조 구현
