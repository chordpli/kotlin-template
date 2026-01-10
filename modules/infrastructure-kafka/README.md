# 🐘 Infrastructure: Kafka Module

> **Mentor's Note**:
> 이 모듈은 **Apache Kafka** 연동을 위한 인프라 어댑터입니다.
> 도메인 레이어(`core`)의 `EventPublisher` 인터페이스를 구현하여, 비즈니스 로직이 Kafka의 존재를 모르도록 격리하는 것이 핵심입니다.

---

## 1. 🚀 시작하기 (Getting Started)

### 1.1 의존성 추가
사용하고자 하는 앱 모듈(`apps/service` 등)의 `build.gradle.kts`에 추가합니다.

```kotlin
dependencies {
    implementation(projects.modules.infrastructureKafka)
}
```

### 1.2 로컬 환경 실행
프로젝트 루트의 `docker-compose.yml`을 통해 실행합니다.

```bash
docker-compose up -d kafka
```

### 1.3 설정 (application.yml)
앱 모듈의 `resources/application.yml`에 연결 정보를 추가합니다.

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
    consumer:
      group-id: ${spring.application.name}-group
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      properties:
        spring.json.trusted.packages: "*" # 보안 주의: 실무에서는 구체적인 패키지 지정 권장
```

---

## 2. 📝 사용 방법 (Usage)

### 2.1 이벤트 발행 (Publisher)
**가장 권장하는 방식**입니다. 도메인 로직에서는 Kafka를 직접 쓰지 않고 `EventPublisher`를 주입받아 사용합니다.

```kotlin
@Service
class OrderService(
    private val eventPublisher: EventPublisher, // ⭐️ Interface 의존
) {
    fun placeOrder(order: Order) {
        // ... 비즈니스 로직 ...
        
        // 이벤트 발행 (자동으로 Kafka Topic: com.template.order 로 전송됨)
        eventPublisher.publish(order.domainEvents())
    }
}
```

### 2.2 이벤트 구독 (Consumer)
이벤트 수신은 Spring Kafka의 `@KafkaListener`를 사용합니다.
토픽 이름은 `com.template.{aggregateType}` 규칙을 따릅니다.

```kotlin
@Component
class NotificationConsumer {

    @KafkaListener(topics = ["com.template.user"])
    fun handleUserCreated(envelope: CloudEventEnvelope<UserCreatedEvent>) {
        val event = envelope.data
        println("새로운 유저 가입: ${event?.email}")
    }
}
```

---

## 3. 🧠 시니어의 조언 (Best Practices)

1.  **토픽 네이밍 전략**: 이 템플릿은 `com.template.{aggregateType}` (예: `com.template.user`)을 기본 토픽명으로 사용합니다. 토픽을 너무 잘게 쪼개는 것보다(예: `user-created`, `user-updated`), **Aggregate 단위로 토픽을 하나 만들고** 메시지 타입으로 구분하는 것이 관리하기 편할 때가 많습니다. (순서 보장 측면에서도 유리)

2.  **메시지 키(Key)**: `KafkaEventPublisher`는 `aggregateId`를 메시지 키로 사용합니다. 이렇게 해야 동일한 ID에 대한 이벤트들이 **항상 같은 파티션**으로 들어가서 순서가 보장됩니다.

3.  **트랜잭션(Transactional Outbox)**: 현재 구현은 단순 발행입니다. DB 저장과 이벤트 발행의 원자성이 중요한 경우(돈 관련), 추후 **Outbox Pattern** 도입을 고려해야 합니다.
