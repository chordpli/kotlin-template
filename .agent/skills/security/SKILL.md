---
name: security
description: "Use when auditing code for security vulnerabilities. OWASP Top 10 based security scan with vulnerability classification and fix guidance. Triggers: /security, 보안 검토, 보안 감사, 취약점 분석"
---

# Security Audit Skill

OWASP Top 10 기반 보안 감사를 수행해요.

**Core principle:** Defense in depth.

## Quick Start

```bash
/security                    # 전체 프로젝트 스캔
/security --scope auth       # 인증 관련 코드만
```

## Output Example

```
━━━ /security --scope auth ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

📋 Phase 1: SCOPE
   → 인증 관련 파일 12개 식별
   → AuthController, UserService, JwtProvider 등

📋 Phase 2: SCAN
   🔍 A01 Broken Access Control...
   🔍 A02 Cryptographic Failures...
   🔍 A03 Injection...

📋 Phase 3: ANALYZE
   🔴 CRITICAL: 1개 발견
   🟠 HIGH: 2개 발견
   🟡 MEDIUM: 1개 발견

📋 Phase 4: REPORT

## 📊 Summary
- Files Scanned: 12
- Critical: 1, High: 2, Medium: 1, Low: 0

## 🔴 Critical (1)
| ID | File | Line | Category | Issue |
|----|------|------|----------|-------|
| VULN-001 | JwtProvider.kt | 15 | A02 | 하드코딩된 JWT 시크릿 |

## 🟠 High (2)
| ID | File | Line | Category | Issue |
|----|------|------|----------|-------|
| VULN-002 | AuthController.kt | 45 | A01 | 권한 검사 누락 |
| VULN-003 | UserRepo.kt | 23 | A03 | SQL Injection 위험 |

📋 Phase 5: REMEDIATE
   → VULN-001: 환경변수로 이동 권장
   → VULN-002: @PreAuthorize 추가 권장
   → VULN-003: 파라미터 바인딩 사용 권장

✅ /security 완료! Critical 1개 - 즉시 수정 필요
```

## 감사 프로세스

### Phase 1: SCOPE (범위 정의)

스캔 대상 파일 식별:

```bash
# 전체 스캔
find . -name "*.kt" -not -path "*/build/*" -not -path "*/test/*"

# 인증 관련 (--scope auth)
grep -rl "auth\|login\|password\|token\|jwt\|session" --include="*.kt"

# API 관련 (--scope api)
grep -rl "@Controller\|@RestController\|@RequestMapping\|@GetMapping\|@PostMapping" --include="*.kt"

# 데이터 관련 (--scope data)
grep -rl "@Repository\|@Query\|JpaRepository\|entityManager" --include="*.kt"
```

### Phase 2: SCAN (취약점 스캔)

OWASP Top 10 기반 패턴 검사:

#### A01: Broken Access Control
```kotlin
// 검사 패턴
- 인증 없는 엔드포인트
- 권한 검사 누락
- CORS 와일드카드
```

#### A02: Cryptographic Failures
```kotlin
// 검사 패턴
- 하드코딩된 시크릿
- 약한 암호화 알고리즘
- 평문 비밀번호 저장
```

#### A03: Injection
```kotlin
// 검사 패턴
- SQL Injection: 문자열 연결 쿼리
- Command Injection: Runtime.exec()
- LDAP Injection
```

#### A04: Insecure Design
```kotlin
// 검사 패턴
- 비즈니스 로직 결함
- 부적절한 에러 처리
- 민감정보 노출
```

#### A05: Security Misconfiguration
```kotlin
// 검사 패턴
- 디버그 모드 활성화
- 기본 자격증명
- 불필요한 기능 활성화
```

### Phase 3: ANALYZE (분석)

발견된 취약점 상세 분석:

```kotlin
// 예시: SQL Injection 발견
@Query("SELECT u FROM User u WHERE u.email = '$email'")  // 위험!

// 분석 결과
- 위치: UserRepository.kt:23
- 취약점: SQL Injection (A03)
- 위험도: CRITICAL
- 공격 벡터: email 파라미터에 SQL 구문 주입
- 영향: 데이터베이스 전체 접근 가능
```

### Phase 4: CLASSIFY (분류)

| 위험도 | 설명 | 조치 기한 |
|--------|------|----------|
| 🔴 CRITICAL | 즉각적인 데이터 유출/시스템 장악 가능 | 즉시 |
| 🟠 HIGH | 상당한 피해 가능 | 24시간 |
| 🟡 MEDIUM | 제한적 피해 가능 | 7일 |
| 🟢 LOW | 경미한 영향 | 30일 |

### Phase 5: REPORT (리포트)

```markdown
## Security Audit Report

### 📊 Summary
- Files Scanned: 45
- Vulnerabilities Found: 8
  - Critical: 1
  - High: 2
  - Medium: 3
  - Low: 2

### 🔴 Critical Vulnerabilities

#### VULN-001: SQL Injection
- **File**: UserRepository.kt:23
- **Category**: A03 Injection
- **Description**: 파라미터 바인딩 없이 직접 문자열 연결
- **Impact**: 전체 데이터베이스 접근 가능
- **Remediation**:
  ```kotlin
  // Before (취약)
  @Query("SELECT u FROM User u WHERE u.email = '$email'")

  // After (안전)
  @Query("SELECT u FROM User u WHERE u.email = :email")
  fun findByEmail(@Param("email") email: String): User?
  ```

### 🟠 High Vulnerabilities
...

### 🟡 Medium Vulnerabilities
...

### 🟢 Low Vulnerabilities
...
```

### Phase 6: REMEDIATE (수정 가이드)

각 취약점에 대한 구체적인 수정 코드 제공:

```kotlin
// 취약점: 하드코딩된 시크릿 (SEC-001)
// Before
val apiKey = "sk-1234567890abcdef"

// After
@Value("\${external.api.key}")
private lateinit var apiKey: String

// application.yml
external:
  api:
    key: \${EXTERNAL_API_KEY}
```

## 검사 항목 체크리스트

### 인증/인가 (A01)
- [ ] 모든 엔드포인트에 인증 적용
- [ ] 역할 기반 접근 제어 (RBAC)
- [ ] 리소스 소유권 검증
- [ ] CORS 적절히 제한

### 암호화 (A02)
- [ ] 하드코딩된 시크릿 없음
- [ ] 강력한 암호화 알고리즘 사용
- [ ] 비밀번호 해시 저장 (bcrypt)
- [ ] HTTPS 강제

### 인젝션 방지 (A03)
- [ ] 파라미터 바인딩 사용
- [ ] 입력값 검증
- [ ] 출력 인코딩

### 보안 설정 (A05)
- [ ] 프로덕션에서 디버그 비활성화
- [ ] 에러 메시지 일반화
- [ ] 보안 헤더 설정

## 규칙 참조

자세한 보안 규칙은 `.agent/rules/security.md`를 참고해요.

## ✅ 완료 조건

```bash
# 1. 스캔 대상 파일 식별 완료
find . -name "*.kt" -not -path "*/build/*" | wc -l

# 2. OWASP Top 10 카테고리 검사 완료
# - A01 ~ A10 모든 카테고리 검사

# 3. 위험도별 분류 완료
# - CRITICAL / HIGH / MEDIUM / LOW 분류

# 4. 수정 가이드 제공 완료
# - 각 취약점에 Before/After 코드 예시
```

**검증 One-liner:**
```bash
echo "OWASP 검사 완료" && echo "✅ SECURITY AUDIT COMPLETE"
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| 스캔 범위 과다 | scope 미지정 | `--scope auth/api/data` 옵션 사용 |
| False Positive 과다 | 패턴 매칭 한계 | 컨텍스트 확인, 수동 검토 병행 |
| 취약점 분류 불명확 | OWASP 카테고리 혼동 | OWASP Top 10 문서 참조 |
| 수정 가이드 미적용 | Before/After 불명확 | 구체적 코드 예시 추가 요청 |
| 테스트 코드 오탐 | 테스트 파일 포함됨 | `-not -path "*/test/*"` 옵션 확인 |
| 외부 라이브러리 취약점 | 의존성 스캔 미포함 | `./gradlew dependencyCheckAnalyze` 별도 실행 |
| 프로덕션 설정 검사 누락 | 환경별 설정 미검토 | application-prod.yml 별도 검토 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/review` | 코드 리뷰 (보안 포함) |
| `/validate` | 6-Layer 아키텍처 검증 |
| `/implement` | 취약점 수정 구현 |
| `/feature` | 전체 개발 사이클 (보안 포함) |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
