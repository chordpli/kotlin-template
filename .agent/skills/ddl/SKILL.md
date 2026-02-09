---
name: ddl
description: "Designs database schema with Flyway migrations. Use when data model needs to be defined. Triggers: DDL 작성, 테이블 설계, 스키마 정의, 마이그레이션, DB 설계"
---

# DDL Skill (Database Schema)

데이터를 **어떻게 저장**할지 스키마를 설계합니다.

> ⚠️ **Ground Rule**: 이 프로젝트는 Flyway 마이그레이션 사용

**Core principle:** Schema drives domain.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 개발자 (백엔드) |
| **주요 독자** | 개발팀, DBA |
| **목적** | "데이터를 어떻게 저장하나?" - 스키마 설계 및 마이그레이션 |

## Quick Start

```bash
# 1. PRD에서 Entity 식별
cat docs/{domain}/{feature}/PRD.md | grep -i "entity\|table\|data"

# 2. 기존 스키마 확인
ls modules/domains/user/src/main/resources/db/migration/

# 3. DDL.md 작성
# 4. Flyway 마이그레이션 파일 생성
```

## 📥 이전 Skill에서 받을 정보

`/prd`에서 전달받아야 할 정보:
- `docs/{domain}/{feature}/PRD.md` 위치
- User Story에서 식별된 핵심 Entity 목록
- 데이터 저장/조회 요구사항
- 대상 도메인

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| 새 테이블 설계 | ✅ | - |
| 컬럼 추가/변경 | ✅ | - |
| 인덱스 설계 | ✅ | - |
| API 스펙 정의 | ❌ | `/techspec` |
| 코드 구현 | ❌ | `/implement` |

## DB 컨벤션

### 테이블 명명
```sql
-- ✅ CORRECT: snake_case, 복수형
users
verification_codes
user_profiles

-- ❌ WRONG
User          -- PascalCase
user          -- 단수형
userProfile   -- camelCase
```

### 컬럼 명명
```sql
-- ✅ CORRECT
id            -- PK는 항상 id
user_id       -- FK는 {table}_id
email         -- snake_case
created_at    -- 타임스탬프는 _at 접미사
is_active     -- boolean은 is_ 접두사
status        -- enum

-- ❌ WRONG
userId        -- camelCase
createdDate   -- Date 대신 _at
active        -- boolean에 is_ 없음
```

### ID 전략 (TSID)
```sql
-- TSID: 64-bit, time-sorted
id BIGINT PRIMARY KEY  -- NOT UUID
```

### 필수 컬럼
```sql
-- 모든 테이블에 필수
id          BIGINT PRIMARY KEY,
created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

-- Soft Delete 사용 시
deleted_at  TIMESTAMP NULL
```

## DDL.md 템플릿

```markdown
# DDL: [기능명]

## 1. Entity 목록

| Entity | 테이블명 | 설명 |
|--------|---------|------|
| VerificationCode | verification_codes | 인증 코드 |

## 2. 테이블 설계

### verification_codes

| 컬럼 | 타입 | 제약조건 | 설명 |
|------|------|---------|------|
| id | BIGINT | PK | TSID |
| user_id | BIGINT | FK, NOT NULL | 사용자 ID |
| code | VARCHAR(6) | NOT NULL | 6자리 인증 코드 |
| expires_at | TIMESTAMP | NOT NULL | 만료 시각 |
| verified_at | TIMESTAMP | NULL | 인증 완료 시각 |
| created_at | TIMESTAMP | NOT NULL | 생성 시각 |
| updated_at | TIMESTAMP | NOT NULL | 수정 시각 |

**인덱스**:
- `idx_verification_codes_user_id` (user_id)
- `idx_verification_codes_code` (code, expires_at)

**FK**:
- user_id → users(id)

## 3. Flyway 마이그레이션

**파일명**: `V{version}__{description}.sql`

```sql
-- V2__create_verification_codes_table.sql

CREATE TABLE verification_codes (
    id          BIGINT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    code        VARCHAR(6) NOT NULL,
    expires_at  TIMESTAMP NOT NULL,
    verified_at TIMESTAMP NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_verification_codes_user_id
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_verification_codes_user_id ON verification_codes(user_id);
CREATE INDEX idx_verification_codes_code ON verification_codes(code, expires_at);
```

## 4. JPA Entity 매핑

```kotlin
@Entity
@Table(name = "verification_codes")
class VerificationCodeJpaEntity(
    @Id
    val id: Long,

    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Column(nullable = false, length = 6)
    val code: String,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: Instant,

    @Column(name = "verified_at")
    val verifiedAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    val updatedAt: Instant = Instant.now(),
)
```

## 5. 다음 단계
→ `/techspec`으로 API 스펙 정의
```

## ✅ 완료 조건

```bash
# 1. DDL.md 존재 확인
test -f docs/{domain}/{feature}/DDL.md && echo "✅ DDL.md exists"

# 2. 필수 섹션 확인
grep -q "테이블 설계\|Table" docs/{domain}/{feature}/DDL.md && \
grep -q "Flyway\|migration" docs/{domain}/{feature}/DDL.md && \
echo "✅ Required sections exist"

# 3. 마이그레이션 파일 생성 확인 (선택)
ls modules/domains/{domain}/src/main/resources/db/migration/*.sql 2>/dev/null && \
echo "✅ Migration file created"
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/DDL.md && grep -q "CREATE TABLE" docs/{domain}/{feature}/DDL.md && echo "✅ READY FOR /techspec"
```

## 📋 Handoff Sign-off

다음 skill로 진행하기 전 체크:

- [ ] `DDL.md` 생성 완료
- [ ] Entity-테이블 매핑 테이블 포함
- [ ] 테이블 설계 (컬럼, 타입, 제약조건) 완료
- [ ] 필수 컬럼 포함 (id, created_at, updated_at)
- [ ] Flyway 마이그레이션 SQL 작성
- [ ] 인덱스 설계 (조회 패턴 기반)
- [ ] JPA Entity 매핑 코드 포함
- [ ] **Review**: FK 관계 및 데이터 무결성 확인

## 📤 다음 Skill로 전달

**`/techspec`에 전달할 정보:**
- `docs/{domain}/{feature}/DDL.md` 위치
- 테이블 스키마 정의
- Entity-테이블 매핑
- 대상 도메인

## 💡 예시: 이메일 인증 DDL

```markdown
# DDL: 이메일 인증

## 1. Entity 목록

| Entity | 테이블명 | 설명 |
|--------|---------|------|
| VerificationCode | verification_codes | 이메일 인증 코드 |

## 2. 테이블 설계

### verification_codes

| 컬럼 | 타입 | 제약조건 | 설명 |
|------|------|---------|------|
| id | BIGINT | PK | TSID |
| user_id | BIGINT | FK, NOT NULL | 사용자 |
| code | VARCHAR(6) | NOT NULL | 인증 코드 |
| type | VARCHAR(20) | NOT NULL | EMAIL_VERIFICATION |
| expires_at | TIMESTAMP | NOT NULL | 만료 시각 |
| verified_at | TIMESTAMP | NULL | 인증 시각 |
| created_at | TIMESTAMP | NOT NULL | 생성 시각 |
| updated_at | TIMESTAMP | NOT NULL | 수정 시각 |

**인덱스**:
- `idx_verification_codes_user_type` (user_id, type)
- `idx_verification_codes_code_expires` (code, expires_at)

## 3. Flyway 마이그레이션

```sql
-- V2__create_verification_codes_table.sql

CREATE TABLE verification_codes (
    id          BIGINT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    code        VARCHAR(6) NOT NULL,
    type        VARCHAR(20) NOT NULL,
    expires_at  TIMESTAMP NOT NULL,
    verified_at TIMESTAMP NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_verification_codes_user
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_verification_codes_user_type
    ON verification_codes(user_id, type);
CREATE INDEX idx_verification_codes_code_expires
    ON verification_codes(code, expires_at);
```

## 4. 다음 단계
→ `/techspec`으로 API 스펙 정의
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| Flyway 버전 충돌 | 이미 실행된 버전 | 새 버전 번호 사용, flyway_schema_history 테이블 확인 |
| FK 제약조건 실패 | 참조 테이블 미존재 | 마이그레이션 순서 확인, 의존 테이블 먼저 생성 |
| TSID 중복 | 동시 생성 | TsidGenerator.generate() 사용, 멀티 인스턴스 노드 ID 설정 |
| 컬럼 타입 불일치 | JPA Entity 매핑 오류 | DDL 타입과 @Column 타입 일치 확인 |
| 인덱스 성능 저하 | 인덱스 설계 미흡 | 쿼리 패턴 분석 후 인덱스 재설계 |
| Soft Delete 누락 | deleted_at 컬럼 없음 | 필수 컬럼 추가, @Where 어노테이션 적용 |
| 테이블명 컨벤션 위반 | 명명 규칙 미준수 | snake_case, 복수형 사용 확인 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/prd` | 이전 단계: 요구사항 정의 |
| `/techspec` | 다음 단계: API 스펙 |
| `/implement` | 코드 구현 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

DDL 완료 후 → `/techspec`으로 API 스펙 정의
