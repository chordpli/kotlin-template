# 2. 모듈 구조 (Module Structure)

이 프로젝트는 Gradle 멀티 모듈로 구성되어 있습니다. 각 모듈은 명확한 역할과 의존성 규칙을 가집니다.

## 2.1 모듈 구성도

```
kotlin-template
├── 📂 apps                     # 실행 가능한 애플리케이션 (Entry Points)
│   ├── 📦 service              # 사용자 대상 API 서버
│   └── 📦 admin                # 관리자용 어드민 서버
│
├── 📂 modules                  # 재사용 가능한 라이브러리 및 도메인
│   ├── 📦 core                 # [핵심] 헥사고날 아키텍처 추상화 (Domain, UseCase, Port)
│   ├── 📦 common               # 유틸리티, 공통 예외, 헬퍼 클래스, Value Objects
│   ├── 📦 infrastructure-jpa           # JPA 공통 설정, Auditing, BaseEntity
│   ├── 📦 infrastructure       # 공통 인프라 어댑터 (Outbox, Saga 등)
│   ├── 📦 infrastructure-kafka # Kafka 메시징 어댑터 (Producer/Consumer)
│   ├── 📦 infrastructure-redis # Redis 캐싱/세션 어댑터
│   ├── 📦 test-fixtures        # 테스트 지원 (TestContainers, 픽스처)
│   │
│   └── 📂 domains              # 비즈니스 도메인 모듈 (Self-Contained)
│       └── 📦 user             # [도메인] 사용자 도메인 구현체
│
└── 📂 gradle                   # 빌드 스크립트 및 플러그인
```

> **Note**: 도메인 모듈은 `modules/domains/` 하위에 위치합니다. 각 시나리오(Messenger, Banking 등)의 도메인 모듈이 이 위치에 추가됩니다.

## 2.2 상세 모듈 설명

### 1. `modules:core` (The Heart)
*   **역할**: 프로젝트의 **가장 안쪽 핵심**입니다. 헥사고날 아키텍처의 기반이 되는 인터페이스와 추상 클래스를 제공합니다.
*   **의존성**: `common` 모듈 외에는 의존성이 거의 없습니다. (Spring 의존성 없음)
*   **주요 포함 내용**:
    *   `AggregateRoot`, `Entity`, `ValueObject` (DDD 빌딩 블록)
    *   `UseCase`, `Command`, `Query` (Application Layer 추상화)
    *   `Repository`, `ReadRepository` (Port 추상화)
    *   `DomainEvent`, `CloudEventEnvelope` (이벤트 시스템)
    *   `EventStore`, `SnapshotStore` (Event Sourcing 지원)
    *   `Saga`, `SagaStep` (분산 트랜잭션 추상화)

### 2. `modules:domains:user` (Domain Module)
*   **역할**: '사용자'라는 특정 비즈니스 도메인을 구현한 모듈입니다.
*   **특징**:
    *   **Self-contained**: 도메인 모델, 유스케이스 구현, 영속성 어댑터(JPA)까지 모두 포함합니다.
    *   하지만 패키지 구조로 **Domain**과 **Infrastructure**를 엄격히 분리합니다.
*   **의존성**: `core`, `infrastructure`, `infrastructure-jpa`
*   **패키지 경로**: `com.template.domains.user`

### 2-1. Infrastructure Modules
*   **`modules:infrastructure`**: 공통 인프라 어댑터 (Outbox Pattern, Saga 구현, Event Publisher)
*   **`modules:infrastructure-kafka`**: Kafka 메시징 어댑터
    *   CloudEvents 1.0 형식 Producer
    *   `DomainEventConsumer<E>`: 단일 이벤트 타입 소비자 추상 클래스
    *   `MultiEventConsumer`: 여러 이벤트 타입을 처리하는 소비자
    *   `EventConsumerDispatcher`: CloudEvents 라우팅 및 디스패칭
    *   `IdempotentDomainEventConsumer<E>`: 멱등성 처리 지원
    *   `EventTypeRegistry`: 이벤트 타입 자동 등록
*   **`modules:infrastructure-redis`**: Redis 캐싱 및 세션 어댑터

### 2-2. Test Support Module
*   **`modules:test-fixtures`**: 통합 테스트 지원 모듈
    *   **TestContainers 설정**:
        *   `PostgresTestContainer`: PostgreSQL 15 싱글톤 컨테이너
        *   `RedisTestContainer`: Redis 7 싱글톤 컨테이너
        *   `KafkaTestContainer`: Confluent Kafka 7.6 싱글톤 컨테이너
        *   `IntegrationTestContainers`: 다중 컨테이너 오케스트레이션
    *   **테스트 템플릿**:
        *   `PostgresOnlyIntegrationTemplate`: DB 통합 테스트 베이스
        *   `FullStackIntegrationTemplate`: 전체 인프라 통합 테스트
        *   `KafkaIntegrationTemplate`: 이벤트 발행/소비 테스트
        *   `RedisIntegrationTemplate`: 캐싱 테스트
    *   **이벤트 테스트 픽스처**:
        *   `EventCaptor<E>`: 비동기 이벤트 캡처 및 검증
        *   `MockEventPublisher`: 이벤트 발행 모의 객체

### 3. `apps:service` / `apps:admin` (Application Boot)
*   **역할**: 실제 실행되는 Spring Boot 애플리케이션입니다.
*   **책임**:
    *   `application.yml` 설정 관리
    *   Web Layer (Controller) 구현 (Input Adapter)
    *   필요한 도메인 모듈(`modules:user` 등)을 의존성으로 추가하여 조립
*   **의존성**: 모든 필요한 `modules:*`

### 4. `modules:common` & `modules:infrastructure-jpa`
*   **common**: `Result` 타입, `Money` Value Object, 시간 유틸, TSID 생성기 등 순수 Kotlin 유틸리티.
*   **infrastructure-jpa**: JPA 설정, `BaseTimeEntity`(생성/수정 시간) 등 Spring Data JPA 관련 공통 코드.

> **Ground Rules 참조**: `common` 모듈에는 [proposal.md의 Data Type Standards](../proposal.md#22-data-type-standards)에 정의된 표준 타입들이 구현되어 있습니다.

## 2.3 의존성 그래프 규칙

```
[apps:service] ──┐
                 ▼
          [modules:domains:user] ──┐
                 │                  ▼
                 ├──► [modules:infrastructure] ──┐
                 │         │                     │
                 │         ├──► [infrastructure-kafka]
                 │         └──► [infrastructure-redis]
                 │                               │
                 ├──► [modules:core] ────────────┤
                 │                               │
                 └──► [modules:infrastructure-jpa] ──────► [modules:common]

[Test Dependencies]
[modules:test-fixtures] ──┬──► [modules:core]
                          ├──► [modules:common]
                          └──► TestContainers (PostgreSQL, Redis, Kafka)
```

*   **원칙**: 의존성은 항상 **위에서 아래로**, **구체적인 것에서 추상적인 것으로** 흐릅니다.
*   **순환 참조 금지**: 모듈 간 순환 참조는 Gradle 빌드 단계에서 막힙니다.
*   **도메인 격리**: 도메인 모듈(`modules:domains:*`)은 서로 직접 의존하지 않고, 이벤트를 통해 통신합니다.
*   **테스트 격리**: `test-fixtures` 모듈은 `testImplementation`으로만 의존되며, 프로덕션 코드에는 포함되지 않습니다.
