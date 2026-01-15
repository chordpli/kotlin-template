# 6. 아키텍처 패턴 (Architecture Patterns)

본 문서는 프로젝트에서 사용하는 핵심 아키텍처 패턴들을 설명합니다.

## 6.1 Domain Events (CloudEvents 1.0)

### 개요
도메인 이벤트는 비즈니스적으로 의미 있는 상태 변경을 나타냅니다.
[CloudEvents 1.0](https://cloudevents.io/) 표준을 따르며, 이벤트 기반 아키텍처(EDA)의 핵심 구성요소입니다.

### 구현 위치
`modules/core/src/main/kotlin/com/template/core/domain/event/`

### 필수 속성 (CloudEvents 1.0)
| 속성 | 타입 | 설명 |
| :--- | :--- | :--- |
| `id` | String | 이벤트 고유 식별자 (TSID) |
| `source` | URI | 이벤트 발생 컨텍스트 |
| `specversion` | String | CloudEvents 스펙 버전 ("1.0") |
| `type` | String | 이벤트 타입 |

### 확장 속성 (프로젝트 전용)
| 속성 | 설명 |
| :--- | :--- |
| `eventversion` | 이벤트 스키마 버전 (하위 호환성) |
| `correlationid` | 분산 트레이싱 상관관계 ID |
| `causationid` | 이벤트 인과관계 ID |

### 인터페이스
```kotlin
interface DomainEvent {
    val eventId: Long           // TSID
    val occurredAt: Instant     // UTC 시간
    val aggregateType: String   // Aggregate 타입
    val aggregateId: String     // Aggregate ID
    val version: Int            // 스키마 버전 (기본값: 1)
    val correlationId: Long?    // 분산 트레이싱용
    val causationId: Long?      // 인과관계 추적용

    // CloudEvents 형식 변환
    fun toCloudEvent(data: Any? = null): CloudEvent
}
```

### 사용 예시
```kotlin
// 이벤트 정의
data class UserCreatedEvent(
    override val aggregateId: String,
    override val eventId: Long = TsidGenerator.nextId(),
    override val occurredAt: Instant = Instant.now(),
    val email: String,
    val name: String
) : AbstractDomainEvent() {
    override val aggregateType = "User"
}

// CloudEvents 형식으로 변환
val cloudEvent = event.toCloudEvent(mapOf("email" to email, "name" to name))
// type: "com.template.user.user-created"
// source: "/api/v1/users/{userId}"
```

### 이벤트 버전 관리
스키마 변경 시 하위 호환성을 위해 `version` 속성을 사용합니다.

```kotlin
data class UserCreatedEventV2(
    override val aggregateId: String,
    override val version: Int = 2,  // 스키마 버전 증가
    // ... 새로운 필드 추가
    val phoneNumber: String? = null  // Optional 필드는 버전 증가 불필요
) : AbstractDomainEvent()
```

## 6.2 Saga Pattern

### 개요
분산 트랜잭션을 관리하기 위한 패턴입니다.
각 서비스의 로컬 트랜잭션을 순차 실행하고, 실패 시 보상 트랜잭션(Compensation)을 역순으로 실행합니다.

### 구현 위치
`modules/core/src/main/kotlin/com/template/core/application/saga/`

### Orchestration vs Choreography
본 프로젝트는 **Orchestration** 방식을 사용합니다.
- **Orchestration**: 중앙 조율자(Saga 클래스)가 전체 흐름을 관리
- **Choreography**: 각 서비스가 이벤트를 통해 다음 단계를 트리거

### 주요 기능
- ✅ 순차 실행 및 역순 보상
- ✅ 재시도 (Retry) 지원
- ✅ 지수 백오프 (Exponential Backoff)
- ✅ 타임아웃 처리
- ✅ 보상 실패 시 부분 보상 결과 반환

### 사용 예시
```kotlin
// Saga 컨텍스트 정의
class OrderContext(
    val items: List<OrderItem>,
    val amount: Money
) : SagaContext() {
    var orderId: Long? = null
    var paymentId: Long? = null
}

// Saga 정의
class OrderSaga(
    private val orderService: OrderService,
    private val inventoryService: InventoryService,
    private val paymentService: PaymentService
) : Saga<OrderContext>("order-saga") {

    init {
        // Step 1: 주문 생성
        step(
            name = "createOrder",
            execute = { ctx ->
                orderService.create(ctx.items).also { ctx.orderId = it }
            },
            compensate = { ctx, _ ->
                ctx.orderId?.let { orderService.cancel(it) }
            }
        )

        // Step 2: 재고 예약
        step(
            name = "reserveInventory",
            execute = { ctx ->
                inventoryService.reserve(ctx.orderId!!, ctx.items)
            },
            compensate = { ctx, _ ->
                ctx.orderId?.let { inventoryService.release(it) }
            },
            retryable = true,        // 재시도 활성화
            maxRetries = 3,          // 최대 3회 재시도
            retryDelayMs = 1000      // 1초 후 재시도 시작
        )

        // Step 3: 결제 처리
        step(
            name = "processPayment",
            execute = { ctx ->
                paymentService.charge(ctx.orderId!!, ctx.amount)
                    .also { ctx.paymentId = it }
            },
            compensate = { ctx, paymentId ->
                paymentId?.let { paymentService.refund(it) }
            },
            timeoutMs = 30_000       // 30초 타임아웃
        )
    }
}

// 실행
val result = orderSaga.execute(OrderContext(items, amount))

when (result) {
    is SagaResult.Success -> {
        // 모든 단계 성공
        log.info("Order completed: ${result.context.orderId}")
    }
    is SagaResult.Failed -> {
        // 실패 후 보상 완료
        log.error("Order failed at ${result.failedStep}: ${result.error}")
    }
    is SagaResult.CompensationFailed -> {
        // 보상 중 일부 실패 - 수동 개입 필요
        log.error("Compensation failed: ${result.compensationErrors}")
    }
}
```

### 재시도 전략
```kotlin
step(
    name = "callExternalApi",
    execute = { ... },
    compensate = { ... },
    retryable = true,
    maxRetries = 3,          // 최대 재시도 횟수
    retryDelayMs = 1000,     // 초기 대기 시간 (ms)
    maxRetryDelayMs = 30000  // 최대 대기 시간 (ms)
)
```

**지수 백오프 공식**: `min(maxDelay, baseDelay * 2^attempt) + jitter(0-10%)`

## 6.3 Outbox Pattern

### 개요
이벤트 발행의 신뢰성을 보장하는 패턴입니다.
도메인 상태 변경과 이벤트를 **단일 트랜잭션**으로 저장하고, 별도 프로세스가 이벤트를 발행합니다.

### 구현 위치
`modules/infrastructure/src/main/kotlin/com/template/infrastructure/outbox/`

### 동작 흐름
```
1. [도메인 변경 + Outbox 저장] ─── 단일 트랜잭션
2. [Outbox Relay] ─── 별도 프로세스
   ├── Outbox 테이블 조회 (미발행 이벤트)
   ├── Kafka 발행
   └── 발행 완료 마킹
```

### 왜 필요한가?
**문제 상황**: 도메인 저장 후 Kafka 발행 실패 시 불일치 발생
```kotlin
// ❌ 위험한 패턴
@Transactional
fun createOrder(command: CreateOrderCommand) {
    orderRepository.save(order)      // DB 커밋
    kafkaTemplate.send(event)        // 실패 시 → 불일치!
}
```

**해결책**: Outbox 패턴
```kotlin
// ✅ 안전한 패턴
@Transactional
fun createOrder(command: CreateOrderCommand) {
    orderRepository.save(order)
    outboxRepository.save(OutboxEvent(event))  // 같은 트랜잭션
}

// 별도 스케줄러가 Outbox → Kafka 발행
```

### Outbox 테이블 스키마
```sql
CREATE TABLE outbox_events (
    id              BIGINT PRIMARY KEY,
    aggregate_type  VARCHAR(255) NOT NULL,
    aggregate_id    VARCHAR(255) NOT NULL,
    event_type      VARCHAR(255) NOT NULL,
    payload         JSONB NOT NULL,
    created_at      TIMESTAMP NOT NULL,
    published_at    TIMESTAMP NULL,
    retry_count     INT DEFAULT 0,
    last_error      TEXT NULL
);
```

## 6.4 CQRS (Command Query Responsibility Segregation)

### 개요
명령(Command)과 조회(Query)의 책임을 분리하는 패턴입니다.
복잡한 도메인에서 읽기/쓰기 모델을 최적화할 수 있습니다.

### 구현 방식

#### 단순 CQRS (코드 레벨 분리)
```kotlin
// Command: 상태 변경
interface CreateUserUseCase {
    fun execute(command: CreateUserCommand): UserId
}

// Query: 조회 전용
interface GetUserUseCase {
    fun execute(userId: UserId): UserDto?
}
interface ListUsersUseCase {
    fun execute(query: ListUsersQuery): CursorPage<UserDto>
}
```

#### 고급 CQRS (저장소 분리)
```
[Command Side]              [Query Side]
┌─────────────┐            ┌─────────────┐
│ PostgreSQL  │ ─Events─►  │ Elasticsearch │
│ (원본 데이터) │            │ (조회 최적화)   │
└─────────────┘            └─────────────┘
```

### Use Case 분리 패턴
```kotlin
// Command Use Case
class CreateUserService(
    private val userRepository: UserRepository,
    private val eventPublisher: DomainEventPublisher
) : CreateUserUseCase {
    @Transactional
    override fun execute(command: CreateUserCommand): UserId {
        val user = User.create(command.email, command.name)
        userRepository.save(user)
        eventPublisher.publish(user.domainEvents)
        return user.id
    }
}

// Query Use Case
class GetUserService(
    private val userReadRepository: UserReadRepository
) : GetUserUseCase {
    @Transactional(readOnly = true)
    override fun execute(userId: UserId): UserDto? {
        return userReadRepository.findById(userId)
    }
}
```

## 6.5 Aggregate Root Pattern

### 개요
도메인 모델의 일관성 경계를 정의합니다.
외부에서는 Aggregate Root를 통해서만 내부 엔티티에 접근합니다.

### 구현 위치
`modules/core/src/main/kotlin/com/template/core/domain/model/`

### 특징
- **일관성 경계**: 트랜잭션 범위와 일치
- **이벤트 발행**: 도메인 이벤트 수집 및 발행
- **불변식 보호**: 비즈니스 규칙 캡슐화

### 사용 예시
```kotlin
abstract class AggregateRoot<ID : Any>(
    id: ID
) : Entity<ID>(id) {

    private val _domainEvents = mutableListOf<DomainEvent>()
    val domainEvents: List<DomainEvent> get() = _domainEvents.toList()

    protected fun registerEvent(event: DomainEvent) {
        _domainEvents.add(event)
    }

    fun clearDomainEvents() {
        _domainEvents.clear()
    }
}

// 도메인 모델
class User private constructor(
    id: UserId,
    private var email: Email,
    private var name: UserName,
    private var status: UserStatus
) : AggregateRoot<UserId>(id) {

    companion object {
        fun create(email: String, name: String): User {
            val user = User(
                id = UserId.generate(),
                email = Email(email),
                name = UserName(name),
                status = UserStatus.ACTIVE
            )
            user.registerEvent(UserCreatedEvent(user.id.value.toString(), email, name))
            return user
        }
    }

    fun deactivate() {
        require(status == UserStatus.ACTIVE) { "User is not active" }
        status = UserStatus.INACTIVE
        registerEvent(UserDeactivatedEvent(id.value.toString()))
    }
}
```

## 6.6 Result 타입 패턴

### 개요
예외 대신 명시적인 성공/실패 결과를 반환하는 패턴입니다.
비즈니스 에러와 시스템 에러를 구분하여 처리할 수 있습니다.

### 구현 위치
`modules/common/src/main/kotlin/com/template/common/result/`

### 사용 예시
```kotlin
sealed class Result<out T, out E> {
    data class Success<T>(val value: T) : Result<T, Nothing>()
    data class Failure<E>(val error: E) : Result<Nothing, E>()

    fun isSuccess(): Boolean = this is Success
    fun isFailure(): Boolean = this is Failure

    fun <R> map(transform: (T) -> R): Result<R, E> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    fun <R> flatMap(transform: (T) -> Result<R, E>): Result<R, E> = when (this) {
        is Success -> transform(value)
        is Failure -> this
    }
}

// 사용 예시
fun createUser(command: CreateUserCommand): Result<UserId, UserError> {
    if (userRepository.existsByEmail(command.email)) {
        return Result.Failure(UserError.EMAIL_ALREADY_EXISTS)
    }

    val user = User.create(command.email, command.name)
    userRepository.save(user)
    return Result.Success(user.id)
}

// 호출자
when (val result = createUser(command)) {
    is Result.Success -> ResponseEntity.ok(result.value)
    is Result.Failure -> when (result.error) {
        UserError.EMAIL_ALREADY_EXISTS -> ResponseEntity.badRequest().build()
    }
}
```

## 6.7 Event Sourcing Pattern

### 개요
상태 변경을 이벤트 시퀀스로 저장하는 패턴입니다.
현재 상태를 재구성하려면 이벤트를 순차적으로 리플레이합니다.

### 구현 위치
`modules/core/src/main/kotlin/com/template/core/application/port/output/`

### Event Store 인터페이스
```kotlin
interface EventStore<T : AggregateRoot<ID>, ID : Any> {
    // 이벤트 저장
    fun append(aggregateId: ID, events: List<DomainEvent>, expectedVersion: Long): Long

    // 이벤트 조회
    fun getEvents(aggregateId: ID, afterVersion: Long = 0): List<EventEnvelope>

    // 애그리게이트 재구성
    fun load(aggregateId: ID, rehydrate: (List<DomainEvent>) -> T): T?
}

// 이벤트 메타데이터 포함 래퍼
data class EventEnvelope(
    val eventId: Long,
    val aggregateId: String,
    val aggregateType: String,
    val eventType: String,
    val eventData: DomainEvent,
    val version: Long,
    val occurredAt: Instant,
    val correlationId: Long? = null,
    val causationId: Long? = null,
)
```

### Snapshot Store 인터페이스
대규모 이벤트 스트림의 성능 최적화를 위한 스냅샷 저장소입니다.

```kotlin
interface SnapshotStore<T : AggregateRoot<ID>, ID : Any> {
    fun save(aggregateId: ID, aggregate: T, version: Long)
    fun load(aggregateId: ID): Snapshot<T>?
    fun deleteOlderThan(aggregateId: ID, version: Long)
}

data class Snapshot<T>(
    val aggregate: T,
    val version: Long,
    val takenAt: Instant,
)

// 스냅샷 전략
interface SnapshotStrategy {
    fun shouldTakeSnapshot(eventCount: Long, lastSnapshotVersion: Long): Boolean

    companion object {
        fun everyNEvents(n: Int): SnapshotStrategy = object : SnapshotStrategy {
            override fun shouldTakeSnapshot(eventCount: Long, lastSnapshotVersion: Long) =
                eventCount - lastSnapshotVersion >= n
        }
    }
}
```

### 사용 예시
```kotlin
// Event Store 사용
class OrderEventSourcedRepository(
    private val eventStore: EventStore<Order, OrderId>,
    private val snapshotStore: SnapshotStore<Order, OrderId>,
    private val snapshotStrategy: SnapshotStrategy = SnapshotStrategy.everyNEvents(100)
) : OrderRepository {

    override fun save(order: Order) {
        val events = order.domainEvents()
        val newVersion = eventStore.append(order.id, events, order.version)

        if (snapshotStrategy.shouldTakeSnapshot(newVersion, order.lastSnapshotVersion)) {
            snapshotStore.save(order.id, order, newVersion)
        }
    }

    override fun findById(id: OrderId): Order? {
        // 1. 스냅샷 로드 시도
        val snapshot = snapshotStore.load(id)
        val baseVersion = snapshot?.version ?: 0

        // 2. 스냅샷 이후 이벤트 로드
        val events = eventStore.getEvents(id, afterVersion = baseVersion)

        // 3. 이벤트 리플레이로 현재 상태 재구성
        return snapshot?.aggregate?.apply(events)
            ?: Order.rehydrate(events.map { it.eventData })
    }
}
```

### 주의사항
- **낙관적 잠금**: `expectedVersion`으로 동시성 충돌 감지
- **이벤트 불변성**: 저장된 이벤트는 절대 수정/삭제하지 않음
- **스냅샷 주기**: 이벤트 수에 따라 스냅샷 주기 조정

## 6.8 Kafka Consumer Pattern

### 개요
Kafka에서 CloudEvents 형식의 도메인 이벤트를 소비하는 표준 패턴입니다.
멱등성 처리, 에러 핸들링, 이벤트 라우팅을 제공합니다.

### 구현 위치
`modules/infrastructure-kafka/src/main/kotlin/com/template/infrastructure/kafka/consumer/`

### DomainEventConsumer (단일 이벤트 타입)
```kotlin
@Component
class UserCreatedEventConsumer(
    private val notificationService: NotificationService
) : DomainEventConsumer<UserCreatedEvent>() {

    override val eventType = "com.template.user.user-created"

    override suspend fun handleEvent(event: UserCreatedEvent, metadata: EventMetadata) {
        notificationService.sendWelcomeEmail(event.email)
    }

    override suspend fun onFailure(event: UserCreatedEvent?, metadata: EventMetadata, exception: Throwable) {
        // 실패 시 알림 발송
        alertService.sendAlert("User event processing failed: ${metadata.eventId}")
    }
}
```

### MultiEventConsumer (여러 이벤트 타입)
```kotlin
@Component
class UserEventConsumer : MultiEventConsumer() {

    override val eventTypes = setOf(
        "com.template.user.user-created",
        "com.template.user.user-updated",
        "com.template.user.user-deleted"
    )

    override val consumerGroup = "user-events-consumer"

    override suspend fun handleEvent(event: DomainEvent, metadata: EventMetadata) {
        when (event) {
            is UserCreatedEvent -> handleCreated(event)
            is UserUpdatedEvent -> handleUpdated(event)
            is UserDeletedEvent -> handleDeleted(event)
        }
    }
}
```

### IdempotentDomainEventConsumer (멱등성 지원)
```kotlin
@Component
class PaymentEventConsumer(
    idempotencyStore: IdempotencyStore
) : IdempotentDomainEventConsumer<PaymentCompletedEvent>(idempotencyStore) {

    override val eventType = "com.template.payment.payment-completed"

    override suspend fun handleEvent(event: PaymentCompletedEvent, metadata: EventMetadata) {
        // 멱등성이 자동으로 보장됨 (eventId 기반 중복 체크)
        orderService.confirmPayment(event.orderId)
    }
}
```

### EventMetadata
```kotlin
data class EventMetadata(
    val eventId: String,        // 멱등성 키
    val eventType: String,      // CloudEvents 타입
    val source: String,         // 발생 소스
    val subject: String?,       // Aggregate ID
    val timestamp: String?,     // 발생 시간
    val correlationId: String?, // 분산 트레이싱
    val causationId: String?,   // 인과관계 추적
    val headers: Map<String, String> = emptyMap()
)
```

### EventConsumerDispatcher
중앙 디스패처가 CloudEvents를 적절한 Consumer로 라우팅합니다.

```kotlin
@Component
class EventConsumerDispatcher(
    private val consumers: List<DomainEventConsumer<*>>,
    private val multiConsumers: List<MultiEventConsumer>,
    private val eventTypeRegistry: EventTypeRegistry
) {
    suspend fun dispatch(cloudEvent: CloudEvent) {
        val eventType = cloudEvent.type

        // 적절한 Consumer 찾아서 위임
        consumers.filter { it.canHandle(eventType) }
            .forEach { consumer -> consumer.processEvent(cloudEvent) }
    }
}
```

## 6.9 패턴 선택 가이드

| 시나리오 | 권장 패턴 |
| :--- | :--- |
| 분산 트랜잭션 (이체, 주문) | Saga Pattern |
| 이벤트 발행 신뢰성 | Outbox Pattern |
| 복잡한 조회 최적화 | CQRS |
| 도메인 일관성 | Aggregate Root |
| 서비스 간 통신 | Domain Events |
| 비즈니스 에러 처리 | Result 타입 |
| 이력 추적 필요 (감사, 규제) | Event Sourcing |
| Kafka 이벤트 소비 | DomainEventConsumer / MultiEventConsumer |
| 멱등성 필수 처리 | IdempotentDomainEventConsumer |

## 6.10 시나리오별 패턴 적용

### Banking (Core Ledger)
- **Saga**: 이체 트랜잭션 (출금 → 이체 → 입금)
- **Outbox**: 거래 이벤트 발행 신뢰성
- **CQRS**: 거래 내역 조회 최적화

### Ticketing (Traffic Control)
- **Domain Events**: 예매 상태 변경 알림
- **CQRS**: 좌석 가용성 실시간 조회
- **Result 타입**: 예매 실패 사유 명시

### Messenger (Session & Presence)
- **Domain Events**: 접속 상태 변경
- **CQRS**: 채팅 내역 조회

### RTB (Bidding Engine)
- **Saga**: 입찰 → 낙찰 → 예산 차감
- **Domain Events**: 입찰 결과 알림
