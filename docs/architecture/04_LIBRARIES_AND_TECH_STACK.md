# 4. 라이브러리 및 기술 스택 (Libraries & Tech Stack)

프로젝트에서 사용 중인 주요 기술과 라이브러리, 그리고 선정 이유입니다. 버전 관리는 `gradle/libs.versions.toml`에서 중앙 집중식으로 관리됩니다.

> **Ground Rules 준수**: 본 프로젝트의 기술 스택은 [proposal.md](../proposal.md)의 Ground Rules를 준수합니다.

## 4.1 핵심 기술 (Core)

| 기술 | 버전 | 설명 및 선정 이유 |
| :--- | :--- | :--- |
| **Kotlin** | 2.3.0 | 최신 Kotlin 기능을 활용하며, Null Safety와 간결한 문법을 위해 채택했습니다. |
| **Spring Boot** | 3.5.6 | 자바 진영의 표준 프레임워크. 방대한 생태계와 안정성을 가집니다. |
| **JDK** | 24 | 최신 Java 버전을 기반으로 성능 및 최신 언어 기능을 활용합니다. |

## 4.2 데이터 및 영속성 (Data & Persistence)

| 라이브러리 | 설명 | 선정 이유 |
| :--- | :--- | :--- |
| **Hibernate** | 6.6.4 | JPA 표준 구현체입니다. |
| **TSID** | `io.hypersistence:hypersistence-tsid` | **UUID 대안**. 시간순 정렬이 가능한 64비트 ID입니다. DB 인덱싱 성능이 우수하고 URL 친화적입니다. |
| **QueryDSL** | 7.0 (OpenFeign) | 타입 안전한 동적 쿼리 작성을 위해 사용합니다. |
| **PostgreSQL** | 42.7.4 | 메인 관계형 데이터베이스입니다. |

## 4.3 아키텍처 및 유틸리티

| 라이브러리 | 설명 | 선정 이유 |
| :--- | :--- | :--- |
| **CloudEvents** | 1.0 | 이벤트 기반 아키텍처(EDA)를 위한 CNCF 표준 이벤트 포맷입니다. 시스템 간 이벤트 통신 표준화를 위해 사용합니다. |
| **Jackson** | 2.18.2 | JSON 직렬화/역직렬화 표준 라이브러리입니다. Kotlin 모듈을 포함하여 data class와 호환됩니다. |

## 4.4 테스트 및 품질 (Testing & Quality)

| 라이브러리 | 설명 |
| :--- | :--- |
| **Kotest** | Kotlin 스타일의 강력한 테스트 프레임워크 (BDD 스타일 지원). |
| **MockK** | Kotlin에 최적화된 Mocking 라이브러리. |
| **ArchUnit** | 아키텍처 규칙(예: "Controller는 Service만 호출해야 한다")을 테스트 코드로 검증합니다. |
| **Detekt / Ktlint** | 정적 분석 및 코드 스타일 검사 도구. |

## 4.5 데이터 타입 표준 (Ground Rules)

[proposal.md의 Data Type Standards](../proposal.md#22-data-type-standards)를 준수합니다.

| 항목 | 타입 규약 | 구현 위치 |
| :--- | :--- | :--- |
| **ID** | TSID (Long) | `modules:common` - TSID Generator |
| **시간** | Instant (UTC) | Java Time API 사용, KST 저장 금지 |
| **금액** | BigDecimal + Currency | `modules:common` - Money Value Object |
| **페이징** | Cursor Based | `modules:common` - Pagination |

### Money Value Object
정밀한 금액 연산을 위한 불변 객체입니다.
```kotlin
// 사용 예시
val price = Money.of(10000)                   // 10,000 KRW
val usdPrice = Money.of(99.99, Currency.USD)  // $99.99
val total = price + Money.of(5000)            // 15,000 KRW
val discounted = price * 0.9                  // 9,000 KRW
println(price.format())                       // "10,000원"
```

## 4.6 아키텍처 패턴

| 패턴 | 설명 | 구현 위치 |
| :--- | :--- | :--- |
| **Saga Pattern** | 분산 트랜잭션 조율, 보상 트랜잭션 지원 | `modules:core` |
| **Outbox Pattern** | 이벤트 발행 신뢰성 보장 | `modules:infrastructure` |
| **CQRS** | 명령/조회 책임 분리 | `modules:core` |
| **Domain Events** | CloudEvents 1.0 기반 이벤트 시스템 | `modules:core` |

## 4.7 에러 처리 표준 (RFC 7807)

모든 에러 응답은 [RFC 7807 Problem Details](https://tools.ietf.org/html/rfc7807) 형식을 따릅니다.
```json
{
  "type": "https://api.platform.com/errors/insufficient-balance",
  "title": "잔액 부족",
  "status": 400,
  "detail": "결제 금액(15,000)이 잔액(10,000)보다 큽니다.",
  "instance": "/transactions/123"
}
```

## 4.8 버전 관리 전략 (Gradle Version Catalog)
모든 의존성 버전은 `gradle/libs.versions.toml` 파일에 정의되어 있습니다.
*   **장점**: 모든 모듈에서 동일한 라이브러리 버전을 사용함을 보장합니다.
*   **사용법**: `build.gradle.kts`에서 `libs.spring.boot`와 같이 참조합니다.
