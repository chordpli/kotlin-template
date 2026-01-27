---
name: techspec
description: "Defines API specifications and technical contracts. Use when designing APIs and technical interfaces. Triggers: API 설계, 스펙 정의, 엔드포인트 설계, 인터페이스 정의"
---

# TechSpec Skill (Technical Specification)

기술적으로 **어떻게 구현**할지 API 스펙을 정의합니다.

> 💡 **PRD와 다름**: PRD는 "무엇을", TechSpec은 "어떻게"

**Core principle:** Contract before code.

## 📌 작성자 / 독자

| 구분 | 내용 |
|------|------|
| **작성자** | 개발자 (백엔드) |
| **주요 독자** | 프론트엔드, QA, 개발팀 |
| **목적** | "기술적으로 어떻게?" - API 계약 및 인터페이스 정의 |

## Quick Start

```bash
# 1. DDL 확인
cat docs/{domain}/{feature}/DDL.md

# 2. 기존 API 패턴 확인
ls apps/service/src/main/kotlin/.../controller/

# 3. TECH_SPEC.md 작성
```

## 📥 이전 Skill에서 받을 정보

`/ddl`에서 전달받아야 할 정보:
- `docs/{domain}/{feature}/DDL.md` 위치
- 테이블 스키마 정의
- Entity-테이블 매핑
- 대상 도메인

## 언제 사용하나요?

| 상황 | 이 skill? | 대안 |
|------|----------|------|
| API 엔드포인트 설계 | ✅ | - |
| Request/Response 정의 | ✅ | - |
| 에러 코드 정의 | ✅ | - |
| DB 스키마 설계 | ❌ | `/ddl` |
| 실제 코드 구현 | ❌ | `/implement` |

## API 컨벤션

### URL 패턴
```
# ✅ CORRECT
GET    /api/v1/users           # 목록 조회
GET    /api/v1/users/{id}      # 단건 조회
POST   /api/v1/users           # 생성
PUT    /api/v1/users/{id}      # 전체 수정
PATCH  /api/v1/users/{id}      # 부분 수정
DELETE /api/v1/users/{id}      # 삭제

# Action 엔드포인트
POST   /api/v1/users/{id}/activate
POST   /api/v1/users/{id}/verify-email

# ❌ WRONG
GET    /api/v1/getUsers        # 동사 사용
POST   /api/v1/user/create     # 동사 사용
```

### Response 형식
```json
// 성공 (단건)
{
  "data": { ... }
}

// 성공 (목록)
{
  "data": [...],
  "pagination": {
    "cursor": "...",
    "hasNext": true
  }
}

// 에러 (RFC 7807)
{
  "type": "https://api.example.com/errors/user-not-found",
  "title": "User Not Found",
  "status": 404,
  "detail": "User with id 123 was not found",
  "instance": "/api/v1/users/123"
}
```

### 페이지네이션 (Cursor-based)
```
GET /api/v1/users?cursor={cursor}&limit=20
```

## TECH_SPEC.md 템플릿

```markdown
# Tech Spec: [기능명]

## 1. Overview

**목적**: [기술적 목적]
**관련 문서**: [PRD](./PRD.md), [DDL](./DDL.md)

## 2. API Endpoints

### POST /api/v1/users/{userId}/verify-email

**설명**: 이메일 인증 코드 검증

**Request**:
```json
{
  "code": "123456"
}
```

**Response (200 OK)**:
```json
{
  "data": {
    "id": 123456789,
    "email": "user@example.com",
    "status": "ACTIVE",
    "verifiedAt": "2024-01-15T10:30:00Z"
  }
}
```

**Errors**:
| Status | Code | Description |
|--------|------|-------------|
| 400 | INVALID_CODE | 잘못된 인증 코드 |
| 400 | CODE_EXPIRED | 만료된 인증 코드 |
| 404 | USER_NOT_FOUND | 사용자 없음 |
| 429 | TOO_MANY_REQUESTS | 요청 횟수 초과 |

## 3. Domain Model

### VerificationCode
```kotlin
class VerificationCode(
    val id: VerificationCodeId,
    val userId: UserId,
    val code: String,
    val type: VerificationType,
    val expiresAt: Instant,
    val verifiedAt: Instant?,
) {
    fun verify(): Result<VerificationCode, VerificationError>
    fun isExpired(): Boolean
}
```

## 4. Port Interfaces

### Input Port
```kotlin
interface VerifyEmailUseCase : UseCase<VerifyEmailCommand, Result<User, VerificationError>>

data class VerifyEmailCommand(
    val userId: UserId,
    val code: String,
) : Command
```

### Output Port
```kotlin
interface VerificationCodeRepositoryPort {
    fun findByUserIdAndType(userId: UserId, type: VerificationType): VerificationCode?
    fun save(code: VerificationCode): VerificationCode
}
```

## 5. Error Definitions

```kotlin
sealed interface VerificationError : DomainError {
    data class InvalidCode(val code: String) : VerificationError
    data class CodeExpired(val expiredAt: Instant) : VerificationError
    data class UserNotFound(val userId: UserId) : VerificationError
    data object TooManyAttempts : VerificationError
}
```

## 6. Sequence Diagram

```
Client -> Controller: POST /verify-email
Controller -> UseCase: execute(command)
UseCase -> Repository: findByUserIdAndType()
UseCase -> VerificationCode: verify()
UseCase -> UserRepository: save(user)
UseCase -> EventPublisher: publish(EmailVerifiedEvent)
Controller -> Client: 200 OK
```

## 7. 다음 단계
→ `/todolist`로 작업 분해
```

## ✅ 완료 조건

```bash
# 1. TECH_SPEC.md 존재 확인
test -f docs/{domain}/{feature}/TECH_SPEC.md && echo "✅ TECH_SPEC.md exists"

# 2. 필수 섹션 확인
grep -q "API Endpoints\|Endpoint" docs/{domain}/{feature}/TECH_SPEC.md && \
grep -q "Request\|Response" docs/{domain}/{feature}/TECH_SPEC.md && \
grep -q "Error" docs/{domain}/{feature}/TECH_SPEC.md && \
echo "✅ Required sections exist"

# 3. Port 인터페이스 정의 확인
grep -q "UseCase\|Port" docs/{domain}/{feature}/TECH_SPEC.md && \
echo "✅ Port interfaces defined"
```

**검증 One-liner:**
```bash
test -f docs/{domain}/{feature}/TECH_SPEC.md && grep -q "POST\|GET\|PUT" docs/{domain}/{feature}/TECH_SPEC.md && echo "✅ READY FOR /todolist"
```

## 📋 Handoff Sign-off

다음 skill로 진행하기 전 체크:

- [ ] `TECH_SPEC.md` 생성 완료
- [ ] API Endpoints 섹션 (URL, Method, Request/Response)
- [ ] 각 엔드포인트에 Error 테이블 포함
- [ ] Domain Model 코드 스니펫 작성
- [ ] Port Interfaces (Input/Output) 정의
- [ ] Error sealed interface 정의
- [ ] DDL.md와 Entity 필드 일치 확인
- [ ] RFC 7807 에러 형식 준수
- [ ] **Review**: 프론트엔드 개발자 API 이해 가능 여부

## 📤 다음 Skill로 전달

**`/todolist`에 전달할 정보:**
- `docs/{domain}/{feature}/TECH_SPEC.md` 위치
- API 엔드포인트 목록
- Port 인터페이스 정의
- 대상 도메인

## 💡 예시: 이메일 인증 TechSpec

```markdown
# Tech Spec: 이메일 인증

## 1. Overview

**목적**: 사용자 이메일 검증 API
**관련 문서**: [PRD](./PRD.md), [DDL](./DDL.md)

## 2. API Endpoints

### POST /api/v1/users/{userId}/send-verification

**설명**: 인증 코드 발송

**Response (202 Accepted)**:
```json
{
  "data": {
    "message": "Verification code sent",
    "expiresAt": "2024-01-15T10:35:00Z"
  }
}
```

### POST /api/v1/users/{userId}/verify-email

**설명**: 인증 코드 검증

**Request**:
```json
{
  "code": "123456"
}
```

**Response (200 OK)**:
```json
{
  "data": {
    "id": 123456789,
    "status": "ACTIVE",
    "verifiedAt": "2024-01-15T10:30:00Z"
  }
}
```

## 3. Domain Model

```kotlin
enum class VerificationType {
    EMAIL_VERIFICATION,
    PASSWORD_RESET
}

class VerificationCode private constructor(
    val id: VerificationCodeId,
    val userId: UserId,
    val code: String,
    val type: VerificationType,
    val expiresAt: Instant,
    private var verifiedAt: Instant?,
) {
    companion object {
        fun create(userId: UserId, type: VerificationType): VerificationCode
    }

    fun verify(): Result<VerificationCode, VerificationError>
}
```

## 4. Port Interfaces

```kotlin
interface SendVerificationCodeUseCase : UseCase<SendVerificationCommand, Result<Unit, VerificationError>>
interface VerifyEmailUseCase : UseCase<VerifyEmailCommand, Result<User, VerificationError>>
```

## 5. 다음 단계
→ `/todolist`로 작업 분해
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| API 일관성 부족 | 기존 패턴 미참조 | 기존 Controller 참조, URL 컨벤션 확인 |
| 에러 코드 중복 | 전역 에러 코드 미확인 | 공통 에러 코드 확인, DomainError 상속 |
| Port 설계 오류 | 헥사고날 이해 부족 | modules/core/ 참조, UseCase 패턴 확인 |
| Response 형식 불일치 | RFC 7807 미적용 | ProblemDetail 형식 사용, data 래핑 |
| 페이지네이션 오류 | Offset 방식 사용 | Cursor 기반 페이지네이션으로 변경 |
| DDL과 Domain 불일치 | 매핑 검토 누락 | DDL.md와 Entity 필드 대조 확인 |
| HTTP 상태 코드 오류 | RESTful 규칙 미준수 | 201 Created, 204 No Content 등 적절히 사용 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/ddl` | 이전 단계: DB 스키마 |
| `/todolist` | 다음 단계: 작업 분해 |
| `/implement` | 코드 구현 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

TECH_SPEC 완료 후 → `/todolist`로 작업 분해
