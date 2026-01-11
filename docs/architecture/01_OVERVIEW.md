# 1. 전체 아키텍처 개요 (Overview)

## 1.1 소개
본 프로젝트는 **헥사고날 아키텍처 (Hexagonal Architecture)**, 또는 **포트 앤 어댑터 (Ports and Adapters)** 패턴을 기반으로 설계된 Kotlin Spring Boot 애플리케이션입니다. 

이 아키텍처의 핵심 목표는 **"도메인 로직의 격리"**입니다. 비즈니스 로직이 외부 기술(Web, Database, MQ 등)에 의존하지 않고, 순수한 형태로 유지되도록 설계되었습니다. 이를 통해 유지보수성, 테스트 용이성, 유연한 확장을 보장합니다.

## 1.2 핵심 설계 원칙
1.  **도메인 중심 (Domain-Centric)**: 모든 의존성은 도메인을 향합니다. 도메인은 외부 세계(Infra, Web)를 알지 못합니다.
2.  **의존성 역전 (DIP)**: 고수준 모듈(도메인)이 저수준 모듈(인프라)에 의존하지 않고, 추상화(Port)에 의존합니다.
3.  **명시적 경계**: 각 모듈과 레이어는 명확한 역할과 책임을 가집니다.

## 1.3 아키텍처 다이어그램

```mermaid
graph TD
    subgraph "External World"
        Client[Client / Web]
        DB[(Database)]
    end

    subgraph "Apps Layer (Bootstrapping)"
        ServiceApp[apps:service]
        AdminApp[apps:admin]
    end

    subgraph "Interface Adapters"
        Controller[Web Controller]
        RepoAdapter[JPA Adapter]
    end

    subgraph "Application Layer"
        UseCase[Use Cases / Services]
        PortIn[Input Port]
        PortOut[Output Port]
    end

    subgraph "Domain Layer"
        Model[Domain Model]
        Event[Domain Event]
    end

    Client --> ServiceApp
    ServiceApp --> Controller
    Controller --> PortIn
    UseCase -. implements .-> PortIn
    UseCase --> Model
    UseCase --> PortOut
    RepoAdapter -. implements .-> PortOut
    RepoAdapter --> DB
```

## 1.4 계층별 역할

| 계층 (Layer) | 설명 | 주요 모듈 |
| :--- | :--- | :--- |
| **Bootstrapping** | 애플리케이션 실행 진입점. 설정을 로드하고 모듈을 조립합니다. | `apps/service`, `apps/admin` |
| **Adapter (In/Out)** | 외부 세계와 애플리케이션을 연결합니다. (Web Controller, JPA Repository 등) | `apps/*` (Web), `modules/*` (Persistence) |
| **Application** | 비즈니스 유스케이스를 정의하고 흐름을 제어합니다. (Service, UseCase) | `modules/user`, `modules/core` |
| **Domain** | 핵심 비즈니스 로직과 규칙을 포함합니다. 기술에 독립적입니다. | `modules/user`, `modules/core` |