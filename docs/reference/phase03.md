# 🚀 Phase 3: Member A - The Accountant (Settlement)

> Module: Settlement & Batch Service (정산 및 마감)
Theme: Reconciliation & Data Archive
Key Challenge: "24시간 멈추지 않는 원장 속에서, 특정 시점(00:00)의 잔액을 어떻게 확정할 것인가?"
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[일계표 생성]** 시스템은 매일 자정(00:00 UTC), 전날 발생한 모든 거래를 집계하여 계좌별 '일일 마감 잔액'을 확정해야 합니다.
- **[대사(Reconciliation)]** 시스템은 "전일 잔액 + 총 입금액 - 총 출금액 = 현재 잔액" 공식이 성립하는지 전수 검사하여, 데이터 불일치를 탐지해야 합니다.
- **[스냅샷]** 거래 내역이 수억 건 쌓이더라도 빠른 조회를 위해, 매일의 잔액 상태를 별도 스냅샷으로 저장해야 합니다.

### 1.2 Business Value

- **회계 감사 대응:** "2025년 1월 1일 기준 A 고객의 잔액은 얼마였습니까?"라는 질문에, 수억 건의 로그를 뒤지지 않고 즉시 대답할 수 있습니다.
- **오류 조기 발견:** 실시간 로직의 버그로 인해 1원의 오차가 발생하더라도, 다음날 아침 배치(Batch)가 돌 때 즉시 적발하여 사고 확산을 막습니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case A-06: 일일 잔액 대사 (Daily Reconciliation Job)

> Batch Job으로 구현하며, 온라인 트래픽이 적은 새벽 시간대에 실행합니다.
>
- **Trigger:** 매일 01:00 AM (UTC) Cron Job.
- **Logic Flow:**
    1. **Target Selection:** 활성화된 모든 계좌 ID를 스트리밍으로 읽어옵니다 (Paging/Cursor).
    2. **Calculation (In-Memory):**
        - `전일 마감 잔액` (Snapshot에서 조회)
        - `+ 금일 입금 합계` (Ledger Entry에서 `Sum` 조회)
        - `금일 출금 합계` (Ledger Entry에서 `Sum` 조회)
        - `= 계산된 기말 잔액`
    3. **Verification:** `계산된 기말 잔액` vs `실제 DB 현재 잔액` 비교.
    4. **Action:**
        - **일치 시:** `daily_balance_snapshots` 테이블에 오늘 날짜의 마감 잔액 저장.
        - **불일치 시:** `Alert System`으로 **"Critical Error: Balance Mismatch"** 알림 발송 (사람의 개입 필요).

### 📋 Use Case A-07: 거래내역 이관 (Data Archiving)

> Performance: 메인 DB(ledger_entries)가 너무 비대해지지 않도록 관리합니다.
>
- **Policy:** 생성된 지 1년이 지난 거래 내역은 `Cold Storage` (별도 DB 또는 S3/Hadoop)로 옮기고, 메인 DB에서는 삭제(또는 파티셔닝 분리)합니다.
- **Constraint:** 아카이빙 된 데이터도 느리지만 조회가 가능해야 합니다 (별도 API 제공).

---

## 3. Data Schema Guidelines (Snapshot)

### A. 일별 잔액 스냅샷 (Daily Balance Snapshots)

| Field | Type | Description |
| --- | --- | --- |
| `id` | `TSID` | PK. |
| `account_id` | `TSID` | 계좌 ID. |
| `reference_date` | `Date` | 기준 일자 (예: 2026-01-11). |
| `closing_balance` | `Decimal` | 마감 잔액. |
| `total_credit` | `Decimal` | 당일 총 입금액. |
| `total_debit` | `Decimal` | 당일 총 출금액. |
| `created_at` | `Instant` | 생성 시각. |

---

## 4. Policy & Edge Cases (CRITICAL)

### 🛑 24/7 무중단 마감 (Non-Blocking Closing)

- **문제:** 은행 문을 닫고(점검 시간) 마감하면 쉽지만, 우리는 24시간 서비스입니다. 배치가 도는 동안에도 이체는 계속됩니다.
- **해결:**
    - 배치는 **"00:00:00"** 시점까지의 데이터만 조회 조건(`WHERE occurred_at < '2026-01-12T00:00:00Z'`)으로 쿼리합니다.
    - 00:00:01에 들어온 이체는 내일 마감 데이터에 포함되므로, 실시간 서비스 중단 없이 대사가 가능합니다.

### 🛑 대용량 처리 (Chunk Processing)

- **전략:** 계좌가 1,000만 개라면 한 번에 메모리에 올릴 수 없습니다. `Spring Batch`의 **Chunk-Oriented Processing**을 사용하여 1,000개 단위로 끊어서 읽고(Read), 계산하고(Process), 저장(Write)해야 합니다.

---

## 5. Definition of Done (DoD)

- [ ]  **Batch Job 구현:** `Spring Batch` 등을 사용하여 대사 로직이 구현되었는가?
- [ ]  **정합성 검증:** 테스트로 임의로 DB 데이터를 조작(잔액 +100원 수정)한 뒤 배치를 돌렸을 때, **"불일치 알림"**이 발생하는가?
- [ ]  **성능 검증:** 대량의 데이터(10만 건 이상)를 처리할 때 `OutOfMemory` 없이 완료되는가?

**[PM의 코멘트]**
Member A는 이것으로 "기록(Record) -> 동시성(Concurrency) -> 마감(Settlement)"으로 이어지는 원장 시스템의 라이프사이클을 완성했습니다.

# 🚀 Phase 3: Member B - The Orchestrator (Resilience)

> Module: Transfer Service (Resilience & Stability Enhancement)
Theme: Failure Isolation & Recovery
Key Challenge: "외부 은행망이 다운되어도 우리 앱은 쾌적해야 한다. (Fail Fast, Recover Fast)"
Base Context: infrastructure-redis, infrastructure-kafka (Retries)
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[장애 격리]** 사용자는 타 은행 점검 시간이나 장애 상황에서도, 우리 은행 내부 서비스(조회 등)를 지연 없이 이용할 수 있어야 합니다.
- **[똑똑한 재시도]** 일시적인 네트워크 깜빡임으로 이체가 실패할 경우, 시스템이 알아서(백그라운드에서) 안전하게 재시도를 수행하여 성공시켜야 합니다.
- **[대기열 관리]** 트래픽이 폭주할 때, 무작정 요청을 받아 서버가 뻗는 대신 "현재 대기 중입니다"라는 안내와 함께 유량(Flow)을 조절해야 합니다.

### 1.2 Business Value

- **시스템 생존성:** 특정 서비스의 장애가 전체 시스템의 Thread Pool 고갈로 이어지는 '동반 자살'을 방지합니다.
- **고객 신뢰:** "먹통"이 되는 경험 대신, "지금은 어렵지만 잠시 후 처리해 드릴게요"라는 명확한 피드백을 주어 불쾌감을 최소화합니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case B-05: 서킷 브레이커 (Circuit Breaker)

> 핵심: "안 될 놈은 빨리 포기한다." 응답 없는 서비스에 계속 요청을 보내 리소스를 낭비하지 않습니다.
>
- **Target:** Member A (Ledger) 호출 구간, External Bank Gateway 호출 구간.
- **Logic Flow:**
    1. **감시 (Monitoring):** 최근 10초간 요청 실패율이 50%를 넘거나, 응답 시간이 3초 이상인 요청이 10회 이상 발생했는지 감시합니다.
    2. **차단 (Open):** 임계치 초과 시 회로를 'Open' 합니다. 이후 들어오는 요청은 실제 호출 없이 즉시 `ServiceUnavailable` 예외를 던집니다 (Fail Fast).
    3. **반만 열기 (Half-Open):** 30초 후 회로를 'Half-Open' 상태로 변경하고, 요청 1개를 시범적으로 통과시킵니다.
    4. **복구 (Closed):** 시범 요청이 성공하면 회로를 닫고(Closed) 정상화합니다. 실패하면 다시 Open 상태를 유지합니다.

### 📋 Use Case B-06: 지수 백오프 재시도 (Exponential Backoff Retry)

> 문제: 단순 while 루프 재시도는 복구된 서버를 다시 죽이는(DDoS) 원인이 됩니다.
>
- **Trigger:** 네트워크 타임아웃(`ConnectTimeout`) 등 일시적 오류(Transient Error) 발생 시.
- **Logic Flow:**
    1. **1차 시도:** 실패.
    2. **대기 (Backoff):** `BaseTime * 2^attempt` 공식 적용. (예: 1초 -> 2초 -> 4초 -> 8초 대기).
    3. **Jitter (무작위성):** 모든 클라이언트가 동시에 재시도하는 것을 막기 위해, 대기 시간에 ±100ms의 랜덤 값을 더합니다.
    4. **Give Up:** 최대 5회 시도 후에도 실패하면 최종 실패 처리하고 `Dead Letter Queue (DLQ)`로 보냅니다.

### 📋 Use Case B-07: 차단벽 패턴 (Bulkhead Pattern)

> 비유: 배의 선실 하나에 물이 차도 다른 선실은 안전해야 합니다.
>
- **Strategy:** Thread Pool 분리.
    - `Pool-A (Internal)`: 내부 이체용 (빠름, 안정적).
    - `Pool-B (External)`: 타행 이체용 (느림, 불안정).
- **Effect:** 타행 이체 요청이 몰려 스레드가 다 잠겨도(Blocking), 내부 이체는 별도의 스레드 풀에서 쾌적하게 처리됩니다.

---

## 3. Configuration & Policy (설정 및 정책)

### 🛑 타임아웃 정책 (Strict Timeouts)

- **Connection Timeout:** 1초. (연결 자체가 안 되면 즉시 포기)
- **Read Timeout:** 3초. (금융망 표준 응답 시간을 고려하되, 무한 대기 금지)
- **Saga Timeout:** 전체 트랜잭션이 30초 내에 완료되지 않으면, 진행 중이던 Step을 중단하고 보상 트랜잭션(Rollback)을 시작합니다.

### 🛑 폴백 (Fallback) 전략

- 서킷 브레이커가 열렸을 때(Open) 사용자에게 무엇을 보여줄 것인가?
    - **조회:** "현재 잔액 정보를 가져올 수 없습니다. (캐시된 데이터 표시)"
    - **이체:** "은행 시스템 점검 중입니다. 잠시 후 다시 시도해주세요." (무리하게 큐에 쌓지 않고 거절)

---

## 4. Infrastructure Guidelines

`resilience4j` 라이브러리나 `Spring Cloud CircuitBreaker`를 활용합니다. 상태 관리는 인메모리(각 인스턴스별) 또는 Redis(분산 환경 공유)를 선택할 수 있으나, Phase 3에서는 **인메모리** 방식으로 각 인스턴스가 독립적으로 방어하도록 설계합니다.

```yaml
resilience4j:
  circuitbreaker:
    instances:
      ledgerService:
        failureRateThreshold: 50
        waitDurationInOpenState: 10000 # 10s
        permittedNumberOfCallsInHalfOpenState: 3
```

## 5. Definition of Done (DoD)

- [ ]  **서킷 브레이커 테스트:** Member A 서버를 강제로 끄거나 지연시켰을 때, Member B가 즉시 에러(Fail Fast)를 반환하며 스레드가 쌓이지 않는 것을 확인했는가?
- [ ]  **재시도 검증:** 간헐적으로 실패하는 API를 Mocking 하여, 지수 백오프(1초, 2초, 4초...) 간격으로 재시도가 일어나는지 로그로 확인했는가?
- [ ]  **벌크헤드 검증:** 외부 이체 API에 지연을 주어 스레드를 고갈시켜도, 내부 이체 API는 정상적으로 호출되는가?
- [ ]  **DLQ 처리:** 재시도 한계 도달 시, 메시지가 유실되지 않고 Kafka DLQ 토픽으로 이동하는가?

[PM의 코멘트]
이것으로 Member B는 단순한 '전달자'가 아니라, 거친 파도 속에서도 중심을 잡는 '조타수'가 되었습니다. 이 Resilience 기능들은 운영팀이 밤잠을 설칠 일을 획기적으로 줄여줄 것입니다.

# 🚀 Phase 3: Member C - The Gatekeeper (FDS & Security)

> Module: FDS (Fraud Detection System) (이상 거래 탐지 및 방어)
Theme: Active Defense & Rule Engine
Key Challenge: "100만 명의 정상 유저를 방해하지 않으면서, 단 1명의 해커를 실시간으로 잡아낸다."
Base Context: infrastructure-redis (Rate Limiting), infrastructure-kafka (Async Analysis)
>

## 1. Feature Definition (기능 정의)

### 1.1 User Story

- **[계정 보호]** 사용자가 비밀번호를 연속으로 틀리거나 평소와 다른 환경에서 접속할 경우, 시스템은 자동으로 계정을 잠그거나 추가 인증을 요구해야 합니다.
- **[공격 방어]** 특정 IP나 기기에서 비정상적으로 많은 요청(DDoS, Brute Force)이 들어오면, 시스템은 이를 감지하고 즉시 차단해야 합니다.
- **[실시간 감지]** "새벽 3시에 1,000만 원 이체"와 같은 의심스러운 거래 패턴이 발생하면, 관리자에게 즉시 알림이 가야 합니다.

### 1.2 Business Value

- **자산 손실 방지:** 보이스피싱이나 계정 탈취로 인한 금전적 피해를 사전에 차단합니다.
- **서비스 가용성 확보:** 악성 봇(Bot) 트래픽을 걸러내어, 실제 고객들이 쾌적하게 이용할 수 있는 리소스를 확보합니다.

---

## 2. Detailed Specifications (상세 명세)

### 📋 Use Case C-06: 동적 속도 제한 (Dynamic Rate Limiting)

> 도구: Redis의 INCR, EXPIRE 또는 Lua Script를 활용한 Token Bucket 알고리즘.
>
- **Target:** 로그인 API, 이체 요청 API.
- **Logic Flow:**
    1. **Key 생성:** `RATE_LIMIT:{IP}:{API_PATH}` (예: `RATE_LIMIT:192.168.1.1:/login`).
    2. **카운팅:** 요청이 올 때마다 Redis 카운터를 1 증가시킵니다.
    3. **검사 (Decision):**
        - "1분에 10회" 임계치를 초과했는가?
        - **Yes:** `429 Too Many Requests` 에러를 반환하고, `blocklist:{IP}`에 등록하여 1시간 동안 원천 차단합니다.
        - **No:** 요청을 통과시킵니다.

### 📋 Use Case C-07: 룰 기반 탐지 엔진 (Rule-Based Engine)

> 구조: 여러 개의 보안 규칙(Rule)을 체인 형태로 연결하여 검사합니다 (Chain of Responsibility Pattern).
>
- **Trigger:** 로그인 시도 시, 이체 요청 시.
- **Rules Examples:**
    - **Rule A (Password Spraying):** 5분 내 5회 이상 비밀번호 오류 발생 시 -> 계정 잠금(`LOCKED` Status Update).
    - **Rule B (Time-Based):** 00:00 ~ 05:00 사이에 500만 원 이상 이체 시 -> '의심 거래' 경고 알림 발송.
    - **Rule C (Velocity):** 10분 이내에 동일 수취인에게 3회 이상 송금 시 -> 일시적 이체 제한.
- **Action:** 탐지된 건에 대해 `Blocking`, `Logging`, `Step-Up Auth`(추가 인증 요구) 중 하나의 조치를 취합니다.

---

## 3. Data Schema Guidelines (Security Logs)

FDS는 탐지 이력을 별도로 저장하여 추후 분석(Forensic)에 사용해야 합니다.

### A. 의심 활동 로그 (Suspicious Activities)

| Field | Type | Description |
| --- | --- | --- |
| `id` | `TSID` | PK. |
| `user_id` | `Long` | (Nullable) 식별된 유저 ID. |
| `ip_address` | `Varchar` | 요청자 IP. |
| `device_id` | `Varchar` | 기기 식별값. |
| `risk_level` | `Enum` | `HIGH`, `MEDIUM`, `LOW`. |
| `rule_name` | `Varchar` | 탐지된 룰 이름 (예: `Login_Fail_Excess`). |
| `action_taken` | `Varchar` | 조치 내용 (예: `BLOCKED`). |

### B. 차단 목록 (Blacklist)

| Field | Type | Description |
| --- | --- | --- |
| `value` | `Varchar` | 차단 대상 값 (IP, Email, DeviceID). |
| `type` | `Enum` | `IP`, `USER_ID`, `DEVICE`. |
| `reason` | `Text` | 차단 사유. |
| `expires_at` | `Instant` | 차단 만료 시각 (영구 차단일 경우 Null). |

---

## 4. Policy & Edge Cases (CRITICAL)

### 🛑 오탐(False Positive) 대응 정책

- **상황:** 정상 유저가 비밀번호를 깜빡해서 5번 틀렸는데 영구 정지된다면? -> 민원 폭주.
- **정책:**
    - **임시 차단:** 첫 탐지 시에는 "10분간 로그인 제한" 등 **Temporary Lock**을 겁니다.
    - **해제 프로세스:** 본인 인증(이메일/SMS)을 거치면 즉시 해제될 수 있는 'Self-Service Unblock' 기능을 제공해야 합니다. (Phase 3 범위에는 Backoffice 수동 해제만 포함해도 무방)

### 🛑 성능 영향 최소화 (Async Analysis)

- **원칙:** FDS 검사 때문에 로그인이나 이체가 느려지면 안 됩니다.
- **구현:**
    - **Blocking Rule:** 치명적인 룰(속도 제한 등)만 동기(Sync)로 Redis에서 빠르게 검사합니다.
    - **Analysis Rule:** 복잡한 패턴 분석(과거 이력 조회 등)은 Kafka로 이벤트를 발행하여 **비동기(Async)**로 검사하고, 사후에 제재를 가합니다.

---

## 5. Definition of Done (DoD)

- [ ]  **Rate Limiter:** `Redis`를 활용하여 1초에 100번 호출 시 `429` 에러가 반환되는가?
- [ ]  **Rule Engine:** 비밀번호 5회 오류 시 `UserStatus`가 `LOCKED`로 변경되고 로그인이 막히는가?
- [ ]  **블랙리스트:** 특정 IP를 블랙리스트 테이블에 넣었을 때, 해당 IP의 모든 요청이 거부되는가?
- [ ]  **경고 알림:** 고액 이체 등 설정된 룰에 걸렸을 때, 슬랙(Slack)이나 로그로 경고 메시지가 남는가?