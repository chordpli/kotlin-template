---
name: hexagonal-patterns
description: "Hexagonal Architecture (Ports and Adapters) patterns. Reference guide for architectural patterns. Triggers: 헥사고날, 포트 어댑터, 아키텍처 패턴, 레이어 구조"
---

# Hexagonal Architecture Patterns Skill

헥사고날 아키텍처(포트와 어댑터) 패턴 참조 가이드.

> 📖 **참조 문서** - 워크플로우 스킬이 아닌 참조용 패턴 문서

## Core Concepts

### 레이어 구조

```
┌───────────────────────────────────────────────────────────────┐
│                    ADAPTER (Input)                            │
│    Controller, CLI, Message Consumer, Scheduler               │
└────────────────────────────┬──────────────────────────────────┘
                             │ calls
                             ▼
┌───────────────────────────────────────────────────────────────┐
│                    PORT (Input)                               │
│    UseCase Interface, Command, Query                          │
└────────────────────────────┬──────────────────────────────────┘
                             │ implemented by
                             ▼
┌───────────────────────────────────────────────────────────────┐
│                APPLICATION SERVICE                            │
│    @Service, UseCase Implementation, Transaction              │
└────────────────────────────┬──────────────────────────────────┘
                             │ uses
                             ▼
┌───────────────────────────────────────────────────────────────┐
│                    DOMAIN                                     │
│    Entity, Value Object, Domain Event, Domain Service         │
└────────────────────────────┬──────────────────────────────────┘
                             │ accessed through
                             ▼
┌───────────────────────────────────────────────────────────────┐
│                    PORT (Output)                              │
│    Repository Interface, EventPublisher Interface             │
└────────────────────────────┬──────────────────────────────────┘
                             │ implemented by
                             ▼
┌───────────────────────────────────────────────────────────────┐
│                    ADAPTER (Output)                           │
│    JPA Repository, Kafka Publisher, REST Client               │
└───────────────────────────────────────────────────────────────┘
```

## Input Port Pattern

### Command (상태 변경)

```kotlin
// 1. Command 정의
data class CreateUserCommand(
    val email: String,
    val firstName: String,
    val lastName: String,
) : Command

// 2. UseCase 인터페이스
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>

// 3. Service 구현
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : CreateUserUseCase {

    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        val email = Email.of(command.email)

        if (userRepository.existsByEmail(email)) {
            return Result.failure(UserError.EmailAlreadyExists(email))
        }

        val user = User.create(
            email = email,
            name = UserName.of(command.firstName, command.lastName)
        )

        val savedUser = userRepository.save(user)

        // 도메인 이벤트 발행
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return Result.success(savedUser)
    }
}
```

### Query (조회 전용)

```kotlin
// 1. Query 정의
data class GetUserByIdQuery(val userId: Long) : Query

// 2. QueryUseCase 인터페이스
interface GetUserByIdUseCase : QueryUseCase<GetUserByIdQuery, Result<User, UserError>>

// 3. Service 구현 (readOnly)
@Service
@Transactional(readOnly = true)
class GetUserByIdService(
    private val userRepository: UserRepositoryPort,
) : GetUserByIdUseCase {

    override fun execute(query: GetUserByIdQuery): Result<User, UserError> {
        val userId = UserId(query.userId)
        val user = userRepository.findById(userId)
            ?: return Result.failure(UserError.NotFound(userId))

        return Result.success(user)
    }
}
```

## Output Port Pattern

### Repository Port

```kotlin
// Port 인터페이스 (순수 Kotlin)
interface UserRepositoryPort : Repository<User, UserId> {
    fun findByEmail(email: Email): User?
    fun existsByEmail(email: Email): Boolean
    fun findAllWithCursor(request: CursorRequest): CursorPage<User>
}

// Adapter 구현 (Spring Data JPA)
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository,
    private val mapper: UserMapper,
) : UserRepositoryPort {

    override fun save(aggregate: User): User {
        val entity = mapper.toEntity(aggregate)
        val saved = jpaRepository.save(entity)
        return mapper.toDomain(saved)
    }

    override fun findById(id: UserId): User? {
        return jpaRepository.findByIdOrNull(id.value)?.let { mapper.toDomain(it) }
    }

    override fun findByEmail(email: Email): User? {
        return jpaRepository.findByEmail(email.value)?.let { mapper.toDomain(it) }
    }

    override fun existsByEmail(email: Email): Boolean {
        return jpaRepository.existsByEmail(email.value)
    }
}
```

### Event Publisher Port

```kotlin
// Port 인터페이스
interface EventPublisher {
    fun publish(event: DomainEvent)
    fun publishAll(events: List<DomainEvent>)
}

// Adapter 구현 (Spring Events)
@Component
class SpringEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher,
) : EventPublisher {

    override fun publish(event: DomainEvent) {
        applicationEventPublisher.publishEvent(event)
    }

    override fun publishAll(events: List<DomainEvent>) {
        events.forEach { publish(it) }
    }
}
```

## Input Adapter Pattern

### REST Controller

```kotlin
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val createUserUseCase: CreateUserUseCase,
    private val getUserByIdUseCase: GetUserByIdUseCase,
) {
    @PostMapping
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest
    ): UserResponse {  // DTO 직접 반환, NOT ResponseEntity
        val result = createUserUseCase.execute(
            CreateUserCommand(
                email = request.email,
                firstName = request.firstName,
                lastName = request.lastName
            )
        )

        return result.fold(
            onSuccess = { UserResponse.from(it) },
            onFailure = { throw it.toException() }
        )
    }

    @GetMapping("/{id}")
    fun getUser(@PathVariable id: Long): UserResponse {
        val result = getUserByIdUseCase.execute(GetUserByIdQuery(id))

        return result.fold(
            onSuccess = { UserResponse.from(it) },
            onFailure = { throw it.toException() }
        )
    }
}
```

## Domain Patterns

### Aggregate Root

```kotlin
// modules/core 정의 - 제네릭 타입 파라미터 사용
abstract class AbstractAggregateRoot<ID> : AggregateRoot<ID> {
    @Transient  // JPA 영속화 방지
    private val recordedEvents: MutableList<DomainEvent> = mutableListOf()

    override fun domainEvents(): List<DomainEvent> = recordedEvents.toList()

    override fun clearDomainEvents() { recordedEvents.clear() }

    protected fun registerEvent(event: DomainEvent) {
        recordedEvents.add(event)
    }
}

// 구현 예시 - AbstractAggregateRoot<UserId> 상속
class User private constructor(
    override val id: UserId,  // AggregateRoot<ID>의 id 구현
    private var _email: Email,
    private var _name: UserName,
    private var _status: UserStatus,
    private var _lastLoginAt: Instant?,
    val createdAt: Instant,
) : AbstractAggregateRoot<UserId>() {

    val email: Email get() = _email
    val name: UserName get() = _name
    val status: UserStatus get() = _status
    val lastLoginAt: Instant? get() = _lastLoginAt

    companion object {
        // 새 엔티티 생성 (이벤트 발생)
        fun create(email: Email, name: UserName): User {
            val user = User(
                id = UserId.generate(),
                _email = email,
                _name = name,
                _status = UserStatus.PENDING_VERIFICATION,
                _lastLoginAt = null,
                createdAt = Instant.now()
            )
            user.registerEvent(UserCreatedEvent(user.id, email, name))
            return user
        }

        // DB에서 복원 (이벤트 없음)
        fun reconstitute(
            id: UserId,
            email: Email,
            name: UserName,
            status: UserStatus,
            lastLoginAt: Instant?,
            createdAt: Instant
        ): User = User(id, email, name, status, lastLoginAt, createdAt)
    }

    // 비즈니스 메서드 - Result 타입 반환
    fun activate(): Result<Unit, UserError> {
        if (!_status.canBeActivated()) {
            return Result.failure(
                UserError.InvalidStatusTransition(_status, UserStatus.ACTIVE)
            )
        }
        _status = UserStatus.ACTIVE
        registerEvent(UserActivatedEvent(id))
        return Result.success(Unit)
    }
}
```

### Value Object

```kotlin
// ID Value Object - SingleValueObject<Long> 구현
@JvmInline
value class UserId(override val value: Long) : SingleValueObject<Long> {
    init {
        require(value > 0) { "UserId must be positive" }
    }

    companion object {
        fun generate(): UserId = UserId(TsidGenerator.generate())
    }
}

// String Value Object - SingleValueObject<String> 구현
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

// 복합 Value Object - data class 사용
data class UserName(
    val firstName: String,
    val lastName: String,
) {
    init {
        require(firstName.isNotBlank()) { "First name cannot be blank" }
        require(lastName.isNotBlank()) { "Last name cannot be blank" }
    }

    val fullName: String get() = "$firstName $lastName"

    companion object {
        fun of(firstName: String, lastName: String) =
            UserName(firstName.trim(), lastName.trim())
    }
}
```

**참고**: `SingleValueObject<T>`는 `modules/core`에 정의된 인터페이스예요.

### Domain Event

```kotlin
interface DomainEvent {
    val eventId: Long
    val occurredAt: Instant
    val aggregateType: String
    val aggregateId: String
    val eventType: String
}

data class UserCreatedEvent(
    val userId: UserId,
    val email: Email,
    val name: UserName,
    override val eventId: Long = TsidGenerator.generate(),
    override val occurredAt: Instant = Instant.now(),
) : DomainEvent {
    override val aggregateType = "User"
    override val aggregateId = userId.value.toString()
    override val eventType = "com.template.user.user-created"
}
```

## Mapper Pattern

```kotlin
@Component
class UserMapper {
    // Domain → JPA Entity
    fun toEntity(domain: User): UserJpaEntity = UserJpaEntity(
        id = domain.id.value,
        email = domain.email.value,
        firstName = domain.name.firstName,
        lastName = domain.name.lastName,
        status = domain.status.name,
        lastLoginAt = domain.lastLoginAt,
        createdAt = domain.createdAt
    )

    // JPA Entity → Domain
    fun toDomain(entity: UserJpaEntity): User = User.reconstitute(
        id = UserId(entity.id),
        email = Email.of(entity.email),
        name = UserName.of(entity.firstName, entity.lastName),
        status = UserStatus.valueOf(entity.status),
        lastLoginAt = entity.lastLoginAt,
        createdAt = entity.createdAt
    )
}
```

## 디렉토리 구조 템플릿

```
modules/domains/{domain}/
├── domain/
│   ├── model/
│   │   └── {Domain}.kt          # Aggregate Root
│   ├── vo/
│   │   ├── {Domain}Id.kt        # ID Value Object
│   │   ├── {Domain}Status.kt    # Status Enum
│   │   └── *.kt                 # Other Value Objects
│   ├── event/
│   │   └── {Domain}Event.kt     # Domain Events
│   └── error/
│       └── {Domain}Error.kt     # Domain Errors (sealed interface)
│
├── application/
│   ├── port/
│   │   ├── input/
│   │   │   ├── command/         # Commands
│   │   │   ├── query/           # Queries
│   │   │   └── usecase/         # UseCase interfaces
│   │   └── output/
│   │       └── {Domain}RepositoryPort.kt
│   └── service/
│       └── {Domain}Services.kt  # UseCase implementations
│
└── adapter/
    └── output/
        └── persistence/
            ├── entity/
            │   └── {Domain}JpaEntity.kt
            ├── mapper/
            │   └── {Domain}Mapper.kt
            └── repository/
                ├── {Domain}JpaRepository.kt
                └── {Domain}RepositoryAdapter.kt
```

## 의존성 규칙

```kotlin
// ✅ 허용
Domain → (아무것도 아님, 순수 Kotlin)
Application → Domain
Adapter → Application, Domain
Infrastructure → Application, Domain

// ❌ 금지
Domain → Application
Domain → Adapter
Domain → Infrastructure
Application → Adapter (직접 참조)
```

## 핵심 금지 사항

| DO NOT | DO |
|--------|-----|
| Domain에 `@Service`, `@Entity` | 순수 Kotlin 유지 |
| `@ManyToOne`, `@OneToMany` | ID reference + 별도 쿼리 |
| `ResponseEntity<T>` 반환 | DTO 직접 반환 |
| `EnumType.ORDINAL` | `EnumType.STRING` |
| `UUID.randomUUID()` | `TsidGenerator.generate()` |
| throw Exception | Result 타입 반환 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `kotlin-patterns` | Kotlin 코딩 패턴 |
| `tdd-workflow` | TDD 워크플로우 |
| `/implement` | 코드 구현 |
| `/validate` | 아키텍처 검증 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
