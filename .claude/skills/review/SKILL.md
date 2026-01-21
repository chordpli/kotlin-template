---
name: review
description: "Git diff 기반 코드 리뷰. staged 변경사항 또는 브랜치 전체 리뷰. 보안, 아키텍처, 품질, 성능 관점에서 분석. 트리거: /review, 코드 리뷰, PR 리뷰, 변경사항 검토"
---

# Code Review Skill

Git diff 기반 코드 리뷰를 수행해요.

## 사용법

```bash
/review              # staged 변경사항 리뷰
/review --branch     # 현재 브랜치 전체 리뷰 (main 대비)
/review --file path  # 특정 파일만 리뷰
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
- `.claude/rules/architecture.md`
- `.claude/rules/security.md`
- `.claude/rules/codestyle.md`
- `.claude/rules/testing.md`
