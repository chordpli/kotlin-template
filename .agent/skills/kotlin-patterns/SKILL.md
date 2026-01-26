---
name: kotlin-patterns
description: "Kotlin best practices and idiomatic coding patterns. Reference guide for Kotlin development. Triggers: Kotlin 패턴, 코딩 스타일, 모범 사례, idiom"
---

# Kotlin Patterns Skill

Kotlin 모범 사례 및 코딩 패턴 참조 가이드.

> 📖 **참조 문서** - 워크플로우 스킬이 아닌 참조용 패턴 문서

## Idiomatic Kotlin

### 1. Null Safety

```kotlin
// ❌ 피해야 할 패턴
val user = getUser()!!  // NPE 위험
if (user != null) {
    doSomething(user)
}

// ✅ 권장 패턴
val user = getUser() ?: return  // Early return
val user = getUser() ?: throw UserNotFoundException()

// Safe call chain
user?.profile?.email?.let { sendEmail(it) }

// Elvis operator with logging
val user = findUser(id) ?: run {
    logger.warn { "User not found: $id" }
    return Result.failure(UserError.NotFound(id))
}
```

### 2. Immutability

```kotlin
// ❌ 가변 상태
var counter = 0
val mutableList = mutableListOf<User>()

// ✅ 불변 상태
val counter = AtomicInteger(0)
val users: List<User> = listOf(user1, user2)

// Data class copy
data class User(val name: String, val email: String)
val updatedUser = user.copy(email = "new@email.com")
```

### 3. Data Classes

```kotlin
// DTO에 사용
data class CreateUserRequest(
    val email: String,
    val firstName: String,
    val lastName: String,
)

// 구조 분해
val (email, firstName, lastName) = request

// Equals/HashCode 자동 생성
user1 == user2  // 내용 비교
```

### 4. Value Classes

```kotlin
// 단일 값 Value Object - SingleValueObject<T> 인터페이스 구현 필수
@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long> {
    init {
        require(value > 0) { "UserId must be positive" }
    }

    companion object {
        fun generate() = UserId(TsidGenerator.generate())
    }
}

@JvmInline
value class Email(override val value: String) : SingleValueObject<String> {
    init {
        require(value.isNotBlank()) { "Email cannot be blank" }
        require(value.matches(EMAIL_REGEX)) { "Invalid email format" }
    }

    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()
        fun of(value: String) = Email(value.trim().lowercase())
    }
}

// SingleValueObject<T>는 modules/core에 정의됨
// 런타임 오버헤드 없음 + 타입 안전성 제공
```

### 5. Sealed Classes

```kotlin
// 에러 타입 정의
sealed interface UserError : DomainError {
    data class NotFound(val id: UserId) : UserError {
        override val code = "USER_NOT_FOUND"
        override val message = "User not found: ${id.value}"
    }

    data class EmailAlreadyExists(val email: Email) : UserError {
        override val code = "EMAIL_ALREADY_EXISTS"
        override val message = "Email already exists: ${email.value}"
    }

    data class InvalidStatusTransition(
        val from: UserStatus,
        val to: UserStatus
    ) : UserError {
        override val code = "INVALID_STATUS_TRANSITION"
        override val message = "Cannot transition from $from to $to"
    }
}

// 완전한 when 처리
fun handleError(error: UserError): String = when (error) {
    is UserError.NotFound -> "User not found"
    is UserError.EmailAlreadyExists -> "Email exists"
    is UserError.InvalidStatusTransition -> "Invalid transition"
    // 컴파일러가 모든 케이스 처리 강제
}
```

### 6. Extension Functions

```kotlin
// 유틸리티 확장
fun String.toEmail(): Email = Email.of(this)
fun Long.toUserId(): UserId = UserId(this)

// Collection 확장
fun <T> List<T>.toCursorPage(
    cursor: String?,
    limit: Int
): CursorPage<T> {
    val hasNext = this.size > limit
    val items = if (hasNext) this.dropLast(1) else this
    return CursorPage(
        items = items,
        hasNext = hasNext,
        nextCursor = if (hasNext) items.lastOrNull()?.let { /* cursor 생성 */ } else null
    )
}

// Domain 확장
fun User.isEligibleForPromotion(): Boolean =
    status == UserStatus.ACTIVE && createdAt.isBefore(Instant.now().minus(30, ChronoUnit.DAYS))
```

### 7. Scope Functions

```kotlin
// let: null 체크 후 변환
user?.let { userResponse ->
    sendEmail(userResponse.email)
}

// also: 부수 효과 (로깅, 디버깅)
val user = userRepository.save(newUser).also {
    logger.info { "User created: ${it.id}" }
}

// apply: 객체 구성
val user = User().apply {
    email = Email.of("test@example.com")
    name = UserName.of("John", "Doe")
}

// run: 객체 컨텍스트에서 계산
val formattedName = user.run {
    "${name.firstName} ${name.lastName}"
}

// with: 여러 프로퍼티 접근
with(user) {
    println(email)
    println(status)
    println(createdAt)
}
```

## Result Pattern

```kotlin
// Result sealed class
sealed class Result<out T, out E> {
    data class Success<T>(val value: T) : Result<T, Nothing>()
    data class Failure<E>(val error: E) : Result<Nothing, E>()

    fun <R> map(transform: (T) -> R): Result<R, E> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    fun <R> flatMap(transform: (T) -> Result<R, E>): Result<R, E> = when (this) {
        is Success -> transform(value)
        is Failure -> this
    }

    fun onSuccess(action: (T) -> Unit): Result<T, E> {
        if (this is Success) action(value)
        return this
    }

    fun onFailure(action: (E) -> Unit): Result<T, E> {
        if (this is Failure) action(error)
        return this
    }

    fun <R> fold(onSuccess: (T) -> R, onFailure: (E) -> R): R = when (this) {
        is Success -> onSuccess(value)
        is Failure -> onFailure(error)
    }

    companion object {
        fun <T> success(value: T): Result<T, Nothing> = Success(value)
        fun <E> failure(error: E): Result<Nothing, E> = Failure(error)
    }
}

// 사용 예시
fun createUser(command: CreateUserCommand): Result<User, UserError> {
    if (userRepository.existsByEmail(command.email)) {
        return Result.failure(UserError.EmailAlreadyExists(command.email))
    }

    val user = User.create(
        email = Email.of(command.email),
        name = UserName.of(command.firstName, command.lastName)
    )

    return Result.success(userRepository.save(user))
}
```

## Testing Patterns

```kotlin
// JUnit 5 + Kotest Assertions
class UserTest {
    @Test
    fun `should create user with pending status`() {
        val user = User.create(
            email = Email.of("test@example.com"),
            name = UserName.of("John", "Doe")
        )

        user.status shouldBe UserStatus.PENDING_VERIFICATION
    }

    @Nested
    inner class WhenActivatingUser {
        @Test
        fun `should succeed for pending user`() {
            val user = UserTestFixture.createPendingUser()
            val result = user.activate()

            result.shouldBeSuccess()
            result.value.status shouldBe UserStatus.ACTIVE
        }

        @Test
        fun `should fail for already active user`() {
            val user = UserTestFixture.createActiveUser()
            val result = user.activate()

            result.shouldBeFailure()
            result.error shouldBeInstanceOf UserError.InvalidStatusTransition::class
        }
    }
}
```

## Logger Pattern

```kotlin
// Kotlin Logging 사용
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

class CreateUserService(...) {
    fun execute(command: CreateUserCommand): Result<User, UserError> {
        logger.info { "Creating user: ${command.email}" }

        return try {
            // ...
            logger.debug { "User created successfully: ${user.id}" }
            Result.success(user)
        } catch (e: Exception) {
            logger.error(e) { "Failed to create user: ${command.email}" }
            Result.failure(UserError.CreationFailed(e.message))
        }
    }
}
```

## Anti-Patterns to Avoid

| DO NOT | DO |
|--------|-----|
| `!!` 연산자 | `?:`, `?.let`, `requireNotNull` |
| `var` 남발 | `val` 기본 사용 |
| `Any` 타입 | 구체적인 타입 또는 제네릭 |
| 긴 함수 | 작은 단위로 분리 |
| 부수 효과 있는 getter | 명시적인 메서드명 |
| 예외 던지기 | Result 타입 반환 |
| `UUID.randomUUID()` | `TsidGenerator.generate()` |
| `@ManyToOne` | ID reference + 별도 쿼리 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `hexagonal-patterns` | 아키텍처 패턴 |
| `tdd-workflow` | TDD 워크플로우 |
| `/implement` | 코드 구현 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
