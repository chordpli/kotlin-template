# Code Style Rules

Kotlin 코드 스타일 규칙이에요. ktlint로 자동 포맷팅 돼요.

---

## STYLE-001: Import 규칙

와일드카드 import 금지

```kotlin
// ❌ 금지
import com.template.user.domain.*

// ✅ 허용
import com.template.user.domain.User
import com.template.user.domain.UserId
import com.template.user.domain.Email
```

---

## STYLE-002: 변수 선언

`var` 대신 `val` 우선 사용

```kotlin
// ❌ 지양
var name: String = "John"

// ✅ 권장
val name: String = "John"

// ✅ 변경이 필요한 경우만 var
var count = 0
items.forEach { count++ }
```

---

## STYLE-003: Null 처리

`!!` 연산자 사용 금지

```kotlin
// ❌ 금지
val user = userRepository.findById(id)!!

// ✅ 허용 - Elvis 연산자
val user = userRepository.findById(id)
    ?: return Result.failure(UserError.NotFound(id))

// ✅ 허용 - let/also
userRepository.findById(id)?.let { user ->
    // user 처리
}
```

---

## STYLE-004: DTO 클래스

DTO는 `data class` 사용

```kotlin
// ❌ 금지
class UserResponse(val id: Long, val email: String)

// ✅ 허용
data class UserResponse(
    val id: Long,
    val email: String
)
```

---

## STYLE-005: Value Object

단일 값 VO는 `@JvmInline value class` + `SingleValueObject<T>` 인터페이스 사용

```kotlin
// ❌ 지양 - 오버헤드 발생
data class UserId(val value: Long)

// ✅ 권장 - SingleValueObject 인터페이스 구현
@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long> {
    init {
        require(value > 0) { "UserId must be positive" }
    }

    companion object {
        fun generate(): UserId = UserId(TsidGenerator.generate())
    }
}

@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.isNotBlank()) { "Email cannot be blank" }
        require(value.contains("@")) { "올바른 이메일 형식이 아니에요" }
    }
}
```

**참고**: `SingleValueObject<T>`는 `modules/core`에 정의되어 있어요.

---

## STYLE-006: 함수 표현식

단일 표현식 함수는 `=` 사용

```kotlin
// ❌ 지양
fun isValid(): Boolean {
    return email.contains("@")
}

// ✅ 권장
fun isValid(): Boolean = email.contains("@")

// ✅ 여러 줄이면 블록 사용
fun validate(): Result<Unit, ValidationError> {
    if (email.isBlank()) {
        return Result.failure(ValidationError.EmptyEmail)
    }
    if (!email.contains("@")) {
        return Result.failure(ValidationError.InvalidFormat)
    }
    return Result.success(Unit)
}
```

---

## STYLE-007: Enum 저장

JPA Entity에서 Enum은 `EnumType.STRING` 사용

```kotlin
// ❌ 금지 - 순서 변경 시 데이터 깨짐
@Enumerated(EnumType.ORDINAL)
val status: UserStatus

// ✅ 허용
@Enumerated(EnumType.STRING)
@Column(name = "status")
val status: UserStatus
```

---

## STYLE-008: 네이밍 컨벤션

| 대상 | 규칙 | 예시 |
|------|------|------|
| 클래스 | PascalCase | `UserService`, `CreateUserCommand` |
| 함수/변수 | camelCase | `findById`, `userName` |
| 상수 | SCREAMING_SNAKE_CASE | `MAX_RETRY_COUNT` |
| 패키지 | lowercase | `com.template.user.domain` |

### 접미사 규칙

| 레이어 | 접미사 | 예시 |
|--------|--------|------|
| Controller | `Controller` | `UserController` |
| Service | `Service` | `CreateUserService` |
| Repository Port | `Port` | `UserRepositoryPort` |
| Repository Adapter | `Adapter` | `UserRepositoryAdapter` |
| JPA Entity | `JpaEntity` | `UserJpaEntity` |
| JPA Repository | `JpaRepository` | `UserJpaRepository` |
| Request DTO | `Request` | `CreateUserRequest` |
| Response DTO | `Response` | `UserResponse` |
| Command | `Command` | `CreateUserCommand` |
| Query | `Query` | `GetUserQuery` |
| Event | `Event` | `UserCreatedEvent` |
| Error | `Error` | `UserError` |

---

## STYLE-009: 파일 구조

```kotlin
// 1. 패키지 선언
package com.template.user.domain

// 2. Import (알파벳 순, 그룹화)
import com.template.core.domain.model.AbstractAggregateRoot
import com.template.common.id.TsidGenerator
import java.time.Instant

// 3. 클래스 선언
class User private constructor(
    override val id: UserId,
    private var _email: Email,
    private var _name: String,
    val createdAt: Instant
) : AbstractAggregateRoot<UserId>() {

    // 4. Public getters (불변 외부 인터페이스)
    val email: Email get() = _email
    val name: String get() = _name

    // 5. Companion object (팩토리 메서드)
    companion object {
        fun create(...): User { ... }      // 새 엔티티 생성 (이벤트 발행)
        fun reconstitute(...): User { ... } // DB에서 복원 (이벤트 없음)
    }

    // 6. Public 메서드 (Result 타입 반환)
    fun updateEmail(newEmail: Email): Result<User, UserError> { ... }

    // 7. Private 메서드
    private fun validate() { ... }
}
```

---

## 자동 포맷팅

```bash
# 전체 프로젝트 포맷팅
make format

# 특정 모듈만
./gradlew :modules:domains:user:ktlintFormat
```

ktlint 설정: `gradle/plugins/src/main/kotlin/template.kotlin-conventions.gradle.kts`
