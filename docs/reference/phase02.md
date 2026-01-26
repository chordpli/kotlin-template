**[Phase 2 Wrap-up]**

1. **Member A (Accountant):** 동시성 제어 및 보상 트랜잭션.
2. **Member B (Orchestrator):** Saga 패턴을 통한 분산 트랜잭션 관리.
3. **Member C (Gatekeeper):** 비동기 감사 및 Transactional Messaging (Outbox).

# 🚀 Phase 2: Member A - The Accountant (Advanced)

> Module: Core Ledger Service (심화)
Theme: High Concurrency & Distributed Consistency
Key Challenge: "10만 건의 동시 요청이 와도 데드락(Deadlock) 없이 처리하고, 외부 실패 시 깔끔하게 롤백(보상)해야 한다."
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[동시성 제어]** 시스템은 인기 있는 상품 판매나 기부금 모금처럼 특정 계좌에 입금 요청이 폭주하는 상황(Hot Account)에서도 데이터 깨짐이나 DB 멈춤 없이 잔액을 갱신해야 합니다.
- **[보상 트랜잭션]** 이체 과정 중 타 은행이나 타 서비스에서 오류가 발생했을 때, 이미 차감된 잔액을 원상 복구(Rollback)하는 '취소 거래'를 수행할 수 있어야 합니다.

### 1.2 Business Value

- **시스템 안정성:** 데이터베이스의 락(Lock) 점유 시간을 최소화하여 전체 시스템의 처리량(Throughput)을 유지합니다.
- **결과적 정합성(Eventual Consistency):** 분산 환경(MSA)에서는 즉시 롤백(`@Transactional`)이 불가능하므로, **"보상 트랜잭션(Saga Compensation)"**을 통해 최종적으로 장부가 맞아떨어지게 만듭니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case A-04: 보상 트랜잭션 (Compensate Transaction)

> **Member B(Orchestrator)**가 Saga 롤백을 요청할 때 호출됩니다.
>
- **목표:** 특정 거래(`Original Transaction ID`)를 상쇄하는 역분개(Reverse Entry)를 생성한다.
- **Input Data:**
    - `Original Transaction ID` (취소할 거래의 ID)
    - `Reason` (취소 사유)
- **Logic Flow:**
    1. **원거래 조회:** `Original Transaction ID`로 기존 `Ledger Transaction`과 `Entries`를 조회합니다.
    2. **멱등성 검사:** 이미 해당 거래에 대한 '취소 거래'가 존재하는지 확인합니다. 있다면 성공으로 간주하고 종료합니다.
    3. **역분개 생성:**
        - 기존 Entry가 `Amount: -10,000`이었다면, `Amount: +10,000`인 새로운 Entry를 메모리에 생성합니다.
        - 기존 Entry가 `Amount: +10,000`이었다면, `Amount: -10,000`을 생성합니다.
    4. **실행 (Execution):** `UC-A02 (원장 기록)` 로직을 재사용하여 역분개 데이터를 저장하고 잔액을 갱신합니다.
    5. **Link:** 신규 Transaction에 `Original Transaction ID`를 참조(Reference)로 남겨 추적 가능하게 합니다.

### 📋 Use Case A-05: 동시성 제어 및 데드락 방지 (Advanced Locking)

> 기능이라기보다 UC-A02의 내부 로직 강화입니다.
>
- **목표:** 다수 계좌 간 이체 시 발생할 수 있는 교착 상태(Deadlock)를 원천 차단한다.
- **Logic Flow:**
    1. **ID 정렬 (Sorting):** 거래에 참여하는 계좌가 `[Acct_B, Acct_A]` 순서로 들어오더라도, 시스템 내부에서는 반드시 **ID 오름차순**(`[Acct_A, Acct_B]`)으로 정렬합니다.
    2. **순차적 락 (Ordered Locking):** 정렬된 순서대로 `SELECT ... FOR UPDATE`를 수행합니다.
        - *효과:* 모든 트랜잭션이 A를 잡고 B를 잡으려 하므로, 서로 꼬리를 무는 Circular Wait(데드락 조건)이 발생하지 않습니다.
    3. **타임아웃 설정 (Lock Timeout):** DB 락 획득 대기 시간을 `3초` 내외로 설정(`NOWAIT` or `SKIP LOCKED` 아님)하여, 무한 대기하는 스레드가 없도록 합니다.

---

## 3. Data Schema Enhancements (데이터 스키마 고도화)

분산 트랜잭션 지원을 위해 테이블 구조를 보강합니다.

### A. 거래 헤더 확장 (Ledger Transactions)

| Field | Type | Description |
| --- | --- | --- |
| `reference_id` | `BigInt` | 외부(Member B)에서 생성한 `Transfer ID` 또는 `Saga ID`. (중복 처리 방지용) |
| `original_tx_id` | `BigInt` | (Nullable) 이 거래가 '취소' 거래일 경우, 원본 거래의 ID를 기록. |
| `category` | `Varchar` | `NORMAL` (일반), `COMPENSATION` (보상/취소). |

---

## 4. Policy & Edge Cases (CRITICAL)

### 🛑 Optimistic vs Pessimistic 구분 정책

- **계좌 잔액 (`Balance`):** **무조건 Pessimistic Lock**을 사용합니다.
    - *이유:* 잔액 갱신은 충돌 빈도가 높고, 충돌 시 재시도(Retry) 비용보다 대기(Wait) 비용이 쌉니다.
- **계좌 속성 (`Name`, `Status`):** **Optimistic Lock (`@Version`)**을 사용합니다.
    - *이유:* 계좌주 이름 변경이나 상태 변경은 빈번하지 않으므로, 락 없이 버전 체크만으로 충분합니다.

### 🛑 멱등성 (Idempotency) 강화

- **문제:** Member B(Saga)가 네트워크 타임아웃으로 인해 동일한 '출금 요청'을 두 번 보낼 수 있습니다.
- **해결:** `Ledger Transaction` 테이블의 `reference_id`에 **Unique Index**를 걸어야 합니다.
    - 동일한 `reference_id`(Member B의 Transfer ID)로 들어온 요청은 DB 레벨에서 튕겨내야 중복 출금을 막을 수 있습니다.

---

## 5. Definition of Done (DoD)

- [ ]  **보상 로직:** `Compensate Transaction` API를 호출하면, 잔액이 정확히 원복되고 '취소 거래' 기록이 남는가?
- [ ]  **데드락 테스트:** 스레드 10개를 생성하여, 5개는 (A->B), 5개는 (B->A)로 동시에 이체 시킬 때 데드락 없이 모든 거래가 처리되는가? (ID 정렬 로직 검증)
- [ ]  **멱등성 테스트:** 동일한 `reference_id`를 가진 거래 요청을 2회 연속 보냈을 때, 두 번째 요청은 `AlreadyProcessed` 에러로 거절되는가?

**[PM의 코멘트]**
Member A는 이제 단순 장부 기록원이 아니라, **분산 트랜잭션의 신뢰할 수 있는 참여자(Participant)**가 되어야 합니다. 특히 `reference_id`를 통한 중복 방지와 `보상 트랜잭션`은 Member B가 마음 놓고 Saga를 돌릴 수 있는 기반이 됩니다.

# 🚀 Phase 2: Member B - The Orchestrator (Saga Manager)

> Module: Transfer Service (이체 및 트랜잭션 관리)
Theme: Distributed Transactions & Resilience
Key Challenge: "돈은 빠져나갔는데 입금이 안 되는 '미아 자금' 상황을 0%로 만든다."
Base Architecture: Saga Pattern (Orchestration-based), Async Messaging (Kafka)
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[비동기 이체]** 사용자가 이체 요청을 하면, 시스템은 "처리 접수됨"을 즉시 응답하고 백그라운드에서 안전하게 이체를 수행합니다.
- **[자동 복구]** 이체 도중 수취인 계좌가 닫혀있거나 네트워크 오류가 발생하면, 시스템은 자동으로 출금된 금액을 원상 복구(Rollback/Compensation)해야 합니다.
- **[진행 상황 알림]** 사용자는 '송금 시작 -> 출금 완료 -> 입금 대기 -> 완료'의 단계를 실시간(또는 조회)으로 확인할 수 있어야 합니다.

### 1.2 Business Value

- **사용자 경험(UX) 개선:** 원장 서비스(Member A)나 외부 은행망이 느려도, 사용자는 멈춤 없이 앱을 사용할 수 있습니다 (Non-blocking).
- **데이터 정합성 보장:** MSA 환경에서 가장 어려운 "분산 트랜잭션"을 Saga 패턴으로 해결하여, 서비스 간 데이터 불일치를 시스템 레벨에서 방지합니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case B-03: 사가 오케스트레이션 (Execute Transfer Saga)

> 핵심: 이체 프로세스를 Saga Step 단위로 쪼개고, 중앙에서 상태를 관리합니다. 이미 구축된 infrastructure-saga 모듈을 활용합니다.
>
- **Saga Flow Design (Happy Path):**
    1. **Step 1: 출금 (Debit)** -> Member A 호출 (Sync/Async).
    2. **Step 2: 입금 (Credit)** -> Member A(타행일 경우 외부망) 호출.
    3. **Step 3: 알림 (Notify)** -> Member C(Notification) 호출.
    4. **Completion:** 트랜잭션 성공 확정.
- **Compensation Logic (Unhappy Path):**
    - **Step 2(입금) 실패 시:** 즉시 **Step 1의 보상 트랜잭션(입금/환불)**을 실행하여 상태를 원복합니다.
    - **Saga 상태:** `STARTED` -> `ABORTING` -> `ABORTED`로 전이됨.
- **Internal Logic:**
    1. **Saga 시작:** `SagaExecution` 레코드를 생성하고 `STARTED` 상태로 기록합니다.
    2. **단계 실행:** 각 Step을 순차적으로 실행하며, 결과(`SUCCESS/FAILED`)를 `SagaStepExecution` 테이블에 기록합니다.
    3. **장애 감지:** 특정 Step에서 `Exception` 발생 시, 역순으로 정의된 `compensate()` 로직을 실행합니다.

### 📋 Use Case B-04: 비동기 결과 처리 (Async Result Handling)

- **목표:** Saga의 최종 성공/실패 결과를 클라이언트에게 전달한다.
- **Flow:**
    1. **Polling Endpoint:** 클라이언트는 `GET /transfer/{id}`를 통해 주기적으로 Saga의 상태(`PROCESSING`, `SUCCESS`, `FAILED`)를 조회합니다.
    2. **Websocket/Push (Optional):** Kafka의 `TransferCompleted` 이벤트를 구독하여, 클라이언트에게 실시간 푸시를 보냅니다.

---

## 3. Data Schema Enhancements (Saga Persistence)

Member B는 이제 비즈니스 데이터(`transfer_orders`) 외에 **"트랜잭션의 상태"**를 관리하는 인프라 테이블을 운용해야 합니다.

### A. Saga Execution (사가 실행 이력)

| Field | Type | Description |
| --- | --- | --- |
| `id` | `UUID/TSID` | Saga 고유 ID. |
| `type` | `Varchar` | 사가 종류 (예: `TRANSFER_SAGA`). |
| `status` | `Enum` | `STARTED`, `COMPLETED`, `ABORTED` (롤백 완료). |
| `current_step` | `Varchar` | 현재 실행 중인 단계 이름. |
| `payload` | `JSON` | 이체 요청 데이터 스냅샷 (복구용). |

### B. Saga Step Execution (단계별 실행 이력)

| Field | Type | Description |
| --- | --- | --- |
| `execution_id` | `FK` | 상위 Saga ID. |
| `step_name` | `Varchar` | 단계명 (예: `DEBIT_SENDER`). |
| `status` | `Enum` | `STARTED`, `COMPLETED`, `FAILED`, `COMPENSATED`. |
| `failure_reason` | `Text` | 실패 시 에러 메시지/Stacktrace. |

> Note: 이 스키마는 infrastructure 모듈의 SagaExecutionJpaEntity, SagaStepExecutionJpaEntity를 그대로 사용하면 됩니다.
>

---

## 4. Policy & Edge Cases (CRITICAL)

### 🛑 피벗 트랜잭션 (Pivot Transaction)

- **정의:** **"돌이킬 수 없는 지점"**입니다. (예: 타행으로 돈을 쏘는 외부 API 호출)
- **정책:** Pivot 단계 이전에는 자유롭게 보상(Rollback)이 가능하지만, Pivot 단계가 성공한 이후에는 절대 롤백할 수 없습니다.
    - *전략:* 타행 이체(Pivot)가 성공했다면, 이후 내부 에러(예: 알림 실패)가 발생하더라도 전체 트랜잭션을 실패 처리하지 않고, 알림만 재시도(Retry)하거나 무시합니다.

### 🛑 좀비 사가 (Zombie Saga) 처리

- **상황:** Member B 서버가 배포/장애로 인해 Saga 도중에 죽어버려, DB에는 `STARTED` 상태로 영원히 남는 경우.
- **해결:** `SagaRecoveryProcessor` (별도 스케줄러)가 주기적으로 `UpdatedAt`이 오래된 `STARTED` 사가를 조회하여, 마지막 실패 지점부터 **재시도(Retry)**하거나 **강제 보상(Compensate)**을 수행해야 합니다.

### 🛑 결과적 일관성 시간차

- 사용자에게 "이체 완료"를 보여주는 시점은 언제인가?
    - **엄격한 모드:** 모든 Saga가 끝난 후 (UX 느림).
    - **낙관적 모드:** 요청 접수 시점에 "처리 중" 표시 후, 완료 시 푸시 알림 (권장).

---

## 5. Definition of Done (DoD)

- [ ]  **Saga 구현:** `Debit` -> `Credit` 순서로 이어지는 Saga Orchestrator가 구현되었는가?
- [ ]  **롤백 테스트:** `Credit` 단계에서 강제로 예외를 발생시켰을 때, `Debit` 단계의 **보상 트랜잭션(환불)**이 자동으로 실행되어 잔액이 복구되는가?
- [ ]  **인프라 연동:** `SagaExecution` 및 `Step` 테이블에 트랜잭션 상태가 실시간으로 기록되는가?
- [ ]  **복구(Recovery) 테스트:** Saga 실행 도중 앱을 강제 종료하고 재시작했을 때, 중단된 Saga가 다시 실행되거나 정리되는가?

**[PM의 코멘트]**
Phase 2의 Member B는 기술적으로 가장 복잡도가 높습니다. 특히 **"실패했을 때 깔끔하게 치우는 능력(Compensation)"**이 개발 실력을 가르는 척도가 될 것입니다. 제공된 `infrastructure/saga` 패키지의 코드를 십분 활용하여 안정적인 구조를 잡아주십시오.

# 🚀 Phase 2: Member C - The Gatekeeper (Audit & Observability)

> Module: Audit & Notification Service (감사 로그 및 추적)
Theme: Observability & Compliance
Key Challenge: "메인 비즈니스 로직(이체 속도)을 느리게 하지 않으면서, 모든 중요 행위를 빠짐없이 기록한다."
Base Context: infrastructure-kafka, infrastructure-audit
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[감사 로그]** 시스템 관리자나 컴플라이언스 팀은 "누가, 언제, 무엇을, 어떻게" 변경했는지에 대한 변경 이력을 조회할 수 있어야 합니다.
- **[분산 추적]** 개발자는 고객의 요청이 어떤 서비스들을 거쳐 처리되었는지(Trace), 어디서 병목이나 에러가 발생했는지 하나의 ID로 추적할 수 있어야 합니다.
- **[신뢰성 있는 이벤트]** 이체 완료나 정보 수정 같은 중요 이벤트는 DB 트랜잭션과 함께 안전하게 발행되어야 합니다 (Transactional Messaging).

### 1.2 Business Value

- **법적 대응력:** 금융권 필수 요건인 "비부인 방지(Non-repudiation)"를 위해, 데이터 조작 행위를 별도의 불변 저장소에 기록합니다.
- **운영 효율성:** 장애 발생 시 로그를 뒤지는 시간을 수 십분에서 수 초로 단축하여 MTTR(Mean Time To Recovery)을 개선합니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case C-04: 비동기 감사 로그 (Async Audit Logging)

> 핵심: 메인 트랜잭션의 성능을 저하시키지 않기 위해 "Fire-and-Forget" 방식이 아닌, "Transactional Outbox" 또는 "Async Listener" 패턴을 사용합니다.
>
- **Trigger:** 계좌 이체, 비밀번호 변경, 사용자 정보 수정 등 중요 도메인 이벤트 발생 시.
- **Input Data:** `ActorID` (수행자), `Action` (행위), `Target` (대상), `Payload` (변경 내용 JSON).
- **Logic Flow:**
    1. **Event Publishing:** 도메인 로직 수행 후, `SpringEventPublisher`를 통해 `AuditEvent`를 내부 발행합니다.
    2. **Async Listener:** `@Async`가 적용된 `AuditEventListener`가 이벤트를 수신합니다.
    3. **Persistence:** `AuditLogRepository`를 통해 별도의 `audit_logs` 테이블(또는 Audit 서비스의 DB)에 저장합니다.
    4. *(Optional Phase 3)*: ELK 스택이나 별도 로그 서버로 Kafka 전송.

### 📋 Use Case C-05: 트랜잭션 아웃박스 (Transactional Outbox)

> 문제: DB에는 이체 내역을 저장했는데, Kafka로 '이체 완료' 이벤트를 보내기 전에 서버가 죽는다면? (데이터 불일치)
해결: DB 저장과 이벤트 저장을 하나의 트랜잭션으로 묶습니다.
>
- **Mechanism:** `infrastructure` 모듈의 Outbox 기능을 사용합니다.
- **Logic Flow:**
    1. **Command Execution:** 이체 로직 수행 (DB Update).
    2. **Outbox Save:** 동일 트랜잭션 내에서 `outbox_events` 테이블에 발행할 이벤트를 `PENDING` 상태로 Insert.
    3. **Commit:** DB 트랜잭션 커밋. (이 시점에 비즈니스 데이터와 이벤트 데이터가 동시에 확정됨).
    4. **Relay (Poller):** 별도의 스레드(`OutboxProcessor`)가 `outbox_events` 테이블을 폴링하여, `PENDING`된 이벤트를 Kafka로 발행하고 상태를 `PUBLISHED`로 변경합니다.

---

## 3. Data Schema Guidelines (Audit & Outbox)

이미 `infrastructure` 모듈에 구현된 엔티티를 사용합니다.

### A. 감사 로그 (Audit Logs)

| Field | Type | Description |
| --- | --- | --- |
| `id` | `TSID` | PK. |
| `actor_id` | `Varchar` | 행위자 ID (User ID). |
| `action` | `Varchar` | 행위 종류 (예: `USER_UPDATE`, `TRANSFER_REQUEST`). |
| `target_id` | `Varchar` | 대상 리소스 ID. |
| `payload` | `Text/JSON` | 변경 전/후 데이터 스냅샷. |
| `created_at` | `Instant` | 발생 시각. |
| `trace_id` | `Varchar` | 분산 추적 ID (MDC에서 추출). |

### B. 아웃박스 이벤트 (Outbox Events)

| Field | Type | Description |
| --- | --- | --- |
| `id` | `UUID` | PK. |
| `aggregate_type` | `Varchar` | 도메인 타입 (예: `TRANSFER`). |
| `aggregate_id` | `Varchar` | 도메인 ID. |
| `payload` | `JSON` | 이벤트 내용. |
| `status` | `Enum` | `PENDING`, `PUBLISHED`. |

---

## 4. Policy & Edge Cases (CRITICAL)

### 🛑 Trace ID 전파 (Distributed Tracing)

- **정책:** 모든 HTTP 요청 헤더(`X-Request-ID` or `traceparent`)와 Kafka 메시지 헤더에는 **Trace ID**가 포함되어야 합니다.
- **구현:** `Filter`나 `Interceptor` 레벨에서 ID를 생성/추출하여 `MDC (Mapped Diagnostic Context)`에 넣고, 로그 저장 시 이 ID를 함께 기록해야 합니다. 그래야 `grep`으로 전체 흐름을 볼 수 있습니다.

### 🛑 아웃박스 재발행 (At-Least-Once)

- **상황:** Kafka로 메시지를 보냈는데 ACK를 못 받아서, `OutboxProcessor`가 동일 메시지를 또 보낼 수 있습니다.
- **대응:** Consumer(Member B, Notification 등)는 반드시 **멱등성(Idempotency)**을 가져야 합니다. `infrastructure-kafka`의 `IdempotentConsumer`를 활용하여 중복 이벤트를 걸러내십시오.

---

## 5. Definition of Done (DoD)

- [ ]  **감사 로그:** 사용자 정보를 수정했을 때, `audit_logs` 테이블에 변경 전/후 데이터가 JSON 형태로 잘 저장되는가?
- [ ]  **비동기 검증:** 감사 로그 저장이 1초 지연되더라도, 사용자 API 응답은 즉시(수 ms 내) 반환되는가? (`@Async` 동작 확인)
- [ ]  **아웃박스 동작:** `OutboxRepository.save()` 후 트랜잭션이 커밋되면, `OutboxProcessor`가 이를 감지하여 Kafka 토픽으로 메시지를 쏘는가?
- [ ]  **장애 복구:** Kafka 브로커를 잠시 껐다가 켰을 때, `PENDING` 상태로 쌓여있던 아웃박스 이벤트들이 순차적으로 발행되는가?