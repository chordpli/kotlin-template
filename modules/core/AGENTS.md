# Core Module - AGENTS.md

Hexagonal Architecture의 추상화 계층이에요. **모든 도메인 모듈이 의존**하는 기반 인터페이스와 베이스 클래스를 제공해요.

> **중요**: 이 모듈은 **Spring/JPA 의존성이 절대 없어야 해요**. 순수 Kotlin만 사용하세요!

## 이 모듈이 하는 일

```yaml
Module:
  Name: Core
  Type: Foundation Module
  Package: com.template.core
  Spring Allowed: ❌ NEVER

Provides:
  Domain Layer:
    - AggregateRoot, Entity, ValueObject 인터페이스
    - DomainEvent, CloudEvents 변환
    - EventUpcaster (이벤트 버전 마이그레이션)

  Application Layer:
    - UseCase, QueryUseCase 인터페이스
    - Command, Query 마커
    - Repository Port 인터페이스
    - EventPublisher Port
    - AbstractCommandService 베이스

  Query Layer:
    - ReadModel 인터페이스 (CQRS)

  Saga Layer:
    - Saga, SagaStep 추상화
```

## 디렉토리 구조

```
modules/core/
└── src/main/kotlin/com/template/core/
    ├── domain/
    │   ├── model/
    │   │   ├── AggregateRoot.kt       # Aggregate 인터페이스 + 구현
    │   │   ├── Entity.kt              # 엔티티 마커
    │   │   ├── ValueObject.kt         # VO 마커
    │   │   └── SingleValueObject.kt   # 단일 값 VO (@JvmInline용)
    │   └── event/
    │       ├── DomainEvent.kt         # 이벤트 인터페이스
    │       ├── AbstractDomainEvent.kt # 기본 구현
    │       ├── CloudEventEnvelope.kt  # CloudEvents 직렬화
    │       └── EventUpcaster.kt       # 버전 마이그레이션
    │
    ├── application/
    │   ├── port/
    │   │   ├── input/
    │   │   │   ├── Command.kt         # 명령 마커
    │   │   │   ├── Query.kt           # 쿼리 마커
    │   │   │   ├── UseCase.kt         # 명령 유스케이스
    │   │   │   └── QueryUseCase.kt    # 쿼리 유스케이스
    │   │   └── output/
    │   │       ├── Repository.kt      # 저장소 포트
    │   │       ├── ReadRepository.kt  # 읽기 전용 포트
    │   │       └── EventPublisher.kt  # 이벤트 발행 포트
    │   ├── service/
    │   │   └── AbstractCommandService.kt  # 서비스 베이스
    │   ├── query/
    │   │   └── ReadModel.kt           # CQRS 읽기 모델
    │   └── saga/
    │       ├── Saga.kt                # 사가 인터페이스
    │       ├── SagaStep.kt            # 사가 스텝
    │       └── ...
    │
    └── (Spring 의존성 없음!)
```

## 주요 파일들과 특징

### AggregateRoot.kt

DDD의 Aggregate Root 패턴을 구현해요.

```kotlin
interface AggregateRoot<ID> : Entity<ID> {
    fun domainEvents(): List<DomainEvent>
    fun clearDomainEvents()
}

abstract class AbstractAggregateRoot<ID> : AggregateRoot<ID> {
    @Transient  // JPA 영속화 방지!
    private val _domainEvents = mutableListOf<DomainEvent>()

    override fun domainEvents(): List<DomainEvent> = _domainEvents.toList()

    override fun clearDomainEvents() {
        _domainEvents.clear()
    }

    protected fun registerEvent(event: DomainEvent) {
        _domainEvents.add(event)
    }
}
```

**핵심 포인트**:
- `@Transient`로 이벤트 컬렉션의 JPA 영속화 방지
- `registerEvent()`는 protected - 자식 클래스만 호출 가능
- `toList()`로 불변 복사본 반환

### DomainEvent.kt

CloudEvents 1.0 스펙을 따르는 도메인 이벤트예요.

```kotlin
interface DomainEvent {
    val eventId: Long           // TSID
    val occurredAt: Instant     // UTC
    val aggregateType: String   // "User", "Order" 등
    val aggregateId: String
    val version: Int            // 스키마 버전 (기본값 1)
    val correlationId: Long?    // 분산 추적용
    val causationId: Long?      // 이벤트 체인 추적용

    // 계산 프로퍼티
    val eventType: String
        get() = "com.template.${aggregateType.lowercase()}.${toKebabCase(this::class.simpleName!!)}"

    fun toCloudEvent(data: Any?): CloudEvent
}
```

**이벤트 타입 형식**: `com.template.user.user-created`

### UseCase.kt

명령과 쿼리를 분리하는 CQRS 패턴이에요.

```kotlin
// 상태를 변경하는 명령
interface UseCase<in C : Command, out R> {
    fun execute(command: C): R
}

// 읽기 전용 쿼리
interface QueryUseCase<in Q : Query, out R> {
    fun execute(query: Q): R
}

// 비동기 버전
interface SuspendingUseCase<in C : Command, out R> {
    suspend fun execute(command: C): R
}
```

**Command vs Query**:
- Command: 상태 변경, 사이드 이펙트 있음
- Query: 읽기 전용, 사이드 이펙트 없음

### Repository.kt

Aggregate 저장소 포트예요.

```kotlin
interface Repository<T : AggregateRoot<ID>, ID> {
    fun save(aggregate: T): T
    fun findById(id: ID): T?
    fun existsById(id: ID): Boolean
    fun deleteById(id: ID)
    fun findAll(): List<T>
}

// 확장 버전
interface ExtendedRepository<T, ID> : Repository<T, ID> {
    fun count(): Long
    fun deleteAll()
    fun saveAll(aggregates: List<T>): List<T>
}

// 커서 페이징 지원
interface CursorPagingRepository<T, ID> : ExtendedRepository<T, ID> {
    fun findAllWithCursor(request: CursorRequest): CursorPage<T>
}
```

### AbstractCommandService.kt

상태 변경 서비스의 공통 로직이에요.

```kotlin
abstract class AbstractCommandService<T : AggregateRoot<ID>, ID>(
    protected val repository: Repository<T, ID>,
    protected val eventPublisher: EventPublisher,
) {
    /**
     * Aggregate 저장 후 이벤트 발행
     * 트랜잭션 내에서 호출해야 함!
     */
    protected fun saveAndPublishEvents(aggregate: T): T {
        val saved = repository.save(aggregate)
        publishAndClearEvents(saved)
        return saved
    }

    protected fun publishAndClearEvents(aggregate: T) {
        eventPublisher.publishAll(aggregate.domainEvents())
        aggregate.clearDomainEvents()
    }
}
```

**사용법**:
```kotlin
@Service
@Transactional
class CreateUserService(...) : AbstractCommandService<User, UserId>(...) {
    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        val user = User.create(...)
        return Result.success(saveAndPublishEvents(user))
    }
}
```

## 코딩 패턴과 주의사항

### DO (반드시 따라야 할 패턴)

| 패턴 | 설명 |
|------|------|
| 순수 Kotlin 유지 | Spring/JPA import 절대 금지 |
| 인터페이스 우선 | 구현체는 다른 모듈에서 |
| 제네릭 타입 활용 | `Repository<T : AggregateRoot<ID>, ID>` |
| 기본값 제공 | `version: Int = 1` 처럼 |

### DON'T (절대 하지 말아야 할 것)

| 안티패턴 | 문제점 |
|----------|--------|
| `@Component`, `@Service` 등 | Spring 의존성 발생 |
| `import jakarta.persistence.*` | JPA 의존성 발생 |
| 구체적인 구현 클래스 | 다른 모듈의 책임 |
| 외부 라이브러리 직접 의존 | 최소 의존성 유지 |

## Dependencies

```kotlin
// build.gradle.kts
dependencies {
    implementation(project(":modules:common"))  // TSID, Result만

    // CloudEvents만 허용 (경량 라이브러리)
    implementation(libs.cloudevents.core)

    // 테스트
    testImplementation(libs.bundles.testing.unit)
}
```

**허용되는 의존성**:
- `modules:common` (TSID, Result)
- `cloudevents-core` (이벤트 표준)
- Kotlin stdlib

**금지되는 의존성**:
- Spring Framework 전체
- JPA/Hibernate
- 데이터베이스 드라이버

## Testing Guidelines

```kotlin
// 순수 단위 테스트 - 프레임워크 불필요!
class AbstractAggregateRootTest {
    @Test
    fun `이벤트 등록 후 조회 가능해야 함`() {
        val aggregate = TestAggregate()
        aggregate.doSomething()

        assertThat(aggregate.domainEvents()).hasSize(1)
    }

    @Test
    fun `clearDomainEvents 후 빈 리스트 반환해야 함`() {
        val aggregate = TestAggregate()
        aggregate.doSomething()
        aggregate.clearDomainEvents()

        assertThat(aggregate.domainEvents()).isEmpty()
    }
}

// 테스트용 구현체
private class TestAggregate : AbstractAggregateRoot<Long>() {
    override val id: Long = 1L

    fun doSomething() {
        registerEvent(TestEvent())
    }
}
```

## 주의해야 할 점들

| 문제 | 원인 | 해결 |
|------|------|------|
| 빌드 실패 (Spring 클래스 없음) | Spring 의존성 사용 시도 | 인터페이스만 정의, 구현은 infrastructure에 |
| @Transient 누락 | 이벤트 리스트 영속화 | AbstractAggregateRoot 사용 필수 |
| 이벤트 타입 충돌 | 수동 eventType 지정 | 자동 생성 로직 사용 |

## AI 어시스턴트를 위한 교훈

### 교훈 1: Spring 의존성 실수

**문제 상황**:
- `AbstractCommandService`에 `@Transactional` 넣으려다가 Spring 의존성 추가됨
- 결과: core 모듈이 Spring에 의존하게 되어 아키텍처 위반

**올바른 접근**:
```kotlin
// ❌ core 모듈에서
@Service  // Spring!
@Transactional  // Spring!
abstract class AbstractCommandService { ... }

// ✅ core 모듈에서 (순수 Kotlin)
abstract class AbstractCommandService(
    protected val repository: Repository<T, ID>,
    protected val eventPublisher: EventPublisher,
) { ... }

// ✅ 도메인 모듈의 서비스에서
@Service
@Transactional
class CreateUserService : AbstractCommandService<User, UserId>(...) { ... }
```

**기억해야 할 원칙**:
- core 모듈은 "무엇을 해야 하는지"만 정의
- "어떻게 하는지"는 다른 모듈의 책임

### 교훈 2: 이벤트 리스트 영속화 버그

**문제 상황**:
- Aggregate의 이벤트 리스트가 DB에 저장되려고 시도됨
- JPA가 `_domainEvents` 필드를 영속화하려다 에러

**올바른 접근**:
```kotlin
// ❌ @Transient 누락
private val _domainEvents = mutableListOf<DomainEvent>()

// ✅ @Transient로 영속화 제외
@Transient
private val _domainEvents = mutableListOf<DomainEvent>()
```

## 변경 히스토리

| 날짜 | 변경 내용 | 영향 |
|------|----------|------|
| 2025-01-18 | AGENTS.md 초기 작성 | 문서화 |

## 관련 문서

- [Root AGENTS.md](../../agents.md) - 전체 프로젝트 가이드
- [modules/common/AGENTS.md](../common/AGENTS.md) - 공통 유틸리티
- [modules/domains/user/AGENTS.md](../domains/user/AGENTS.md) - 참조 구현
