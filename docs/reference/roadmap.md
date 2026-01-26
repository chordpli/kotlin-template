# Virtual Banking Core - Phased Roadmap

## 🚀 Phase 1: Foundation (도메인 모델링과 정합성의 기초)

> 목표: "분산 환경을 논하기 전에, 단일 서비스 내에서 금융 도메인 규칙을 100% 준수하는 로직을 완성한다."
>

### 👤 Member A: The Accountant (원장 관리자)

- **Module:** `Core Ledger Service` (계좌 및 원장 관리)
- **Goal:** **"소수점 오차 없는 완벽한 장부 설계"**
- **Key Challenge:**
    - **BigDecimal & Rounding:** 부동소수점(`Float/Double`) 사용을 원천 차단하고, 금융권 표준 반올림 정책을 구현합니다.
    - **Double-Entry Bookkeeping:** 단순 잔액 변경(`UPDATE`)이 아닌, 차변(Debit)과 대변(Credit)의 합이 항상 0이 되는 복식부기 스키마를 설계합니다.
    - **Immutability:** 한번 기록된 장부(Ledger Entry)는 절대 수정되지 않는 'Append-only' 구조를 만듭니다.
- **Description:** 계좌(Account)와 거래내역(Transaction)의 기본 모델을 설계하고, 원자성(Atomicity)이 보장되는 입/출금 API를 구현합니다.

### 👤 Member B: The Orchestrator (이체 조정자)

- **Module:** `Transfer Service` (이체 요청 관리)
- **Goal:** **"멱등성(Idempotency)이 보장된 요청 처리"**
- **Key Challenge:**
    - **Idempotency Strategy:** 네트워크 타임아웃 등으로 클라이언트가 송금 버튼을 여러 번 눌렀을 때, 중복 이체를 막는 `Idempotency Key` 검증 로직을 설계합니다.
    - **TSID Generation:** DB의 Auto-increment를 사용하지 않고, 분산 환경에서 시간 순 정렬이 가능한 Unique ID(`TSID`) 생성 전략을 수립합니다.
- **Description:** 송금 요청 데이터를 받아 유효성을 검증(Validation)하고, 원장 서비스(Member A)를 호출하여 자금을 이동시키는 기본적인 동기(Sync) 로직을 우선 구현합니다.

### 👤 Member C: The Gatekeeper (고객 및 인증 관리자)

- **Module:** `Identity & Auth Service` (인증 및 보안)
- **Goal:** **"보안성과 성능을 모두 잡은 시스템의 관문"**
- **Key Challenge:**
    - **PII Protection:** DB가 털려도 개인정보(주민번호, 전화번호 등)가 유출되지 않도록 강력한 암호화 및 마스킹(Masking) 전략을 수립합니다.
    - **Stateless Auth:** 서버 세션 대신 `JWT`를 활용한 무상태 인증 구조를 설계하고, `Refresh Token Rotation` 등 보안 강화책을 마련합니다.
- **Description:** 회원 가입/로그인 기능을 구현하고, 모든 API 요청의 최전방(Gateway)에서 토큰을 검증하여 하위 서비스에 '인증된 사용자 컨텍스트'를 주입합니다.

---

## ⚡ Phase 2: Architecture (분산 환경과 데이터 무결성)

> 목표: "서비스가 분리되었을 때 필연적으로 발생하는 데이터 불일치 문제를 해결하고, 대규모 트래픽을 견딜 수 있는 구조로 진화한다." (가장 난이도가 높은 구간)
>

### 👤 Member A: The Accountant

- **Module:** `Concurrency Control` (동시성 제어 심화)
- **Goal:** **"동시 접속자 10만 명 상황에서의 데이터 사수"**
- **Key Challenge:**
    - **Locking Strategy:** `Pessimistic Lock`(비관적 락)과 `Optimistic Lock`(낙관적 락)의 장단점을 분석하고, 상황에 맞는 락 전략을 적용합니다.
    - **Hot Account Handling:** 법인 계좌나 모금 계좌처럼 초당 수천 건의 입금이 몰리는 'Hot Account' 상황에서 DB 데드락을 피하는 큐잉(Queuing) 등의 기법을 고민합니다.
- **Description:** 단순 기능 구현을 넘어, 극한의 동시성 테스트(Stress Test)를 수행하며 데이터 정합성이 깨지지 않음을 증명합니다.

### 👤 Member B: The Orchestrator

- **Module:** `Transfer Saga` (분산 트랜잭션)
- **Goal:** **"실패해도 데이터는 깨지지 않는다 (Saga Pattern)"**
- **Key Challenge:**
    - **Saga Pattern (Choreography):** 이체 과정 중 일부 서비스가 실패했을 때, 이미 수행된 트랜잭션을 취소하는 '보상 트랜잭션(Compensating Transaction)'을 구현합니다.
    - **Event Driven Architecture:** Kafka를 도입하여 `TransferInitiated`, `TransferFailed` 같은 이벤트를 발행하고 구독하는 비동기 구조로 전환합니다.
- **Description:** 기존의 동기식 이체 로직을 비동기 이벤트 기반으로 리팩토링하여, 서비스 간 결합도를 낮추고 '결과적 일관성(Eventual Consistency)'을 달성합니다.

### 👤 Member C: The Gatekeeper

- **Module:** `Audit & Notification` (비동기 감사 및 알림)
- **Goal:** **"메인 로직을 방해하지 않는 추적과 기록"**
- **Key Challenge:**
    - **Event Sourcing (Lite):** 중요한 보안 행위나 변경 사항을 Kafka 메시지로 받아 별도의 감사 로그(Audit Log) 저장소에 비동기로 기록합니다.
    - **Distributed Tracing:** 서비스 A → B → C로 이어지는 복잡한 호출 흐름을 한눈에 파악할 수 있도록 `OpenTelemetry`나 `Zipkin/Jaeger`를 도입하여 `Trace ID`를 전파합니다.
- **Description:** 이체 알림 발송이나 보안 로그 저장이 송금 속도(Latency)에 영향을 주지 않도록, 비동기 파이프라인(Producer-Consumer)을 구축합니다.

---

## 🛡️ Phase 3: Resilience & Operations (안정성과 운영)

> 목표: "실제 운영 환경에서 발생할 수 있는 장애 상황(네트워크 단절, 외부 시스템 다운)을 대비하고, 시스템의 회복 탄력성을 확보한다."
>

### 👤 Member A: The Accountant

- **Module:** `Settlement & Batch` (정산 및 마감)
- **Goal:** **"하루의 끝을 맞추는 대사(Reconciliation) 작업"**
- **Key Challenge:**
    - **Batch Processing:** 대용량 트랜잭션 데이터를 효율적으로 집계하여 일계표(Daily Balance)를 생성하는 배치 잡(Batch Job)을 구현합니다.
    - **Snapshot Strategy:** 이벤트 로그가 너무 많아질 경우를 대비해, 특정 시점의 상태를 저장하는 스냅샷 전략을 수립하여 조회 성능을 최적화합니다.
- **Description:** 실시간 트랜잭션 외에, 은행의 전통적인 '마감' 업무를 구현하여 시스템 데이터의 최종 검증을 수행합니다.

### 👤 Member B: The Orchestrator

- **Module:** `Resilience Engineering` (회복 탄력성)
- **Goal:** **"외부 시스템 장애 격리 (Circuit Breaker)"**
- **Key Challenge:**
    - **Circuit Breaker:** 원장 서비스(Member A)나 외부 은행망이 응답하지 않을 때, 무한 대기하지 않고 즉시 차단하여 전체 시스템의 스레드 고갈을 방지합니다.
    - **Retry Policy:** 단순 재시도가 아닌, `Exponential Backoff`(지수 백오프)와 `Jitter`를 적용한 똑똑한 재시도 전략을 수립합니다.
- **Description:** 서비스 장애가 전체 시스템의 셧다운으로 이어지지 않도록 차단벽(Bulkhead) 패턴과 서킷 브레이커를 적용하여 안정성을 높입니다.

### 👤 Member C: The Gatekeeper

- **Module:** `FDS (Fraud Detection System)` (이상 거래 탐지)
- **Goal:** **"나쁜 놈들은 입구에서 막는다"**
- **Key Challenge:**
    - **Rate Limiting:** 특정 IP나 유저가 비정상적으로 많은 요청을 보낼 때(DDoS, Brute Force), Redis를 활용해 실시간으로 차단합니다.
    - **Rule Engine:** "1분 내 비밀번호 5회 오류", "새벽 3시 고액 송금 시도" 같은 보안 룰을 유연하게 적용할 수 있는 엔진을 구현합니다.
- **Description:** 정상적인 유저의 경험을 해치지 않으면서, 이상 징후를 실시간으로 탐지하고 방어하는 보안 레이어를 완성합니다.