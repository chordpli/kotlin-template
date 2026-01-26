# /domain-create Command

새로운 도메인 모듈을 생성하는 커맨드.

## Usage

```
/domain-create [domain-name]
/domain-create order
/domain-create product --with-events --with-tests
```

## Generated Structure

```
modules/domains/{domain}/
├── build.gradle.kts
├── AGENTS.md                    # AI 가이드
├── src/
│   ├── main/kotlin/com/template/{domain}/
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   └── {Domain}.kt          # Aggregate Root
│   │   │   ├── vo/
│   │   │   │   ├── {Domain}Id.kt        # ID Value Object
│   │   │   │   └── {Domain}Status.kt    # Status Enum
│   │   │   ├── event/
│   │   │   │   └── {Domain}Event.kt     # Domain Events
│   │   │   └── exception/
│   │   │       └── {Domain}Exception.kt # Domain Exceptions
│   │   │
│   │   ├── application/
│   │   │   ├── port/
│   │   │   │   ├── input/
│   │   │   │   │   ├── command/
│   │   │   │   │   │   └── {Domain}Commands.kt
│   │   │   │   │   ├── query/
│   │   │   │   │   │   └── {Domain}Queries.kt
│   │   │   │   │   └── usecase/
│   │   │   │   │       └── {Domain}UseCases.kt
│   │   │   │   └── output/
│   │   │   │       └── {Domain}RepositoryPort.kt
│   │   │   ├── dto/
│   │   │   │   └── {Domain}Dto.kt
│   │   │   └── service/
│   │   │       └── {Domain}Services.kt
│   │   │
│   │   └── adapter/
│   │       └── output/
│   │           └── persistence/
│   │               ├── entity/
│   │               │   └── {Domain}JpaEntity.kt
│   │               ├── mapper/
│   │               │   └── {Domain}Mapper.kt
│   │               └── repository/
│   │                   ├── {Domain}JpaRepository.kt
│   │                   └── {Domain}RepositoryAdapter.kt
│   │
│   └── test/kotlin/com/template/{domain}/
│       ├── domain/
│       │   └── {Domain}Test.kt
│       ├── application/
│       │   └── {Domain}ServiceTest.kt
│       └── fixture/
│           └── {Domain}TestFixture.kt
```

## Generated Files

### 1. Aggregate Root

```kotlin
// domain/model/Order.kt
class Order private constructor(
    val id: OrderId,
    private var _status: OrderStatus,
    private var _items: MutableList<OrderItem>,
    val createdAt: Instant,
) : AbstractAggregateRoot() {

    val status: OrderStatus get() = _status
    val items: List<OrderItem> get() = _items.toList()

    companion object {
        fun create(items: List<OrderItem>): Order {
            require(items.isNotEmpty()) { "Order must have at least one item" }

            val order = Order(
                id = OrderId.generate(),
                _status = OrderStatus.PENDING,
                _items = items.toMutableList(),
                createdAt = Instant.now()
            )
            order.registerEvent(OrderCreatedEvent(order.id, items))
            return order
        }

        fun reconstitute(
            id: OrderId,
            status: OrderStatus,
            items: List<OrderItem>,
            createdAt: Instant
        ): Order = Order(id, status, items.toMutableList(), createdAt)
    }
}
```

### 2. Value Objects

```kotlin
// domain/vo/OrderId.kt
@JvmInline
value class OrderId(override val value: Long) : SingleValueObject<Long> {
    init {
        require(value > 0) { "OrderId must be positive" }
    }

    companion object {
        fun generate(): OrderId = OrderId(TsidGenerator.generate())
        fun from(value: Long): OrderId = OrderId(value)
    }
}

// domain/vo/OrderStatus.kt
enum class OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    fun canBeConfirmed(): Boolean = this == PENDING
    fun canBeCancelled(): Boolean = this in listOf(PENDING, CONFIRMED)
}
```

### 3. Repository Port

```kotlin
// application/port/output/OrderRepositoryPort.kt
interface OrderRepositoryPort : Repository<Order, OrderId> {
    fun findByStatus(status: OrderStatus): List<Order>
}
```

### 4. UseCase

```kotlin
// application/port/input/usecase/OrderUseCases.kt
interface CreateOrderUseCase : UseCase<CreateOrderCommand, Result<Order, OrderError>>
interface GetOrderByIdUseCase : QueryUseCase<GetOrderByIdQuery, Result<Order, OrderError>>
```

### 5. build.gradle.kts

```kotlin
plugins {
    id("template.domain-conventions")
}

dependencies {
    implementation(projects.modules.core)
    implementation(projects.modules.common)
    implementation(projects.modules.infrastructure)
    implementation(projects.modules.infrastructureJpa)

    // Spring
    implementation(libs.spring.boot.starter.data.jpa)

    // Test
    testImplementation(projects.modules.testFixtures)
}
```

## Arguments

| Argument | Description | Example |
|----------|-------------|---------|
| `[name]` | 도메인 이름 | `order`, `product` |
| `--with-events` | 이벤트 클래스 포함 | |
| `--with-tests` | 테스트 템플릿 포함 | |
| `--minimal` | 최소 구조만 생성 | |

## Post-Creation Steps

### 1. settings.gradle.kts 업데이트

```kotlin
include("modules:domains:order")
```

### 2. apps 의존성 추가

```kotlin
// apps/service/build.gradle.kts
dependencies {
    implementation(projects.modules.domains.order)
}
```

### 3. 컨트롤러 생성

```kotlin
// apps/service/.../OrderController.kt
@RestController
@RequestMapping("/api/v1/orders")
class OrderController(
    private val createOrderUseCase: CreateOrderUseCase,
)
```

## Example Session

```
User: /domain-create order --with-events --with-tests

Claude:
🏗️ Creating Domain Module: order

## Generating Structure...

✅ Created: modules/domains/order/build.gradle.kts
✅ Created: modules/domains/order/AGENTS.md
✅ Created: modules/domains/order/src/main/kotlin/.../domain/model/Order.kt
✅ Created: modules/domains/order/src/main/kotlin/.../domain/vo/OrderId.kt
✅ Created: modules/domains/order/src/main/kotlin/.../domain/vo/OrderStatus.kt
✅ Created: modules/domains/order/src/main/kotlin/.../domain/event/OrderEvent.kt
✅ Created: modules/domains/order/src/main/kotlin/.../application/port/input/usecase/OrderUseCases.kt
✅ Created: modules/domains/order/src/main/kotlin/.../application/port/output/OrderRepositoryPort.kt
✅ Created: modules/domains/order/src/main/kotlin/.../adapter/output/persistence/entity/OrderJpaEntity.kt
✅ Created: modules/domains/order/src/main/kotlin/.../adapter/output/persistence/mapper/OrderMapper.kt
✅ Created: modules/domains/order/src/main/kotlin/.../adapter/output/persistence/repository/OrderRepositoryAdapter.kt
✅ Created: modules/domains/order/src/test/kotlin/.../domain/OrderTest.kt
✅ Created: modules/domains/order/src/test/kotlin/.../fixture/OrderTestFixture.kt

## Next Steps:

1. Add to settings.gradle.kts:
   include("modules:domains:order")

2. Add dependency to apps/service/build.gradle.kts:
   implementation(projects.modules.domains.order)

3. Run build to verify:
   ./gradlew :modules:domains:order:build

📦 Domain module 'order' created successfully!
```

## Related

- `/tdd` - TDD 워크플로우
- `/arch-review` - 아키텍처 검토
- `/build` - 빌드 실행
