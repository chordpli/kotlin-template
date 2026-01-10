# ADR-0001: Hexagonal Architecture 채택

## Status
Accepted

## Context

엔터프라이즈 수준의 Kotlin 웹 애플리케이션을 구축하면서 다음 요구사항을 충족해야 했습니다:

1. **비즈니스 로직 보호**: 도메인 로직이 프레임워크나 인프라에 의존하지 않아야 함
2. **테스트 용이성**: 외부 의존성 없이 비즈니스 로직을 단위 테스트할 수 있어야 함
3. **유연한 기술 교체**: 데이터베이스, 메시징 시스템 등을 쉽게 교체할 수 있어야 함
4. **명확한 의존성 방향**: 레이어 간 의존성이 명확하고 일관되어야 함

고려한 대안:
- **Layered Architecture**: 전통적이지만 도메인이 인프라에 의존하는 문제
- **Clean Architecture**: 복잡한 레이어 구조
- **Hexagonal Architecture (Ports and Adapters)**: 도메인 중심, 유연한 어댑터 교체

## Decision

**Hexagonal Architecture (Ports and Adapters)**를 채택합니다.

### 모듈 구조

```
modules/
├── common          # 공통 유틸리티 (순수 Kotlin)
├── core            # 도메인 추상화 (JPA/Spring 없음)
├── infrastructure  # 기술 구현체 (JPA, Kafka, Redis)
└── domains/
    └── user        # 도메인 모듈 (common, core만 의존)
```

### 레이어 규칙

1. **Domain Layer** (`domain/`)
   - 순수 비즈니스 로직
   - 외부 프레임워크 의존성 금지
   - Entity, Value Object, Domain Event, Domain Service

2. **Application Layer** (`application/`)
   - Use Case 구현
   - Port 정의 (Input/Output)
   - Application Service

3. **Adapter Layer** (`adapter/`)
   - Input Adapters: REST Controller, CLI, Event Consumer
   - Output Adapters: JPA Repository, Kafka Publisher, REST Client

### 의존성 규칙

```
Domain ← Application ← Adapter
  ↑          ↑
  └──────────┴─── Infrastructure
```

- Domain은 어떤 레이어도 의존하지 않음
- Application은 Domain만 의존
- Adapter는 Application과 Domain 의존
- Infrastructure는 모든 레이어의 구현체 제공

## Consequences

### Positive

- **도메인 순수성**: `core` 모듈에 Spring/JPA 의존성 없음
- **테스트 용이성**: 도메인 로직을 Mock 없이 단위 테스트 가능
- **유연한 교체**: 어댑터 교체로 DB, 메시징 시스템 변경 용이
- **명확한 경계**: ArchUnit으로 아키텍처 규칙 강제
- **점진적 마이그레이션**: 모놀리스에서 마이크로서비스로 점진적 전환 가능

### Negative

- **초기 복잡도**: 레이어 분리로 인한 파일 수 증가
- **Port/Adapter 보일러플레이트**: 인터페이스와 구현체 분리로 코드량 증가
- **학습 곡선**: 팀원들의 아키텍처 이해 필요

## References

- [Hexagonal Architecture - Alistair Cockburn](https://alistair.cockburn.us/hexagonal-architecture/)
- [proposal.md - Section 5.1 Core Stack](../proposal.md)
- [HexagonalArchitectureTest.kt](../../modules/core/src/test/kotlin/com/template/core/architecture/HexagonalArchitectureTest.kt)
