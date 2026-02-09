---
name: tdd-workflow
description: "Use when implementing features with Test-Driven Development. Red-Green-Refactor cycle workflow guide. Triggers: TDD, 테스트 먼저, Red Green Refactor, 테스트 주도 개발"
---

# TDD Workflow Skill

테스트 주도 개발 워크플로우 참조 가이드.

> 📖 **참조 문서** - TDD 사이클 및 테스트 패턴 가이드

**Core principle:** Red before green, always.

## The Iron Law

```
NO IMPLEMENTATION CODE WITHOUT FAILING TEST FIRST
```

테스트 없이 프로덕션 코드를 작성하면 **즉시 중단**하고 테스트부터 작성하세요.

**No exceptions:**
- "간단한 수정이라서" → 테스트 먼저
- "시간이 없어서" → 테스트 먼저
- "나중에 테스트 추가할게" → 테스트 먼저
- "리팩토링만 할 건데" → 기존 테스트 확인 먼저

## TDD Cycle: Red → Green → Refactor

| Phase | Action | Description | 다음 단계 |
|-------|--------|-------------|----------|
| 🔴 **RED** | Write failing test | 실패하는 테스트 작성 | → GREEN |
| 🟢 **GREEN** | Make it pass (minimal) | 최소한의 코드로 통과 | → REFACTOR |
| 🔵 **REFACTOR** | Clean the code (tests pass) | 코드 개선 (테스트 유지) | → RED (반복) |

> **핵심**: RED → GREEN → REFACTOR 사이클을 반복하며 점진적으로 기능 구현

## Phase 1: RED - 실패하는 테스트 작성

### Step 1.1: 인터페이스 먼저 정의

```kotlin
// 어떤 기능이 필요한지 인터페이스로 표현
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>

data class CreateUserCommand(
    val email: String,
    val firstName: String,
    val lastName: String,
) : Command
```

### Step 1.2: 테스트 작성 (실패 확인)

```kotlin
class CreateUserServiceTest {

    private val userRepository = FakeUserRepository()
    private val eventPublisher = MockEventPublisher()
    private val sut = CreateUserService(userRepository, eventPublisher)

    @Test
    fun `should create user with valid email`() {
        // Given
        val command = CreateUserCommand(
            email = "test@example.com",
            firstName = "John",
            lastName = "Doe"
        )

        // When
        val result = sut.execute(command)

        // Then
        result.shouldBeSuccess()
        result.value.email.value shouldBe "test@example.com"
        result.value.status shouldBe UserStatus.PENDING_VERIFICATION
    }

    @Test
    fun `should fail when email already exists`() {
        // Given
        val existingEmail = "existing@example.com"
        userRepository.save(UserTestFixture.createUser(email = existingEmail))

        val command = CreateUserCommand(
            email = existingEmail,
            firstName = "John",
            lastName = "Doe"
        )

        // When
        val result = sut.execute(command)

        // Then
        result.shouldBeFailure()
        result.errorOrNull() shouldBe UserError.EmailAlreadyExists(Email.of(existingEmail))
    }

    @Test
    fun `should publish UserCreatedEvent`() {
        // Given
        val command = CreateUserCommand(
            email = "test@example.com",
            firstName = "John",
            lastName = "Doe"
        )

        // When
        sut.execute(command)

        // Then
        eventPublisher.shouldHavePublished<UserCreatedEvent> {
            it.email.value shouldBe "test@example.com"
        }
    }
}
```

### Step 1.3: 테스트 실행 → 실패 확인

```bash
./gradlew :modules:domains:user:test --tests "*CreateUserServiceTest*"
# 예상: 컴파일 에러 또는 테스트 실패
```

## Phase 2: GREEN - 최소한의 구현

### Step 2.1: 컴파일만 되도록

```kotlin
@Service
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {

    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        TODO("Not yet implemented")
    }
}
```

### Step 2.2: 테스트 통과하도록 최소 구현

```kotlin
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {

    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        val email = Email.of(command.email)

        // 중복 체크
        if (userRepository.existsByEmail(email)) {
            return Result.failure(UserError.EmailAlreadyExists(email))
        }

        // 사용자 생성
        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName)
        )

        // 저장
        val savedUser = userRepository.save(user)

        // 이벤트 발행
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return Result.success(savedUser)
    }
}
```

### Step 2.3: 테스트 실행 → 성공 확인

```bash
./gradlew :modules:domains:user:test --tests "*CreateUserServiceTest*"
# 예상: 모든 테스트 통과
```

## Phase 3: REFACTOR - 코드 개선

### Step 3.1: 코드 품질 개선

```kotlin
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {

    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        val email = command.email.toEmail()

        return validateEmailNotExists(email)
            .map { createAndSaveUser(command, email) }
            .onSuccess { publishEvents(it) }
    }

    private fun validateEmailNotExists(email: Email): Result<Unit, UserError> {
        return if (userRepository.existsByEmail(email)) {
            Result.failure(UserError.EmailAlreadyExists(email))
        } else {
            Result.success(Unit)
        }
    }

    private fun createAndSaveUser(command: CreateUserCommand, email: Email): User {
        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName)
        )
        return userRepository.save(user)
    }

    private fun publishEvents(user: User) {
        eventPublisher.publishAll(user.domainEvents())
        user.clearDomainEvents()
    }
}

// Extension function
private fun String.toEmail() = Email.of(this)
```

### Step 3.2: 테스트도 개선

```kotlin
class CreateUserServiceTest {

    private lateinit var userRepository: FakeUserRepository
    private lateinit var eventPublisher: MockEventPublisher
    private lateinit var sut: CreateUserService

    @BeforeEach
    fun setup() {
        userRepository = FakeUserRepository()
        eventPublisher = MockEventPublisher()
        sut = CreateUserService(userRepository, eventPublisher)
    }

    @Nested
    inner class `when creating user with valid data` {
        @Test
        fun `should return success with created user`() {
            val result = sut.execute(validCommand())

            result.shouldBeSuccess()
            result.value.email.value shouldBe "test@example.com"
        }

        @Test
        fun `should set initial status as PENDING_VERIFICATION`() {
            val result = sut.execute(validCommand())

            result.value.status shouldBe UserStatus.PENDING_VERIFICATION
        }

        @Test
        fun `should publish UserCreatedEvent`() {
            sut.execute(validCommand())

            eventPublisher.shouldHavePublished<UserCreatedEvent>()
        }
    }

    @Nested
    inner class `when email already exists` {
        @Test
        fun `should return failure with EmailAlreadyExists error`() {
            givenExistingUser(email = "existing@example.com")

            val result = sut.execute(commandWith(email = "existing@example.com"))

            result.shouldBeFailure()
            result.errorOrNull() shouldBeInstanceOf UserError.EmailAlreadyExists::class
        }
    }

    private fun validCommand() = CreateUserCommand(
        email = "test@example.com",
        firstName = "John",
        lastName = "Doe"
    )

    private fun commandWith(email: String) = validCommand().copy(email = email)

    private fun givenExistingUser(email: String) {
        userRepository.save(UserTestFixture.createUser(email = email))
    }
}
```

### Step 3.3: 테스트 재실행 → 여전히 성공

```bash
./gradlew :modules:domains:user:test --tests "*CreateUserServiceTest*"
# 예상: 모든 테스트 통과 (리팩토링 후에도)
```

## Test Fixtures

### Fake Repository

```kotlin
class FakeUserRepository : UserRepositoryPort {
    private val storage = mutableMapOf<UserId, User>()

    override fun save(aggregate: User): User {
        storage[aggregate.id] = aggregate
        return aggregate
    }

    override fun findById(id: UserId): User? = storage[id]

    override fun findByEmail(email: Email): User? =
        storage.values.find { it.email == email }

    override fun existsByEmail(email: Email): Boolean =
        storage.values.any { it.email == email }

    override fun existsById(id: UserId): Boolean = storage.containsKey(id)

    override fun deleteById(id: UserId) { storage.remove(id) }

    override fun findAll(): List<User> = storage.values.toList()

    // 테스트 헬퍼
    fun clear() = storage.clear()
    fun count() = storage.size
}
```

### Mock Event Publisher

```kotlin
class MockEventPublisher : EventPublisher {
    private val publishedEvents = mutableListOf<DomainEvent>()

    override fun publish(event: DomainEvent) {
        publishedEvents.add(event)
    }

    override fun publishAll(events: List<DomainEvent>) {
        publishedEvents.addAll(events)
    }

    // Assertion helpers
    inline fun <reified T : DomainEvent> shouldHavePublished(
        crossinline predicate: (T) -> Unit = {}
    ) {
        val event = publishedEvents.filterIsInstance<T>().firstOrNull()
            ?: fail("Expected ${T::class.simpleName} to be published")
        predicate(event)
    }

    fun shouldHavePublishedCount(count: Int) {
        publishedEvents.size shouldBe count
    }

    fun clear() = publishedEvents.clear()
}
```

### Test Fixture Factory

```kotlin
object UserTestFixture {
    fun createUser(
        id: UserId = UserId.generate(),
        email: String = "test@example.com",
        firstName: String = "John",
        lastName: String = "Doe",
        status: UserStatus = UserStatus.ACTIVE
    ): User = User.reconstitute(
        id = id,
        email = Email.of(email),
        name = UserName.of(firstName, lastName),
        status = status,
        lastLoginAt = null,
        createdAt = Instant.now()
    )

    fun createPendingUser() = createUser(status = UserStatus.PENDING_VERIFICATION)
    fun createActiveUser() = createUser(status = UserStatus.ACTIVE)
    fun createSuspendedUser() = createUser(status = UserStatus.SUSPENDED)
}
```

## Result Test Extensions

```kotlin
// 프로젝트 기본 제공 확장 함수 (modules/common/src/.../Result.kt)
// getOrNull(): Success면 값, Failure면 null
// errorOrNull(): Failure면 에러, Success면 null
// fold(onSuccess, onFailure): 양쪽 케이스 처리
// map(), flatMap(), onSuccess(), onFailure() 등

// Kotest assertion extensions (테스트에서 정의)
fun <T, E> Result<T, E>.shouldBeSuccess(): T {
    this.isSuccess shouldBe true
    return this.getOrNull()!!
}

fun <T, E> Result<T, E>.shouldBeFailure(): E {
    this.isFailure shouldBe true
    return this.errorOrNull()!!
}

// 사용 예시
result.shouldBeSuccess()
result.getOrNull()?.email shouldBe Email.of("test@example.com")

result.shouldBeFailure()
result.errorOrNull() shouldBeInstanceOf UserError.EmailAlreadyExists::class
```

## TDD Checklist

### Before Writing Test
- [ ] 요구사항 명확히 이해
- [ ] 인터페이스 먼저 정의
- [ ] 테스트 케이스 목록 작성

### While Writing Test
- [ ] Given-When-Then 구조
- [ ] 하나의 테스트는 하나의 동작만
- [ ] 테스트 이름은 기대 동작을 설명
- [ ] 경계값, 에러 케이스 포함

### After Implementation
- [ ] 모든 테스트 통과
- [ ] 커버리지 80% 이상
- [ ] 리팩토링 후에도 테스트 통과
- [ ] 정적 분석 통과

## 검증 명령어

```bash
# 특정 테스트 실행
./gradlew :modules:domains:user:test --tests "*CreateUserServiceTest*"

# 전체 테스트 실행
./gradlew test

# 커버리지 리포트
./gradlew jacocoTestReport
open build/reports/jacoco/test/html/index.html

# 정적 분석
./gradlew detekt ktlintCheck
```

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `kotlin-patterns` | Kotlin 코딩 패턴 |
| `hexagonal-patterns` | 아키텍처 패턴 |
| `/implement` | 코드 구현 |
| `/validate` | 코드 검증 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
