# 3. 패키지 및 도메인 구조 (Packages & Domains)

이 프로젝트는 **패키지 구조가 곧 아키텍처**를 대변하도록 설계되었습니다. `modules/domains/user`를 예시로 상세 구조를 설명합니다.

## 3.1 도메인 모듈 패키지 구조 (`com.template.domains.user`)

```
com.template.domains.user
├── 📂 adapter              # [Adapter Layer] 외부 기술과 연결
│   ├── 📂 input            # (In) Web/CLI 등 외부 요청 수신
│   │   └── 📂 web          # REST Controller (apps 모듈에 배치 권장)
│   │       └── UserController.kt
│   └── 📂 output           # (Out) DB, 외부 시스템 연동
│       └── 📂 persistence  # JPA Repository 구현체
│           ├── UserJpaEntity.kt       # DB 테이블 매핑 (JPA)
│           ├── UserJpaRepository.kt   # Spring Data JPA 인터페이스
│           ├── UserRepositoryAdapter.kt # Domain Repository 구현체
│           └── UserMapper.kt          # Entity <-> Domain 변환기
│
├── 📂 application          # [Application Layer] 유스케이스 처리
│   ├── 📂 port             # (Port) 도메인과 외부의 연결 고리 (Interface)
│   │   ├── 📂 input        # (In) UseCase 인터페이스 (예: CreateUserUseCase)
│   │   └── 📂 output       # (Out) Repository 인터페이스 (예: UserRepositoryPort)
│   ├── 📂 service          # (Impl) UseCase 구현체 (비즈니스 흐름 제어)
│   └── 📂 dto              # 데이터 전송 객체 (Command/Response)
│
└── 📂 domain               # [Domain Layer] 순수 비즈니스 로직
    ├── 📂 model            # Aggregate Root, Entity
    ├── 📂 vo               # Value Objects (Email, UserId 등)
    ├── 📂 event            # Domain Events (CloudEvents 1.0)
    └── 📂 exception        # 도메인 예외 (RFC 7807 호환)
```

> **패키지 네이밍**: 모든 도메인 모듈은 `com.template.domains.{domain-name}` 패키지를 사용합니다.

## 3.2 핵심 컴포넌트 상세 설명

### 1. Domain Layer (`domain`)
비즈니스의 핵심입니다. Spring이나 JPA 같은 프레임워크 코드가 **전혀** 없어야 합니다.
*   **Model**: `User` 같은 핵심 객체. 상태와 행위를 가집니다.
*   **VO (Value Object)**: `Email`, `UserId` 처럼 값을 감싸는 객체. 유효성 검사 로직을 내장하여 안전성을 보장합니다.

### 2. Application Layer (`application`)
도메인 객체를 사용하여 실제 업무 흐름을 조정합니다.
*   **Port**: 인터페이스입니다. `input`은 "외부가 나에게 요청할 것", `output`은 "내가 외부를 사용할 것"을 정의합니다.
*   **Service**: `UseCase` 인터페이스를 구현합니다. 트랜잭션을 관리하고(`@Transactional`), 도메인 로직을 호출합니다.

### 3. Adapter Layer (`adapter`)
포트(Port)를 실제로 구현하거나 호출하는 곳입니다.
*   **Persistence Adapter**: `UserRepositoryPort`를 구현하여 실제 DB에 저장합니다. 여기서 **Domain Model**을 **JPA Entity**로 변환하는 작업이 일어납니다. 이 변환 비용을 감수하고서라도 도메인과 DB를 분리하는 것이 핵심입니다.

## 3.3 웹 계층의 분리 (`apps` 모듈)
`Controller`는 도메인 모듈 안에 있지 않고, `apps/service` 애플리케이션 모듈에 위치하는 것을 권장합니다.
*   **이유**: 하나의 도메인 모듈(`user`)이 Admin 앱에서도 쓰이고, Service 앱에서도 쓰일 수 있기 때문입니다. 각 앱마다 API 스펙이 다를 수 있으므로, 웹 어댑터(Controller)는 앱 레벨에 두는 것이 유연합니다.

```
apps/service/src/main/kotlin/com/template/service/
├── 📂 config               # 앱 설정 (OpenAPI, Security 등)
├── 📂 user                 # User 도메인 웹 어댑터
│   └── 📂 web
│       ├── UserController.kt       # REST API 엔드포인트
│       ├── UserRequest.kt          # 요청 DTO
│       └── UserResponse.kt         # 응답 DTO
└── 📂 web                  # 공통 웹 컴포넌트
    └── GlobalExceptionHandler.kt   # RFC 7807 에러 핸들러
```

## 3.4 공통 모듈 패키지 구조

### `modules:common` 구조
```
com.template.common
├── 📂 exception           # BusinessException, ErrorCode
├── 📂 extension           # Kotlin 확장 함수
├── 📂 id                  # TSID 생성기 (Ground Rules 준수)
├── 📂 money               # Money Value Object (BigDecimal 기반)
│   ├── Currency.kt        # 통화 Enum (KRW, USD, EUR, JPY)
│   └── Money.kt           # 금액 연산 및 포맷팅
├── 📂 pagination          # Cursor 기반 페이지네이션
├── 📂 result              # Result<T> 모나드 타입
└── 📂 security            # 보안 관련 유틸
```

### `modules:core` 구조
```
com.template.core
├── 📂 application
│   ├── 📂 port
│   │   └── 📂 output      # Repository 추상화
│   ├── 📂 saga            # Saga 패턴 (분산 트랜잭션)
│   └── 📂 service         # Application Service 추상화
└── 📂 domain
    ├── 📂 event           # DomainEvent (CloudEvents 1.0)
    └── 📂 model           # AggregateRoot, Entity, ValueObject
```
