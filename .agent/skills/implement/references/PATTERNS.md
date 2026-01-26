# Code Patterns Reference

헥사고날 아키텍처 기반 코드 패턴 레퍼런스예요.

## Domain Model Pattern

### Entity (Aggregate Root)

```kotlin
// modules/domains/{domain}/domain/model/{Domain}.kt

class User private constructor(
    override val id: UserId,
    private var _email: Email,
    private var _name: String,
    private var _status: UserStatus,
    val createdAt: Instant,
    private var _updatedAt: Instant
) : AbstractAggregateRoot<UserId>() {

    // Public getters (불변 외부 인터페이스)
    val email: Email get() = _email
    val name: String get() = _name
    val status: UserStatus get() = _status
    val updatedAt: Instant get() = _updatedAt

    companion object {
        /**
         * 새 User 생성 (도메인 이벤트 발행)
         */
        fun create(
            id: UserId = UserId.generate(),
            email: Email,
            name: String
        ): User {
            val now = Instant.now()
            return User(
                id = id,
                _email = email,
                _name = name,
                _status = UserStatus.ACTIVE,
                createdAt = now,
                _updatedAt = now
            ).apply {
                registerEvent(UserCreatedEvent(id, email, name))
            }
        }

        /**
         * DB에서 복원 (이벤트 발행 안함)
         */
        fun reconstitute(
            id: UserId,
            email: Email,
            name: String,
            status: UserStatus,
            createdAt: Instant,
            updatedAt: Instant
        ): User = User(id, email, name, status, createdAt, updatedAt)
    }

    fun updateEmail(newEmail: Email): Result<User, UserError> {
        if (_status == UserStatus.INACTIVE) {
            return Result.failure(UserError.InactiveUser(id))
        }
        val oldEmail = _email
        _email = newEmail
        _updatedAt = Instant.now()
        registerEvent(UserEmailChangedEvent(id, oldEmail, newEmail))
        return Result.success(this)
    }

    fun deactivate(): Result<User, UserError> {
        _status = UserStatus.INACTIVE
        _updatedAt = Instant.now()
        registerEvent(UserDeactivatedEvent(id))
        return Result.success(this)
    }
}
```

### Value Object

```kotlin
// modules/domains/{domain}/domain/vo/{ValueObject}.kt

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
        require(value.contains("@")) { "Invalid email format" }
    }

    companion object {
        fun of(value: String): Email = Email(value.trim().lowercase())
    }
}
```

**참고**: `SingleValueObject<T>`는 `modules/core`에 정의된 인터페이스예요.

### Domain Event

```kotlin
// modules/domains/{domain}/domain/event/{Event}.kt

data class UserCreatedEvent(
    val userId: UserId,
    val email: Email,
    val name: String,
    override val occurredAt: Instant = Instant.now()
) : DomainEvent

data class UserEmailChangedEvent(
    val userId: UserId,
    val oldEmail: Email,
    val newEmail: Email,
    override val occurredAt: Instant = Instant.now()
) : DomainEvent
```

### Domain Error

```kotlin
// modules/domains/{domain}/domain/error/{Error}.kt

sealed interface UserError : DomainError {
    data class NotFound(val id: UserId) : UserError {
        override val message: String = "User not found: ${id.value}"
    }

    data class EmailAlreadyExists(val email: Email) : UserError {
        override val message: String = "Email already exists: ${email.value}"
    }

    data class InactiveUser(val id: UserId) : UserError {
        override val message: String = "User is inactive: ${id.value}"
    }
}
```

## Port Pattern

### Input Port (UseCase)

```kotlin
// modules/domains/{domain}/application/port/input/{UseCase}.kt

interface CreateUserUseCase {
    fun execute(command: CreateUserCommand): Result<User, UserError>
}

data class CreateUserCommand(
    val email: String,
    val name: String
)
```

### Output Port (Repository)

```kotlin
// modules/domains/{domain}/application/port/output/{Port}.kt

interface UserRepositoryPort {
    fun findById(id: UserId): User?
    fun findByEmail(email: Email): User?
    fun existsByEmail(email: Email): Boolean
    fun save(user: User): User
    fun delete(user: User)
}
```

## Application Service Pattern

```kotlin
// modules/domains/{domain}/application/service/{Service}.kt

@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: DomainEventPublisher
) : CreateUserUseCase {

    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        val email = Email(command.email)

        // 중복 검사
        if (userRepository.existsByEmail(email)) {
            return Result.failure(UserError.EmailAlreadyExists(email))
        }

        // 도메인 객체 생성
        val user = User.create(
            id = UserId.generate(),
            email = email,
            name = command.name
        )

        // 저장
        val saved = userRepository.save(user)

        // 이벤트 발행
        eventPublisher.publishAll(saved.domainEvents())
        saved.clearDomainEvents()

        return Result.success(saved)
    }
}
```

## Adapter Pattern

### JPA Entity

```kotlin
// modules/domains/{domain}/adapter/output/persistence/{Entity}JpaEntity.kt

@Entity
@Table(name = "users")
class UserJpaEntity(
    @Id
    @Column(name = "id")
    val id: Long,

    @Column(name = "email", nullable = false, unique = true)
    var email: String,

    @Column(name = "name", nullable = false)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: UserStatus,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant,

    @Column(name = "deleted_at")
    var deletedAt: Instant? = null
) {
    fun toDomain(): User = User.reconstitute(
        id = UserId(id),
        email = Email(email),
        name = name,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun from(user: User): UserJpaEntity = UserJpaEntity(
            id = user.id.value,
            email = user.email.value,
            name = user.name,
            status = user.status,
            createdAt = user.createdAt,
            updatedAt = user.updatedAt
        )
    }
}
```

### JPA Repository

```kotlin
// modules/domains/{domain}/adapter/output/persistence/{Entity}JpaRepository.kt

interface UserJpaRepository : JpaRepository<UserJpaEntity, Long> {

    @Query("SELECT u FROM UserJpaEntity u WHERE u.email = :email AND u.deletedAt IS NULL")
    fun findByEmail(@Param("email") email: String): UserJpaEntity?

    @Query("SELECT COUNT(u) > 0 FROM UserJpaEntity u WHERE u.email = :email AND u.deletedAt IS NULL")
    fun existsByEmail(@Param("email") email: String): Boolean

    @Query("SELECT u FROM UserJpaEntity u WHERE u.id = :id AND u.deletedAt IS NULL")
    fun findByIdAndNotDeleted(@Param("id") id: Long): UserJpaEntity?
}
```

### Repository Adapter

```kotlin
// modules/domains/{domain}/adapter/output/persistence/{Entity}RepositoryAdapter.kt

@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository
) : UserRepositoryPort {

    override fun findById(id: UserId): User? =
        jpaRepository.findByIdAndNotDeleted(id.value)?.toDomain()

    override fun findByEmail(email: Email): User? =
        jpaRepository.findByEmail(email.value)?.toDomain()

    override fun existsByEmail(email: Email): Boolean =
        jpaRepository.existsByEmail(email.value)

    override fun save(user: User): User {
        val entity = jpaRepository.findById(user.id.value).orElse(null)
        return if (entity != null) {
            // Update existing
            entity.email = user.email.value
            entity.name = user.name
            entity.status = user.status
            entity.updatedAt = user.updatedAt
            jpaRepository.save(entity).toDomain()
        } else {
            // Insert new
            jpaRepository.save(UserJpaEntity.from(user)).toDomain()
        }
    }

    override fun delete(user: User) {
        jpaRepository.findById(user.id.value).ifPresent { entity ->
            entity.deletedAt = Instant.now()
            jpaRepository.save(entity)
        }
    }
}
```

## Controller Pattern (Input Adapter)

```kotlin
// apps/service/src/main/kotlin/.../controller/{Controller}.kt

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val createUserUseCase: CreateUserUseCase,
    private val getUserUseCase: GetUserUseCase
) {

    @PostMapping
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest
    ): ResponseEntity<UserResponse> {
        val command = CreateUserCommand(
            email = request.email,
            name = request.name
        )

        return createUserUseCase.execute(command)
            .fold(
                onSuccess = { user ->
                    ResponseEntity.status(HttpStatus.CREATED)
                        .body(UserResponse.from(user))
                },
                onFailure = { error ->
                    throw error.toProblemDetailException()
                }
            )
    }

    @GetMapping("/{id}")
    fun getUser(@PathVariable id: Long): ResponseEntity<UserResponse> {
        val query = GetUserQuery(UserId(id))

        return getUserUseCase.execute(query)
            .fold(
                onSuccess = { user ->
                    ResponseEntity.ok(UserResponse.from(user))
                },
                onFailure = { error ->
                    throw error.toProblemDetailException()
                }
            )
    }
}
```

### Request/Response DTO

```kotlin
// apps/service/src/main/kotlin/.../dto/{Request|Response}.kt

data class CreateUserRequest(
    @field:NotBlank(message = "이메일은 필수예요")
    @field:Email(message = "올바른 이메일 형식이 아니에요")
    val email: String,

    @field:NotBlank(message = "이름은 필수예요")
    @field:Size(min = 2, max = 50, message = "이름은 2~50자여야 해요")
    val name: String
)

data class UserResponse(
    val id: Long,
    val email: String,
    val name: String,
    val status: String,
    val createdAt: Instant
) {
    companion object {
        fun from(user: User): UserResponse = UserResponse(
            id = user.id.value,
            email = user.email.value,
            name = user.name,
            status = user.status.name,
            createdAt = user.createdAt
        )
    }
}
```

## Error Handling Pattern

```kotlin
// modules/common/src/main/kotlin/.../exception/ErrorExtensions.kt

fun DomainError.toProblemDetailException(): ProblemDetailException {
    val (status, type) = when (this) {
        is UserError.NotFound -> HttpStatus.NOT_FOUND to "user-not-found"
        is UserError.EmailAlreadyExists -> HttpStatus.CONFLICT to "email-already-exists"
        is UserError.InactiveUser -> HttpStatus.BAD_REQUEST to "inactive-user"
        else -> HttpStatus.INTERNAL_SERVER_ERROR to "internal-error"
    }

    return ProblemDetailException(
        status = status,
        type = type,
        title = this::class.simpleName ?: "Error",
        detail = this.message
    )
}
```

## ID 참조 패턴 (JPA 관계 매핑 대신)

```kotlin
// ❌ 금지 - JPA 관계 매핑
@Entity
class OrderJpaEntity(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    val user: UserJpaEntity  // 직접 참조
)

// ✅ 허용 - ID 참조
@Entity
class OrderJpaEntity(
    @Column(name = "user_id", nullable = false)
    val userId: Long  // ID로만 참조
)

// 조회 시: 별도 쿼리로 조회
class OrderService(
    private val orderRepository: OrderRepositoryPort,
    private val userRepository: UserRepositoryPort
) {
    fun getOrderWithUser(orderId: OrderId): OrderWithUserResponse {
        val order = orderRepository.findById(orderId)
            ?: throw OrderNotFoundException(orderId)

        val user = userRepository.findById(order.userId)
            ?: throw UserNotFoundException(order.userId)

        return OrderWithUserResponse(order, user)
    }
}
```

## 참고 구현

실제 구현 예시는 `modules/domains/user/`를 참고해요.
