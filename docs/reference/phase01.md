**[Phase 1 Wrap-up]**

이것으로 Phase 1의 3가지 핵심 역할(Role)에 대한 상세 기획이 모두 완료되었습니다.

1. **Member A (Accountant):** 정합성 높은 원장 관리.
2. **Member B (Orchestrator):** 멱등성을 보장하는 이체 요청 관리.
3. **Member C (Gatekeeper):** 보안성 높은 사용자 및 인증 관리.

# 🚀 Phase 1: Member A - The Accountant (Spec Only) - 김하늘

> Module: Core Ledger Service (계좌 및 원장 관리)
Role: 은행의 심장부. 모든 자산의 흐름을 기록하고 잔액의 절대적 정합성을 보장하는 역할.
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[계좌 생성]** 시스템(또는 관리자)은 특정 통화(KRW, USD)를 가진 새로운 계좌를 생성할 수 있어야 합니다.
- **[원장 기록]** 시스템은 두 개 이상의 계좌 간에 자금이 이동할 때, 이를 하나의 트랜잭션으로 묶어 기록해야 합니다.
- **[잔액 조회]** 사용자는 본인 계좌의 현재 잔액을 실시간으로 조회할 수 있어야 합니다.

### 1.2 Business Value & Principles

- **복식부기 (Double-Entry Bookkeeping):** "돈은 저절로 생겨나거나 사라지지 않는다"는 원칙을 시스템으로 강제합니다. 모든 거래에서 차변(출금)과 대변(입금)의 합은 반드시 **0**이어야 합니다.
- **데이터 무결성 (Integrity):** 부동소수점 오차를 원천 차단하고(`BigDecimal` 사용), 동시성 이슈로 인한 '잔액 증발'이나 '마이너스 통장' 사고를 방지합니다.
- **추적 가능성 (Traceability):** 단순히 잔액(`Balance`)만 바꾸는 것이 아니라, "어떤 거래(`Transaction`)로 인해 잔액이 변했는지"를 역추적할 수 있어야 합니다.

---

## 2. Detailed Specifications (상세 명세)

시스템이 수행해야 할 핵심 기능을 **Use Case** 단위로 정의합니다.

### 📋 Use Case A-01: 계좌 생성 (Create Account)

- **목표:** 중복되지 않는 고유한 ID를 가진 계좌를 생성하고 초기화한다.
- **Input Data:**
    - `Owner ID` (소유자 식별자)
    - `Currency` (통화 코드: KRW, USD 등)
- **Logic Flow:**
    1. **ID 생성:** `TSID` 생성 알고리즘을 사용하여 시간 순 정렬이 가능한 고유 ID를 발급합니다.
    2. **초기화:** 잔액(Balance)을 해당 통화의 **"0"**으로 설정합니다.
    3. **저장:** 계좌 정보를 DB에 저장하고 생성된 ID를 반환합니다.

### 📋 Use Case A-02: 원장 기록 및 잔액 갱신 (Record Ledger Transaction)

- **목표:** 자금 이동을 기록하고, **원자성(Atomicity)**을 보장하며 계좌 잔액을 갱신한다.
- **Input Data:**
    - `Entries`: 거래 상세 목록 (계좌 ID, 변동 금액, 입/출금 타입)
    - `Description`: 거래 사유 (예: "송금", "이자 지급")
- **Critical Logic Flow:**
    1. **검증 (Validation):** 입력된 모든 Entry의 금액 합계가 **0**인지 확인합니다 (대차평균의 원칙). 0이 아니면 즉시 거부합니다.
    2. **락 획득 (Locking):** 거래에 참여하는 모든 계좌를 조회하되, **비관적 락(Pessimistic Lock)**을 걸어 다른 트랜잭션이 접근하지 못하게 합니다. 이때 **데드락(Deadlock)** 방지를 위해 반드시 **계좌 ID 오름차순**으로 락을 획득해야 합니다.
    3. **잔액 확인 (Pre-check):** 출금(Debit)이 발생하는 계좌의 잔액이 이체 금액보다 크거나 같은지 확인합니다. 잔액이 부족하면 트랜잭션을 전체 롤백하고 실패 처리합니다.
    4. **실행 (Execution):**
        - 각 계좌의 잔액을 변경합니다 (더하기/빼기).
        - `거래 헤더(Transaction)` 정보와 `거래 상세(Entry)` 정보를 DB에 저장합니다.
    5. **완료:** 생성된 Transaction ID를 반환합니다.

### 📋 Use Case A-03: 잔액 조회 (Get Account Balance)

- **목표:** 특정 계좌의 최신 상태를 반환한다.
- **Logic Flow:**
    - 단순 조회(Read) 작업이므로 락을 걸지 않고 현재 스냅샷을 반환합니다.

---

## 3. Data Schema Guidelines (데이터 모델링 가이드)

코드는 아니지만, DB 테이블 설계 시 반드시 지켜야 할 속성입니다.

**A. 계좌 (Accounts)**

| **속성(Attribute)** | **설명 및 제약조건** |
| --- | --- |
| **ID** | `TSID` (Long). Primary Key. |
| **Balance** | `Decimal(19, 4)`. 현재 잔액. 절대 `Float/Double` 사용 금지. |
| **Currency** | `String(3)`. 통화 코드. |
| **Version** | `Long`. 동시성 제어용 버전 (보조 수단). |

**B. 거래 헤더 (Ledger Transactions)**

| **속성(Attribute)** | **설명 및 제약조건** |
| --- | --- |
| **ID** | `TSID` (Long). 거래 고유 번호. |
| **Occurred At** | `Timestamp` (Instant). 거래 발생 시간 (UTC 기준). |
| **Description** | 거래에 대한 설명. |

**C. 거래 상세 (Ledger Entries) - 복식부기 기록**

| **속성(Attribute)** | **설명 및 제약조건** |
| --- | --- |
| **Transaction ID** | 상위 거래 헤더의 ID (Foreign Key). |
| **Account ID** | 자금이 변동된 계좌의 ID. |
| **Amount** | `Decimal(19, 4)`. 변동 금액. (양수=입금/대변, 음수=출금/차변). |
| **Type** | 입금(Credit) 또는 출금(Debit) 구분. |

> 핵심 제약: 하나의 Transaction ID로 묶인 모든 Amount의 합은 DB 저장 시점에 반드시 0이어야 함.
>

---

## 4. Policy & Edge Cases (정책 및 예외 처리)

### 🛑 동시성 제어 (Concurrency Strategy)

- **정책:** **비관적 락 (Pessimistic Write Lock)**
- **이유:** 금융 원장은 데이터의 **최종 일관성**보다 **즉각적인 정합성**이 중요합니다. 동시에 100건의 이체가 몰려도 단 1원도 틀리면 안 되므로, 성능을 약간 희생하더라도 확실한 데이터 보호를 위해 `Select ... For Update` 방식을 채택합니다.
- **데드락 방지:** 다수의 계좌를 동시에 잠글 때는 반드시 **ID 순서대로(예: 작은 ID부터 큰 ID 순)** 잠금(Lock)을 획득해야 합니다.

### 🛑 불변성 (Immutability)

- **정책:** **Append Only**
- **내용:** 한번 기록된 `Ledger Entry`와 `Transaction`은 **절대 수정(`UPDATE`)하거나 삭제(`DELETE`)할 수 없습니다.**
- **수정 방법:** 오기입이나 취소가 필요한 경우, 반대 부호를 가진 새로운 정정 트랜잭션(역분개)을 생성하여 잔액을 원복시켜야 합니다.

### 🛑 금액 처리 (Money Handling)

- **정책:** 모든 금액 연산은 `BigDecimal` 기반의 전용 객체(`Money`)를 통해서만 수행합니다.
- **반올림:** 이자 계산 등 나눗셈이 필요할 때는 **Banker's Rounding (Half-Even)** 정책을 기본으로 합니다.

---

## 5. Definition of Done (완료 조건)

이 모듈이 완성되었다고 판단하기 위한 체크리스트입니다.

- [ ]  **기능 구현:** 계좌 생성, 입/출금(원장 기록), 잔액 조회가 명세대로 동작하는가?
- [ ]  **정합성 검증:** A계좌에서 B계좌로 이체 시, `Entry` 테이블에 `+금액`, `금액` 두 줄이 정확히 생성되는가?
- [ ]  **동시성 테스트:** 동시에 동일 계좌에 100건의 입출금 요청을 보냈을 때, 최종 잔액이 정확한가? (Race Condition 해결 확인)
- [ ]  **예외 처리:** 잔액 부족 시 트랜잭션이 롤백되고, 데이터가 변경되지 않은 상태로 유지되는가?

---

**[PM의 코멘트]**
이 기획서는 코드가 아닌 **"동작과 규칙"**을 정의하고 있습니다. 개발 구현 시에는 `common` 모듈의 `Money`, `Tsid` 컴포넌트를 활용하여 이 규칙을 강제해주십시오.

# 🚀 Phase 1: Member B - The Orchestrator (Spec Only) -서윤님

> Module: Transfer Service (송금 및 이체 요청 관리)
Role: 사용자 요청의 진입점(Entry Point). 중복 요청을 걸러내고, 유효한 요청만 원장(Ledger)으로 전달하는 지휘자.
Dependencies: Core Ledger Service (API 호출), Redis (Idempotency Key 저장)
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[이체 요청]** 사용자는 내 계좌에서 타인의 계좌(또는 내 다른 계좌)로 자금을 이체할 수 있어야 합니다.
- **[중복 방지]** 네트워크 불안정으로 인해 '송금' 버튼을 여러 번 누르더라도, 시스템은 단 **한 번만** 이체를 수행해야 합니다 (Exactly-Once Semantics).
- **[내역 조회]** 사용자는 자신이 요청한 이체의 성공/실패 여부와 진행 상태를 확인할 수 있어야 합니다.

### 1.2 Business Value

- **멱등성(Idempotency):** 금융 시스템에서 가장 빈번한 사고인 "이중 송금(Double Spending)"을 원천 차단하여 고객 신뢰를 확보하고 보상 비용을 절감합니다.
- **요청 문맥(Context) 보존:** 원장(Ledger)은 "결과(숫자)"만 기록하지만, 이체 서비스는 "누가, 왜, 어떤 환경에서" 보냈는지에 대한 문맥을 기록하여 CS 대응 및 이상 거래 탐지(FDS)의 기초 데이터를 제공합니다.

---

## 2. Detailed Specifications (상세 명세)

시스템이 수행해야 할 핵심 기능을 **Use Case** 단위로 정의합니다.

### 📋 Use Case B-01: 이체 요청 (Request Transfer)

- **목표:** 중복 요청을 방어하고, 유효한 요청에 대해서만 원장 서비스(Member A)를 호출하여 자금을 이동시킨다.
- **Input Data:**
    - `Idempotency Key` (Header, 필수): 클라이언트가 생성한 UUID.
    - `From Account ID`, `To Account ID`: 출금/입금 계좌.
    - `Amount`: 이체 금액 (Money).
    - `Description`: 적요.
- **Logic Flow:**
    1. **멱등성 검사 (The Gate):**
        - 요청 헤더의 `Idempotency Key`와 `User ID`를 조합하여 Key-Value Store(Redis)를 조회합니다.
        - **Case A (성공 기록 있음):** 이미 처리된 요청이므로, 새로운 로직 수행 없이 저장된 "성공 응답"을 즉시 반환합니다.
        - **Case B (진행 중):** "현재 처리 중입니다"라는 `409 Conflict` 에러를 반환하여 중복 실행을 막습니다.
        - **Case C (처음):** 다음 단계로 진행하며, 키를 `PROCESSING` 상태로 등록합니다 (TTL 설정 필수).
    2. **유효성 검증 (Validation):**
        - 출금 계좌와 입금 계좌가 동일한지 확인합니다 (Self-Transfer 허용 여부 정책에 따름).
        - 금액이 양수(`isPositive`)인지 확인합니다.
    3. **요청 기록 (Persistence):**
        - `transfer_orders` 테이블에 요청 정보를 `PENDING` 상태로 저장합니다. (PK는 `TSID` 사용).
    4. **원장 실행 (Sync Call):**
        - Member A(`Core Ledger`)의 트랜잭션 API를 동기(Sync)로 호출합니다.
    5. **결과 처리 (Finalize):**
        - **성공 시:** DB 상태를 `SUCCESS`로 업데이트하고, Redis에 결과 캐싱 후 성공 응답 반환.
        - **실패 시:** DB 상태를 `FAILED`로 업데이트(실패 사유 포함)하고, Redis 키 삭제(또는 실패 상태 캐싱) 후 에러 반환.

### 📋 Use Case B-02: 이체 상태 조회 (Get Transfer Status)

- **목표:** 특정 이체 요청의 현재 상태를 확인한다.
- **Input Data:** `Transfer ID`
- **Logic Flow:**
    - `transfer_orders` 테이블을 조회하여 현재 상태(`PENDING`, `SUCCESS`, `FAILED`)를 반환합니다.
    - 타임아웃 등으로 응답을 못 받은 클라이언트가 폴링(Polling) 할 때 사용됩니다.

---

## 3. Data Schema Guidelines (데이터 모델링 가이드)

Member B는 원장(잔액)을 소유하지 않습니다. 오직 **"요청(Order)"**을 관리합니다.

### A. 이체 요청서 (Transfer Orders)

| 속성(Attribute) | 설명 및 제약조건 |
| --- | --- |
| **ID** | `TSID` (Long). PK. |
| **Idempotency Key** | `String`. **Unique Index** (User ID와 복합 유니크 권장). |
| **Sender ID** | `Long`. 요청자(User) ID. |
| **From / To Account** | `Long`. 계좌 ID들. |
| **Amount** | `Decimal(19, 4)`. `Money` 타입 매핑. |
| **Status** | `String`. (`PENDING`, `SUCCESS`, `FAILED`). |
| **Reason** | `String`. 실패 시 에러 메시지 기록. |
| **Created At** | `Instant`. 요청 시각 (UTC). |

---

## 4. Policy & Edge Cases (정책 및 예외 처리)

### 🛑 멱등성 전략 (Idempotency Strategy)

- **키 유효기간 (TTL):** 멱등성 키는 영구 저장할 필요가 없습니다. Redis에 **최소 24시간** 설정하여, 하루가 지난 중복 요청은 새로운 요청으로 간주하거나 DB 조회로 넘깁니다.
- **키 생성 주체:** 반드시 **클라이언트(Front/Mobile)**가 생성해서 보내야 합니다. 서버가 생성하면 재시도 시 키가 달라져 의미가 없습니다.

### 🛑 트랜잭션 정합성 (Transaction Consistency) - Phase 1 한계

- **상황:** `Core Ledger` 호출 후 응답을 받기 전에(Read Timeout) `Transfer Service`가 죽는다면?
    - Ledger는 이체를 성공했으나, Transfer DB는 `PENDING`으로 남을 수 있습니다.
- **대응 (Phase 1):**
    - **Short Timeout:** Ledger 호출 타임아웃을 짧게 가져갑니다.
    - **Polling Guide:** 타임아웃 발생 시 클라이언트에게 `504 Gateway Timeout`을 주되, "실패가 아닌 알 수 없음"임을 명시하고 조회를 유도합니다.
    - *(참고: 완벽한 해결은 Phase 2의 Saga Pattern 및 Reconciliation Batch에서 다룹니다.)*

### 🛑 자기 자신에게 이체 (Loopback)

- 실수로 출금 계좌와 입금 계좌를 똑같이 입력하는 경우, 불필요한 트랜잭션 수수료와 리소스 낭비를 막기 위해 **Service Layer에서 즉시 차단**합니다.

---

## 5. Definition of Done (완료 조건)

- [ ]  **API 구현:** `POST /transfer` 및 `GET /transfer/{id}` API가 명세대로 동작하는가?
- [ ]  **멱등성 검증:** 동일한 `Idempotency Key`로 2번 요청했을 때,
    - 1번째: 정상 이체 실행 (Member A 호출).
    - 2번째: 이체 로직 실행 없이, 1번째와 동일한 결과 반환 확인.
- [ ]  **상태 동기화:** Member A(Ledger)가 잔액 부족으로 실패(`Result.Failure`) 응답을 주었을 때, `transfer_orders`에 `FAILED` 및 `실패 사유`가 정확히 기록되는가?
- [ ]  **동시성 방어:** 동시에 동일한 키로 요청이 들어왔을 때 `409 Conflict` 등으로 적절히 방어하는가? (Redis Lock 활용)

**[PM의 코멘트]**
Member B는 Phase 2에서 **비동기(Kafka) 기반의 Saga Pattern**으로 고도화될 예정입니다.
하지만 Phase 1에서는 **"HTTP 동기 호출 + Redis 멱등성"** 구조를 완벽하게 마스터하는 것이 목표입니다. 이 기본기가 없으면 비동기는 재앙이 됩니다.

# 🚀 Phase 1: Member C - The Gatekeeper (Spec Only) - 김준호

> Module: Identity & Auth Service (인증, 인가 및 회원 관리)
Role: 모든 요청의 진입점에서 "누구인가(Authentication)"를 증명하고, 시스템 내에서 사용되는 유저 컨텍스트(CurrentUser)를 제공.
Base Context: User Domain Model, SecurityConfig
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[회원 가입]** 사용자는 이메일과 비밀번호, 실명 정보를 통해 서비스에 가입할 수 있어야 합니다.
- **[로그인/인증]** 사용자는 등록된 정보로 로그인하여, 시스템을 이용할 수 있는 보안 토큰(JWT)을 발급받아야 합니다.
- **[내 정보 관리]** 사용자는 자신의 이메일 등 개인정보를 수정하거나 탈퇴(비활성화)할 수 있어야 합니다.

### 1.2 Business Value

- **보안성(Security):** 모든 API 요청은 "인증된 사용자"만 수행할 수 있어야 하며, 비밀번호 등 민감 정보는 DB 관리자도 볼 수 없도록 암호화되어야 합니다.
- **준법 감시(Compliance):** 금융 서비스의 필수 요건인 KYC(Know Your Customer)를 위해, 사용자의 신원 정보는 무결하게 관리되어야 하며, PII(개인식별정보)는 분리 보관 또는 암호화되어야 합니다.
- **확장성(Stateless):** 세션 서버 없이 토큰 기반으로 인증을 처리하여, 트래픽 폭주 시에도 서버를 수평 확장(Scale-out)할 수 있어야 합니다.

---

## 2. Detailed Specifications (상세 명세)

시스템이 수행해야 할 핵심 기능을 **Use Case** 단위로 정의합니다. 이미 정의된 `UseCase` 인터페이스를 구현하는 로직의 명세입니다.

### 📋 Use Case C-01: 회원 가입 (Create User)

- **목표:** 새로운 사용자 엔티티를 생성하고, 안전하게 저장한다.
- **Input Data:** `Email`, `Password`, `Name`.
- **Logic Flow:**
    1. **중복 검사:** 입력된 이메일(`Email`)이 이미 존재하는지 확인합니다. 중복 시 `AlreadyExists` 에러 반환.
    2. **비밀번호 해싱 (Security):** 평문 비밀번호는 절대 저장하지 않습니다. `BCrypt` 또는 `Argon2` 알고리즘을 사용하여 Salt와 함께 해싱(Hashing) 처리합니다.
    3. **PII 암호화 (Privacy):** 주민등록번호나 전화번호 같은 민감 정보가 있다면, DB 저장 전 **양방향 암호화(AES-256)**를 수행합니다.
    4. **저장:** 초기 상태를 `ACTIVE`로 설정하여 저장합니다.
    5. **이벤트 발행:** `UserCreated` 이벤트를 발행하여, 타 서비스(예: 웰컴 쿠폰 지급)가 비동기로 반응할 수 있게 합니다.

### 📋 Use Case C-02: 로그인 및 토큰 발급 (Login)

- **목표:** 자격 증명을 검증하고, API 접근 권한인 Access Token을 발급한다.
- **Input Data:** `Email`, `Password`.
- **Logic Flow:**
    1. **사용자 조회:** 이메일로 사용자를 조회합니다. 없거나 상태가 `DELETED/BLOCKED`라면 실패 처리합니다.
    2. **비밀번호 검증:** 입력된 비밀번호를 해싱하여 저장된 해시값과 일치하는지 비교합니다.
    3. **토큰 생성:**
        - **Access Token:** 짧은 만료 시간(예: 30분). `Sub=UserId`, `Role=USER` 등의 클레임 포함.
        - **Refresh Token:** 긴 만료 시간(예: 2주). DB나 Redis에 저장하여 탈취 시 강제 만료(Revoke)가 가능하도록 관리.
    4. **반환:** 두 토큰을 클라이언트에게 반환.

### 📋 Use Case C-03: 인증 필터링 (Authentication Filter)

- **목표:** 모든 API 요청의 헤더를 검사하여 유효한 사용자인지 판단한다.
- **Logic Flow (Middleware):**
    1. **헤더 추출:** `Authorization: Bearer {Token}` 헤더를 파싱합니다.
    2. **서명 검증:** 토큰이 위변조되지 않았는지 비밀키로 검증합니다.
    3. **만료 검사:** 토큰의 유효기간(`exp`)이 지났는지 확인합니다.
    4. **Context 주입:** 검증 성공 시, `CurrentUser` 객체를 생성하여 `ThreadLocal` 또는 `SecurityContext`에 저장합니다. 이후 Member A, B 서비스는 이 객체를 통해 "누가 요청했는지"를 알 수 있습니다.

---

## 3. Data Schema Guidelines (데이터 모델링 가이드)

`UserJpaEntity` 설계를 위한 가이드입니다.

### A. 사용자 (Users)

| 속성(Attribute) | 설명 및 제약조건 |
| --- | --- |
| **ID** | `TSID` (Long). PK. 외부 노출용 식별자. |
| **Email** | `Varchar`. **Unique Index**. 로그인 ID로 사용. |
| **Password** | `Varchar`. 해싱된 문자열 (절대 평문 저장 금지). |
| **Name** | `Varchar`. 사용자 실명. |
| **Status** | `Enum`. `ACTIVE` (정상), `LOCKED` (잠김), `DELETED` (탈퇴). |
| **Role** | `Enum`. `USER`, `ADMIN`. 권한 관리용. |

---

## 4. Policy & Edge Cases (정책 및 예외 처리)

### 🛑 PII (개인식별정보) 보호 정책

- **DB 저장 시:** 비밀번호는 **단방향 해시**, 전화번호/주민번호는 **양방향 암호화**가 필수입니다.
- **로그 남길 시:** 애플리케이션 로그(Log file)에 이메일이나 실명이 그대로 찍히지 않도록 **마스킹(Masking)** 처리해야 합니다 (예: `te***@email.com`).

### 🛑 인증 상태 관리 (Stateless vs Stateful)

- **Access Token:** 철저히 **Stateless**로 처리하여 DB 조회를 최소화합니다.
- **Refresh Token:** 보안을 위해 **Stateful**하게 관리(Redis/DB)합니다. 사용자가 "모든 기기에서 로그아웃" 버튼을 누르면, 서버에 저장된 Refresh Token을 삭제하여 재발급을 막아야 합니다.

### 🛑 중복 가입 방지 (Race Condition)

- 아주 짧은 시간에 동일 이메일로 가입 요청이 2건 들어올 경우를 대비해, 애플리케이션 로직 외에도 **DB Level의 Unique Constraint**가 반드시 설정되어야 합니다.

---

## 5. Definition of Done (완료 조건)

- [ ]  **기능 구현:** 회원가입, 로그인, 내 정보 조회, 정보 수정 API가 명세대로 동작하는가?
- [ ]  **보안 검증:** DB를 직접 조회했을 때 비밀번호가 해싱되어 있어 육안으로 식별 불가능한가?
- [ ]  **인증 연동:** 로그인 후 발급받은 토큰을 헤더에 넣고 Member A(잔액 조회)나 Member B(이체) API를 호출했을 때, `CurrentUser`가 정상적으로 주입되어 요청이 성공하는가?
- [ ]  **예외 처리:** 만료된 토큰이나 위조된 토큰으로 요청 시 `401 Unauthorized`가 명확히 반환되는가?