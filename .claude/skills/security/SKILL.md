---
name: security
description: "OWASP Top 10 기반 보안 감사. 전체 프로젝트 또는 특정 영역 스캔. 취약점 분류 및 수정 가이드 제공. 트리거: /security, 보안 검토, 보안 감사, 취약점 분석"
---

# Security Audit Skill

OWASP Top 10 기반 보안 감사를 수행해요.

## 사용법

```bash
/security                    # 전체 프로젝트 스캔
/security --scope auth       # 인증 관련 코드만
/security --scope api        # API 엔드포인트만
/security --scope data       # 데이터 처리 코드만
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

자세한 보안 규칙은 `.claude/rules/security.md`를 참고해요.
