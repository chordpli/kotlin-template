# ADR-0008: TestContainers 기반 통합 테스트 전략

## Status
Accepted

## Context

프로젝트에서 통합 테스트를 구현하면서 다음 요구사항을 충족해야 했습니다:

1. **실제 환경과 동일한 테스트**: 모의 객체가 아닌 실제 데이터베이스/메시지 브로커로 테스트
2. **테스트 격리**: 테스트 간 상태 공유로 인한 간섭 방지
3. **빠른 실행**: CI/CD 파이프라인에서 합리적인 실행 시간 유지
4. **쉬운 사용**: 개발자가 쉽게 통합 테스트를 작성할 수 있어야 함
5. **이벤트 테스트**: 비동기 도메인 이벤트 발행/소비 검증

고려한 대안:
- **H2 In-Memory**: 빠르지만 PostgreSQL과 동작 차이 발생
- **로컬 Docker 수동 실행**: 환경 설정 복잡, CI 통합 어려움
- **TestContainers**: 테스트별 격리된 컨테이너, 실제 환경 동일

## Decision

**TestContainers**를 기반으로 한 통합 테스트 전략을 채택합니다.

### 1. 싱글톤 컨테이너 패턴

테스트 간 컨테이너를 재사용하여 시작 시간을 최소화합니다.

```kotlin
object PostgresTestContainer {
    val instance: PostgreSQLContainer<*> by lazy {
        PostgreSQLContainer("postgres:15-alpine")
            .withReuse(true)
            .also { it.start() }
    }
}
```

### 2. 계층별 테스트 템플릿

| 템플릿 | 컨테이너 | 용도 |
|--------|----------|------|
| `PostgresOnlyIntegrationTemplate` | PostgreSQL | JPA 영속성 테스트 |
| `KafkaIntegrationTemplate` | Kafka | 이벤트 발행/소비 테스트 |
| `RedisIntegrationTemplate` | Redis | 캐싱/세션 테스트 |
| `FullStackIntegrationTemplate` | 전체 | E2E 통합 테스트 |

### 3. 이벤트 테스트 픽스처

비동기 이벤트 테스트를 위한 전용 픽스처:

```kotlin
// 이벤트 캡처
val eventCaptor = EventCaptor<UserCreatedEvent>()
eventCaptor.awaitEvent(timeout = Duration.ofSeconds(5)) {
    it.userId shouldBe expectedUserId
}

// 이벤트 발행 모의
val mockPublisher = MockEventPublisher()
mockPublisher.shouldHavePublished<UserCreatedEvent> {
    it.email shouldBe expectedEmail
}
```

### 4. 모듈 구조

```
modules/test-fixtures/
├── containers/           # TestContainer 설정
│   ├── PostgresContainerConfig.kt
│   ├── RedisContainerConfig.kt
│   ├── KafkaContainerConfig.kt
│   └── IntegrationTestBase.kt
├── fixtures/             # 테스트 픽스처
│   └── EventTestFixtures.kt
└── integration/          # 통합 테스트 템플릿
    └── IntegrationTestTemplates.kt
```

## Consequences

### 긍정적
- ✅ 실제 환경과 동일한 동작 보장
- ✅ 싱글톤 패턴으로 테스트 실행 시간 단축
- ✅ 템플릿 기반으로 테스트 작성 간소화
- ✅ 이벤트 테스트 픽스처로 비동기 테스트 용이
- ✅ CI/CD 파이프라인에서 안정적 실행

### 부정적
- ❌ Docker 필수 (개발 환경, CI 환경)
- ❌ 첫 실행 시 컨테이너 이미지 다운로드 시간
- ❌ 메모리 사용량 증가 (컨테이너당 ~200MB)

### 완화 전략
- `withReuse(true)`로 컨테이너 재사용 활성화
- CI에서 Docker 이미지 캐싱
- 테스트 병렬 실행 시 컨테이너 공유

## References

- [TestContainers](https://www.testcontainers.org/)
- [ADR-0001: Hexagonal Architecture](./0001-hexagonal-architecture.md)
- [ADR-0004: CloudEvents 도메인 이벤트](./0004-cloudevents-domain-events.md)
