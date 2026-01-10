# DDL Ground Rules

Kotlin Template 프로젝트의 데이터베이스 테이블 설계 규칙입니다.

---

## 기술 스택

| 항목 | 기술 |
|------|------|
| Database | PostgreSQL 15+ |
| ORM | Spring Data JPA + Hibernate |
| ID 전략 | TSID (Time-Sorted ID) - 애플리케이션 생성 |
| 동시성 제어 | Optimistic Locking (@Version) |
| Audit | Spring Data JPA Auditing |

---

## 1. Naming Conventions

### 1.1 테이블명
- **lower_snake_case** 사용
- 복수형 명사 권장
- 예: `users`, `payment_orders`, `consultation_requests`

### 1.2 컬럼명
- **lower_snake_case** 사용
- 예: `created_at`, `user_id`, `order_number`

### 1.3 Index 명명
- 형식: `idx_{table}_{column}`
- 복합 인덱스: `idx_{table}_{column1}_{column2}`
- 예: `idx_users_email`, `idx_orders_user_id_status`

> **주의**: 인덱스는 실제 쿼리 패턴이 확정된 후에만 추가합니다.

### 1.4 Unique Constraint 명명
- 형식: `{table}_{column}_key` 또는 `uk_{table}_{column}`
- 예: `users_email_key`, `uk_orders_order_number`

### 1.5 Foreign Key 컬럼 명명
- 기본: `{entity}_id`
- 역할 구분 필요시: `{role}_{entity}_id`
- 예: `user_id`, `wallet_id`, `requester_user_id`, `approver_user_id`

> **FK 규칙**:
> - FK 제약조건(FOREIGN KEY CONSTRAINT)은 **생성하지 않음** (애플리케이션 레벨에서 관리)
> - FK 컬럼에는 **인덱스를 기본 생성** (JOIN 성능 보장)

### 1.6 Enum Type 명명
- 형식: `{domain}_{name}_type`
- 예: `user_status_type`, `order_status_type`, `payment_method_type`

---

## 2. 공통 컬럼

### 2.1 필수 컬럼

모든 테이블에 아래 컬럼을 포함해야 합니다.

```sql
-- PK
id          BIGINT       NOT NULL,                      -- PK (TSID, 애플리케이션 생성)

-- 낙관적 락
version     BIGINT       NOT NULL DEFAULT 0,            -- 낙관적 락 버전

-- Audit
created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),        -- 생성일시 (UTC)
created_by  BIGINT       NOT NULL,                      -- 생성자 ID
updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),        -- 수정일시 (UTC)
updated_by  BIGINT       NOT NULL,                      -- 수정자 ID

-- Soft Delete
deleted_at  TIMESTAMPTZ  NULL,                          -- 삭제일시 (UTC)
deleted_by  BIGINT       NULL,                          -- 삭제자 ID

PRIMARY KEY (id)
```

| Column | Type | Nullable | Default | Description |
|--------|------|----------|---------|-------------|
| id | BIGINT | NOT NULL | - | Primary Key (TSID) |
| version | BIGINT | NOT NULL | 0 | 낙관적 락 버전 |
| created_at | TIMESTAMPTZ | NOT NULL | NOW() | 생성일시 (UTC) |
| created_by | BIGINT | NOT NULL | - | 생성자 ID |
| updated_at | TIMESTAMPTZ | NOT NULL | NOW() | 수정일시 (UTC) |
| updated_by | BIGINT | NOT NULL | - | 수정자 ID |
| deleted_at | TIMESTAMPTZ | NULL | NULL | 삭제일시 (Soft Delete) |
| deleted_by | BIGINT | NULL | NULL | 삭제자 ID |

> **Soft Delete 정책**: `deleted_at IS NOT NULL`인 레코드는 삭제된 것으로 간주합니다. 조회 시 `WHERE deleted_at IS NULL` 조건을 기본 적용합니다.

---

## 3. ID 전략 (TSID)

### 3.1 개요
- **TSID (Time-Sorted ID)**: 시간 순 정렬 가능한 64비트 고유 식별자
- 애플리케이션 레이어에서 생성 (DB AUTO_INCREMENT 미사용)
- 분산 환경에서 충돌 없이 생성 가능

### 3.2 특징
```
┌──────────────────────────────────────────────────────────────────┐
│                         TSID (64 bits)                           │
├──────────────────────────────────┬───────────────────────────────┤
│      Timestamp (42 bits)         │    Random/Counter (22 bits)   │
└──────────────────────────────────┴───────────────────────────────┘
```

- 시간순 정렬 가능 (인덱스 효율)
- UUID보다 짧음 (BIGINT로 저장)
- 생성 시점 추론 가능

### 3.3 DDL에서의 사용
```sql
-- AUTO_INCREMENT 사용하지 않음
id BIGINT NOT NULL,
PRIMARY KEY (id)

-- SERIAL 타입 사용하지 않음 (X)
-- id SERIAL PRIMARY KEY
```

---

## 4. 낙관적 락 (Optimistic Locking)

### 4.1 목적
동시 수정 충돌을 감지하여 데이터 무결성을 보장합니다.

### 4.2 동작 방식
```
1. User A: 엔티티 조회 (version = 0)
2. User B: 동일 엔티티 조회 (version = 0)
3. User A: 수정 후 저장 → 성공 (version = 1)
4. User B: 수정 후 저장 → 실패 (OptimisticLockException)
```

### 4.3 DDL
```sql
version BIGINT NOT NULL DEFAULT 0
```

### 4.4 JPA 매핑
```kotlin
@Version
@Column(nullable = false)
var version: Long = 0
    protected set
```

### 4.5 사용 시나리오
| 시나리오 | 낙관적 락 | 분산 락 |
|---------|----------|--------|
| 사용자 프로필 수정 | O | X |
| 재고 차감 | X | O |
| 좌석 예약 | X | O |
| 게시글 수정 | O | X |

---

## 5. COMMENT 규칙

### 5.1 PostgreSQL COMMENT 문법
```sql
-- 테이블 코멘트
COMMENT ON TABLE users IS '사용자';

-- 컬럼 코멘트
COMMENT ON COLUMN users.id IS '사용자 ID (PK, TSID)';
COMMENT ON COLUMN users.email IS '이메일 (Unique)';
COMMENT ON COLUMN users.user_id IS '사용자 ID (FK: users.id)';
```

### 5.2 코멘트 형식

| 유형 | 형식 | 예시 |
|------|------|------|
| PK | `{설명} (PK, TSID)` | `'사용자 ID (PK, TSID)'` |
| FK | `{설명} (FK: {table}.{column})` | `'사용자 ID (FK: users.id)'` |
| Unique | `{설명} (Unique)` | `'이메일 (Unique)'` |
| 일반 | `{설명}` | `'현재 잔액'` |
| Version | `낙관적 락 버전` | `'낙관적 락 버전'` |

---

## 6. 데이터 타입 규칙

### 6.1 숫자

| 용도 | PostgreSQL 타입 | 비고 |
|------|----------------|------|
| ID | `BIGINT` | TSID 저장 |
| 버전 | `BIGINT` | 낙관적 락 |
| 정수 | `INTEGER` | 일반 정수 |
| 금액 | `NUMERIC(15,2)` | 소수점 2자리 |
| 비율 | `NUMERIC(5,4)` | 소수점 4자리 |

### 6.2 문자열

| 용도 | PostgreSQL 타입 | 비고 |
|------|----------------|------|
| 짧은 문자열 | `VARCHAR(n)` | 이름, 코드 등 |
| 이메일 | `VARCHAR(255)` | - |
| URL | `VARCHAR(2048)` | - |
| UUID | `VARCHAR(36)` 또는 `UUID` | - |
| 긴 텍스트 | `TEXT` | 제한 없음 |

### 6.3 날짜/시간

| 용도 | PostgreSQL 타입 | Kotlin 타입 | 비고 |
|------|----------------|-------------|------|
| 날짜+시간 (기본) | `TIMESTAMPTZ` | `Instant` | **기본 선택** (UTC 저장) |
| 로컬 시간 | `TIMESTAMP` | `LocalDateTime` | 타임존 무관한 경우만 |
| 날짜만 | `DATE` | `LocalDate` | - |
| 시간만 | `TIME` | `LocalTime` | - |

> **시간 저장 원칙**: 모든 시간은 UTC 기준으로 저장합니다. `TIMESTAMPTZ` + `Instant` 조합을 기본으로 사용합니다.

### 6.4 기타

| 용도 | PostgreSQL 타입 | 비고 |
|------|----------------|------|
| Boolean | `BOOLEAN` | true/false |
| JSON | `JSONB` | 인덱싱 가능 |
| 바이너리 | `BYTEA` | - |

---

## 7. ENUM 규칙

### 7.1 PostgreSQL ENUM 생성
```sql
-- ENUM 타입 먼저 생성
CREATE TYPE user_status_type AS ENUM (
    'PENDING_VERIFICATION',
    'ACTIVE',
    'INACTIVE',
    'SUSPENDED',
    'DELETED'
);

-- 테이블에서 사용
CREATE TABLE users (
    ...
    status user_status_type NOT NULL DEFAULT 'PENDING_VERIFICATION',
    ...
);
```

### 7.2 ENUM 값 명명
- **UPPER_SNAKE_CASE** 사용
- 명확한 의미 전달
- 예: `PENDING_VERIFICATION`, `PAYMENT_COMPLETED`, `REFUND_REQUESTED`

### 7.3 공통 ENUM 패턴

```sql
-- 일반 상태
CREATE TYPE common_status_type AS ENUM ('ACTIVE', 'INACTIVE', 'DELETED');

-- 요청 상태
CREATE TYPE request_status_type AS ENUM (
    'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'
);

-- 결제 상태
CREATE TYPE payment_status_type AS ENUM (
    'PENDING', 'COMPLETED', 'FAILED', 'CANCELLED', 'REFUNDED'
);
```

### 7.4 JPA 매핑
```kotlin
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 30)
var status: UserStatus = UserStatus.PENDING_VERIFICATION
```

---

## 8. 테이블 DDL 템플릿

```sql
-- ENUM 타입 생성
CREATE TYPE {domain}_status_type AS ENUM ('STATUS1', 'STATUS2', 'STATUS3');

-- 테이블 생성
CREATE TABLE {table_name} (
    -- PK
    id              BIGINT          NOT NULL,

    -- FK 컬럼 (인덱스 필수, 제약조건 없음)
    {fk}_id         BIGINT          NOT NULL,

    -- 도메인 컬럼
    {column_name}   {type}          {nullable} {default},

    -- 상태
    status          {domain}_status_type NOT NULL DEFAULT 'STATUS1',

    -- 공통 컬럼 (필수)
    version         BIGINT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    created_by      BIGINT          NOT NULL,
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_by      BIGINT          NOT NULL,
    deleted_at      TIMESTAMPTZ     NULL,
    deleted_by      BIGINT          NULL,

    -- Keys
    PRIMARY KEY (id)
);

-- Unique Constraints (필요시)
ALTER TABLE {table_name} ADD CONSTRAINT {table_name}_{column}_key UNIQUE ({column});

-- FK 컬럼 인덱스 (필수)
CREATE INDEX idx_{table_name}_{fk}_id ON {table_name} ({fk}_id);

-- 추가 인덱스 (쿼리 패턴 확정 후)
CREATE INDEX idx_{table_name}_{column} ON {table_name} ({column});

-- Comments
COMMENT ON TABLE {table_name} IS '{테이블 설명}';
COMMENT ON COLUMN {table_name}.id IS '{테이블 설명} ID (PK, TSID)';
COMMENT ON COLUMN {table_name}.{fk}_id IS '{FK 설명} (FK: {ref_table}.id)';
COMMENT ON COLUMN {table_name}.version IS '낙관적 락 버전';
COMMENT ON COLUMN {table_name}.created_at IS '생성일시 (UTC)';
COMMENT ON COLUMN {table_name}.created_by IS '생성자 ID';
COMMENT ON COLUMN {table_name}.updated_at IS '수정일시 (UTC)';
COMMENT ON COLUMN {table_name}.updated_by IS '수정자 ID';
COMMENT ON COLUMN {table_name}.deleted_at IS '삭제일시 (UTC, Soft Delete)';
COMMENT ON COLUMN {table_name}.deleted_by IS '삭제자 ID';
```

---

## 9. 예시: users 테이블

### 9.1 DDL
```sql
-- ENUM 타입
CREATE TYPE user_status_type AS ENUM (
    'PENDING_VERIFICATION',
    'ACTIVE',
    'INACTIVE',
    'SUSPENDED',
    'DELETED'
);

-- 테이블
CREATE TABLE users (
    -- PK
    id              BIGINT              NOT NULL,

    -- 도메인 컬럼
    email           VARCHAR(255)        NOT NULL,
    first_name      VARCHAR(50)         NOT NULL,
    last_name       VARCHAR(50)         NOT NULL,
    status          user_status_type    NOT NULL DEFAULT 'PENDING_VERIFICATION',
    last_login_at   TIMESTAMPTZ         NULL,

    -- 공통 컬럼 (필수)
    version         BIGINT              NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    created_by      BIGINT              NOT NULL,
    updated_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_by      BIGINT              NOT NULL,
    deleted_at      TIMESTAMPTZ         NULL,
    deleted_by      BIGINT              NULL,

    PRIMARY KEY (id)
);

-- Constraints
ALTER TABLE users ADD CONSTRAINT users_email_key UNIQUE (email);

-- Indexes
CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_status ON users (status);

-- Comments
COMMENT ON TABLE users IS '사용자';
COMMENT ON COLUMN users.id IS '사용자 ID (PK, TSID)';
COMMENT ON COLUMN users.email IS '이메일 (Unique)';
COMMENT ON COLUMN users.first_name IS '이름';
COMMENT ON COLUMN users.last_name IS '성';
COMMENT ON COLUMN users.status IS '사용자 상태';
COMMENT ON COLUMN users.last_login_at IS '마지막 로그인 일시 (UTC)';
COMMENT ON COLUMN users.version IS '낙관적 락 버전';
COMMENT ON COLUMN users.created_at IS '생성일시 (UTC)';
COMMENT ON COLUMN users.created_by IS '생성자 ID';
COMMENT ON COLUMN users.updated_at IS '수정일시 (UTC)';
COMMENT ON COLUMN users.updated_by IS '수정자 ID';
COMMENT ON COLUMN users.deleted_at IS '삭제일시 (UTC, Soft Delete)';
COMMENT ON COLUMN users.deleted_by IS '삭제자 ID';
```

### 9.2 JPA Entity 매핑
```kotlin
@Entity
@Table(
    name = "users",
    indexes = [
        Index(name = "idx_users_email", columnList = "email", unique = true),
        Index(name = "idx_users_status", columnList = "status"),
    ],
)
@EntityListeners(AuditingEntityListener::class)
class UserJpaEntity(
    @Id
    @Column(updatable = false, nullable = false)
    val id: Long,

    @Column(nullable = false, unique = true)
    var email: String,

    @Column(nullable = false, length = 50)
    var firstName: String,

    @Column(nullable = false, length = 50)
    var lastName: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: UserStatus = UserStatus.PENDING_VERIFICATION,

    @Column
    var lastLoginAt: Instant? = null,
) {
    // Audit - 시간
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    // Audit - 주체
    @CreatedBy
    @Column(nullable = false, updatable = false)
    var createdBy: Long = 0
        protected set

    @LastModifiedBy
    @Column(nullable = false)
    var updatedBy: Long = 0
        protected set

    // Soft Delete
    @Column
    var deletedAt: Instant? = null

    @Column
    var deletedBy: Long? = null

    // 낙관적 락
    @Version
    @Column(nullable = false)
    var version: Long = 0
        protected set
}
```

> **AuditorAware 설정 필요**: `@CreatedBy`, `@LastModifiedBy`를 사용하려면 `AuditorAware<Long>` Bean을 등록해야 합니다.

---

## 10. 주의사항

### 10.1 필수 준수 사항
- **낙관적 락**: 모든 테이블에 `version` 컬럼 필수
- **TSID**: `AUTO_INCREMENT`/`SERIAL` 사용 금지
- **ENUM**: PostgreSQL `CREATE TYPE` 사용
- **Audit 컬럼**: `created_at`, `created_by`, `updated_at`, `updated_by` 필수
- **Soft Delete**: `deleted_at`, `deleted_by` 컬럼 필수
- **시간 타입**: `TIMESTAMPTZ` + `Instant` 조합 (UTC 저장)
- **FK 컬럼 인덱스**: FK 컬럼에는 반드시 인덱스 생성

### 10.2 금지 사항
- `FOREIGN KEY CONSTRAINT` 생성 금지 (애플리케이션 레벨에서 관리)
- `TIMESTAMP` 타입 사용 금지 (타임존 무관한 특수 케이스 제외)
- Hard Delete 금지 (`DELETE` 대신 `deleted_at` 설정)

### 10.3 권장 사항
- 추가 인덱스는 실제 쿼리 패턴 분석 후 결정
- 복합 인덱스는 카디널리티와 쿼리 패턴 고려

### 10.4 JPA 연동 체크리스트
- [ ] `@Version` 필드 추가
- [ ] `@CreatedDate`, `@LastModifiedDate` 설정
- [ ] `@CreatedBy`, `@LastModifiedBy` 설정
- [ ] `deletedAt`, `deletedBy` 필드 추가 (Soft Delete)
- [ ] `@Enumerated(EnumType.STRING)` 사용
- [ ] `@EntityListeners(AuditingEntityListener::class)` 추가
- [ ] `AuditorAware<Long>` Bean 등록
- [ ] ID는 도메인 레이어에서 TSID로 생성
- [ ] 모든 시간 필드는 `Instant` 타입 사용

---

## 변경 이력

| 버전 | 일자 | 변경 내용 |
|------|------|----------|
| 1.0 | 2026-01-10 | 초기 작성 (PostgreSQL, TSID, 낙관적 락 기반) |