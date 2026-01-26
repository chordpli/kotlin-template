# Architecture Rules

헥사고날 아키텍처 규칙이에요. 모든 코드 변경 시 반드시 준수해야 해요.

## 핵심 원칙

```
Domain (순수 Kotlin) ← Application (@Service) ← Adapter (Spring/JPA)
```

- Domain은 외부 의존성 없이 순수 Kotlin으로 작성
- Application은 UseCase 구현, Spring Service 허용
- Adapter는 외부 시스템과의 연결 담당

---

## ARCH-001: Domain Layer 순수성

Domain 레이어에서 Spring/JPA 어노테이션 사용 금지

```kotlin
// ❌ 금지
@Entity
class User(val id: UserId, val email: Email)

@Service
class UserDomainService

// ✅ 허용
class User(val id: UserId, val email: Email) : AbstractAggregateRoot<UserId>()

class UserDomainService  // 순수 Kotlin 클래스
```

**검증 위치**: `modules/domains/*/domain/`
**Hook 검증**: `hooks/ktlint-format.sh`

---

## ARCH-002: JPA Entity 관계 매핑 금지

Entity에서 `@OneToMany`, `@ManyToOne` 등 JPA 관계 매핑 대신 ID 참조 사용

```kotlin
// ❌ 금지 - JPA 관계 매핑
@Entity
class OrderJpaEntity(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    val user: UserJpaEntity
)

// ✅ 허용 - ID 참조
@Entity
class OrderJpaEntity(
    @Column(name = "user_id")
    val userId: Long  // ID로만 참조
)
```

**이유**:
- N+1 문제 방지
- 도메인 간 결합도 최소화
- 트랜잭션 경계 명확화

---

## ARCH-003: 의존성 방향

```
✅ 허용                    ❌ 금지
App → Domain → Core       Core → anything
App → Infrastructure      Domain → Adapter
Adapter → Domain          Application → Adapter (직접)
```

**검증**: `apps/service/src/test/.../ArchitectureTest.kt` (ArchUnit)

---

## ARCH-004: Port/Adapter 패턴

```kotlin
// Port (interface) - modules/core 또는 domain
interface UserRepositoryPort {
    fun findById(id: UserId): User?
    fun save(user: User): User
}

// Adapter (implementation) - adapter 레이어
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository
) : UserRepositoryPort {
    override fun findById(id: UserId): User? =
        jpaRepository.findById(id.value)?.toDomain()

    override fun save(user: User): User =
        jpaRepository.save(user.toJpaEntity()).toDomain()
}
```

---

## ARCH-005: Domain Event 발행

이벤트는 도메인 모델 내부에서 등록하고, Application 레이어에서 발행

```kotlin
// Domain Model
class User private constructor(
    override val id: UserId,
    val email: Email
) : AbstractAggregateRoot<UserId>() {

    companion object {
        fun create(id: UserId, email: Email): User {
            return User(id, email).apply {
                registerEvent(UserCreatedEvent(id, email))
            }
        }
    }
}

// Application Service
@Service
@Transactional
class CreateUserService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: DomainEventPublisher
) {
    fun execute(command: CreateUserCommand): Result<User, UserError> {
        val user = User.create(...)
        val saved = userRepository.save(user)
        eventPublisher.publishAll(saved.domainEvents())  // 이벤트 발행
        saved.clearDomainEvents()
        return Result.success(saved)
    }
}
```

---

## ARCH-006: ID 생성 규칙

UUID 대신 TSID 사용

```kotlin
// ❌ 금지
val id = UUID.randomUUID()

// ✅ 허용
val id = UserId(TsidGenerator.generate())
```

**이유**: 시간 정렬 가능, DB 인덱스 효율, 충돌 확률 최소화

---

## ARCH-007: 에러 처리

예외 던지기 대신 Result 타입 사용

```kotlin
// ❌ 금지
fun createUser(command: CreateUserCommand): User {
    if (userRepository.existsByEmail(command.email)) {
        throw DuplicateEmailException(command.email)
    }
    // ...
}

// ✅ 허용
fun createUser(command: CreateUserCommand): Result<User, UserError> {
    if (userRepository.existsByEmail(command.email)) {
        return Result.failure(UserError.EmailAlreadyExists(command.email))
    }
    // ...
    return Result.success(user)
}
```

---

## 검증 방법

### ArchUnit 테스트
```bash
./gradlew :apps:service:test --tests "*ArchitectureTest*"
```

### 수동 체크리스트
- [ ] Domain 레이어에 Spring 어노테이션 없음
- [ ] Domain 레이어에 JPA 어노테이션 없음
- [ ] Entity에 관계 매핑(@ManyToOne 등) 없음
- [ ] ID는 TSID로 생성
- [ ] 에러는 Result 타입으로 반환
