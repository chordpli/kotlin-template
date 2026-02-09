---
name: review
description: "Use when reviewing code changes before commit or PR. Git diff-based analysis covering security, architecture, quality, and performance aspects. Triggers: /review, 코드 리뷰, PR 리뷰, 변경사항 검토"
---

# Code Review Skill

Git diff 기반 코드 리뷰를 수행해요.

**Core principle:** Catch issues before commit.

## Quick Start

```bash
/review              # staged 변경사항 리뷰
/review --branch     # 현재 브랜치 전체 리뷰 (main 대비)
```

## Output Example

```
━━━ /review --branch ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

📋 Phase 1: COLLECT
   → 변경 파일 5개 수집
   → +120 lines, -45 lines

📋 Phase 2: ANALYZE
   🔍 Security 검사 중...
   🔍 Architecture 검사 중...
   🔍 Quality 검사 중...
   🔍 Performance 검사 중...

📋 Phase 3: REPORT

## 📊 Summary
- Files Changed: 5
- Lines Added: +120, Removed: -45

## 🚨 Critical (1)
| File | Line | Rule | Issue |
|------|------|------|-------|
| UserService.kt | 45 | SEC-001 | 하드코딩된 API 키 |

## ⚠️ Warnings (2)
| File | Line | Rule | Issue |
|------|------|------|-------|
| UserRepo.kt | 23 | SEC-003 | deletedAt 조건 누락 |
| OrderService.kt | 67 | ARCH-007 | throw 대신 Result 사용 권장 |

## ✅ Positive
- Result 타입 일관되게 사용
- 테스트 커버리지 추가됨

📋 Phase 4: VERDICT
   ❌ BLOCK - Critical 이슈 1개 발견

✅ /review 완료!
```

## 리뷰 프로세스

### Phase 1: COLLECT (변경사항 수집)

```bash
# Staged 변경사항 (기본)
git diff --cached --name-only
git diff --cached

# 브랜치 전체 (--branch)
git diff main...HEAD --name-only
git diff main...HEAD
```

### Phase 2: ANALYZE (분석)

4가지 관점에서 분석해요:

#### 1. Security (보안) - 최우선
- SEC-001: 하드코딩된 시크릿
- SEC-002: SQL Injection 위험
- SEC-003: Soft Delete 조건 누락
- SEC-004: 입력값 검증 누락
- SEC-005: 민감정보 로깅

#### 2. Architecture (아키텍처)
- ARCH-001: Domain에 Spring 어노테이션
- ARCH-002: JPA 관계 매핑 사용
- ARCH-003: 의존성 방향 위반
- ARCH-006: UUID 대신 TSID 사용
- ARCH-007: 예외 대신 Result 타입 사용

#### 3. Quality (품질)
- 코드 중복
- 복잡도 (깊은 중첩, 긴 함수)
- 네이밍 컨벤션
- Kotlin 스타일 (val vs var, null 처리)

#### 4. Performance (성능)
- N+1 쿼리 위험
- 불필요한 데이터 로딩
- 비효율적인 컬렉션 연산

### Phase 3: REPORT (리포트)

```markdown
## Code Review Report

### 📊 Summary
- Files Changed: 5
- Lines Added: +120
- Lines Removed: -45

### 🚨 Critical Issues (Must Fix)
| File | Line | Rule | Description |
|------|------|------|-------------|
| UserService.kt | 45 | SEC-001 | 하드코딩된 API 키 발견 |

### ⚠️ Warnings (Should Fix)
| File | Line | Rule | Description |
|------|------|------|-------------|
| UserRepository.kt | 23 | SEC-003 | deletedAt IS NULL 조건 누락 |

### 💡 Suggestions (Nice to Have)
| File | Line | Category | Description |
|------|------|----------|-------------|
| User.kt | 10 | Quality | 함수가 30줄 초과, 분리 권장 |

### ✅ Positive Observations
- 테스트 커버리지 추가됨
- Result 타입 일관되게 사용
```

### Phase 4: VERDICT (결론)

| 상태 | 조건 | 액션 |
|------|------|------|
| ✅ **APPROVE** | Critical 0, Warning ≤3 | 머지 가능 |
| ⚠️ **REQUEST CHANGES** | Critical 0, Warning >3 | 수정 권장 |
| ❌ **BLOCK** | Critical ≥1 | 즉시 수정 필요 |

## 체크리스트 (자동 검사)

### Security Checklist
- [ ] 하드코딩된 시크릿 없음
- [ ] SQL Injection 위험 없음
- [ ] Repository 쿼리에 deletedAt 조건 포함
- [ ] 입력값 검증 적용
- [ ] 민감정보 로깅 없음

### Architecture Checklist
- [ ] Domain 레이어 순수성 유지
- [ ] JPA 관계 매핑 대신 ID 참조 사용
- [ ] 의존성 방향 준수
- [ ] TSID로 ID 생성
- [ ] Result 타입으로 에러 처리

### Quality Checklist
- [ ] 코드 중복 없음
- [ ] 함수 길이 30줄 이하
- [ ] 중첩 깊이 3단계 이하
- [ ] 네이밍 컨벤션 준수
- [ ] val 우선 사용, !! 연산자 없음

### Test Checklist
- [ ] 새 기능에 테스트 추가됨
- [ ] 성공/실패 케이스 모두 테스트
- [ ] 테스트 독립적으로 실행 가능

## 규칙 참조

자세한 규칙은 다음 파일을 참고해요:
- `.agent/rules/architecture.md`
- `.agent/rules/security.md`
- `.agent/rules/codestyle.md`
- `.agent/rules/testing.md`

## ✅ 완료 조건

```bash
# 1. git diff 수집 성공
git diff --cached --name-only | wc -l  # staged 파일 수 확인

# 2. 4가지 관점 분석 완료
# - Security, Architecture, Quality, Performance 모두 검사

# 3. VERDICT 판정 완료
# - APPROVE / REQUEST CHANGES / BLOCK 중 하나
```

**검증 One-liner:**
```bash
git diff --cached --name-only | head -1 && echo "✅ Review target exists"
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| staged 변경사항 없음 | git add 미실행 | `git add <files>` 후 재실행 |
| 브랜치 비교 실패 | main 브랜치 미존재 | `git fetch origin main` 또는 기준 브랜치 확인 |
| 대용량 diff 타임아웃 | 변경 파일 과다 | `--file` 옵션으로 파일별 리뷰 |
| 규칙 파일 미발견 | rules/ 디렉토리 누락 | `.agent/rules/` 경로 확인 |
| False Positive 과다 | 규칙 과잉 적용 | 컨텍스트 확인, 예외 케이스 문서화 |
| Critical 판정 이의 | 규칙 해석 차이 | `.agent/rules/` 원본 확인, 팀 논의 |
| 테스트 파일 검사 오류 | 테스트 규칙 다름 | `--skip-test` 옵션 또는 테스트 규칙 분리 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/security` | 보안 심층 분석 (OWASP Top 10) |
| `/validate` | 6-Layer 아키텍처 검증 |
| `/implement` | 리뷰 지적사항 수정 |
| `/feature` | 전체 개발 사이클 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)
