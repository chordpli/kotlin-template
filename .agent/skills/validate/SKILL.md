---
name: validate
description: "6-layer validation for code quality, architecture compliance, and PR readiness. Use after implementation to ensure quality standards. Triggers: 검증, 코드 리뷰, PR 준비, 품질 체크, 아키텍처 검증"
---

# Validate Skill (6-Layer Validation)

구현된 코드의 **품질과 아키텍처 준수**를 검증합니다.

> 🎯 **목표**: PR 머지 전 6개 레이어 모두 통과

**Core principle:** Evidence before claims.

## Quick Start

```bash
/validate --domain user
```

## Output Example

```
━━━ /validate --domain user ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

📋 6-Layer Validation 시작

🔍 Layer 1: Build
   → ./gradlew :modules:domains:user:compileKotlin
   ✅ BUILD SUCCESSFUL, Warning 0개

🔍 Layer 2: Architecture
   → ./gradlew :apps:service:test --tests "*ArchitectureTest*"
   ✅ Domain 순수성 유지

🔍 Layer 3: Module Pattern
   → @ManyToOne 검사: ✅ 미사용
   → ResponseEntity 검사: ✅ 미사용
   → UUID 검사: ✅ TSID 사용

🔍 Layer 4: Code Quality
   → ./gradlew :modules:domains:user:ktlintCheck
   ✅ ktlint 통과

🔍 Layer 5: Test Coverage
   → ./gradlew :modules:domains:user:test
   ✅ 15 tests passed
   → Coverage: 87%

🔍 Layer 6: PR Readiness
   → ./gradlew build
   ✅ 전체 빌드 성공

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
✅ ALL 6 LAYERS PASSED! Ready for PR.
```

## 레퍼런스

```bash
# 모든 검증 한번에 실행
./gradlew check

# 또는 레이어별 순차 검증
./gradlew :modules:domains:{domain}:compileKotlin --warning-mode all
./gradlew :modules:domains:{domain}:ktlintCheck
./gradlew :apps:service:test --tests "*ArchitectureTest*"
./gradlew :modules:domains:{domain}:test
./gradlew build
```

## 📥 이전 Skill에서 받을 정보

`/implement`에서 전달받아야 할 정보:
- 생성/수정된 파일 목록
- 대상 도메인
- PR 범위

## 6-Layer Validation

### Layer 1: Build (빌드 검증)

**목표**: 컴파일 성공, 경고 0개

```bash
./gradlew :modules:domains:{domain}:compileKotlin --warning-mode all
```

**체크포인트**:
- [ ] `BUILD SUCCESSFUL` 출력
- [ ] Warning 0개
- [ ] 미사용 import 없음
- [ ] 미사용 변수 없음

**실패 시**:
```bash
# 미사용 코드 확인 및 제거
./gradlew :modules:domains:{domain}:compileKotlin --warning-mode all 2>&1 | grep -i "warning"
```

---

### Layer 2: Architecture (아키텍처 준수)

**목표**: 헥사고날 아키텍처 규칙 준수

```bash
./gradlew :apps:service:test --tests "*ArchitectureTest*"
```

**체크포인트**:
- [ ] Domain → (nothing) 의존성 방향
- [ ] Domain에 Spring 어노테이션 없음
- [ ] Domain에 JPA 의존성 없음
- [ ] Adapter → Domain 방향 준수

**자동 검증 규칙** (ArchUnit):
```kotlin
// apps/service/src/test/.../ArchitectureTest.kt
@Test
fun `domain should not depend on Spring`() {
    noClasses()
        .that().resideInAPackage("..domain..")
        .should().dependOnClassesThat()
        .resideInAPackage("org.springframework..")
        .check(importedClasses)
}
```

---

### Layer 3: Module Pattern (모듈 패턴 준수)

**목표**: 프로젝트 컨벤션 준수

```bash
# 패턴 검증
grep -r "@ManyToOne\|@OneToMany" modules/domains/{domain}/src/main/ && echo "❌ JPA 관계 사용 금지" || echo "✅ OK"
grep -r "ResponseEntity" modules/domains/{domain}/src/main/.../adapter/in/ && echo "❌ ResponseEntity 사용 금지" || echo "✅ OK"
grep -r "UUID.randomUUID" modules/domains/{domain}/src/main/ && echo "❌ UUID 대신 TSID 사용" || echo "✅ OK"
```

**체크포인트**:
- [ ] `@ManyToOne`, `@OneToMany` 미사용
- [ ] `ResponseEntity` 대신 DTO 직접 반환
- [ ] `UUID.randomUUID()` 대신 `TsidGenerator.generate()`
- [ ] `EnumType.STRING` 사용 (not ORDINAL)
- [ ] ID reference 패턴 사용

---

### Layer 4: Code Quality (코드 품질)

**목표**: ktlint, 코드 스타일 준수

```bash
./gradlew :modules:domains:{domain}:ktlintCheck
# 또는 자동 수정
./gradlew :modules:domains:{domain}:ktlintFormat
```

**체크포인트**:
- [ ] ktlint 통과
- [ ] 들여쓰기 일관성
- [ ] import 정렬
- [ ] 불필요한 공백 없음

---

### Layer 5: Test Coverage (테스트 커버리지)

**목표**: 테스트 통과, 커버리지 80%+

```bash
./gradlew :modules:domains:{domain}:test
./gradlew :modules:domains:{domain}:jacocoTestReport
```

**체크포인트**:
- [ ] 모든 테스트 통과
- [ ] 커버리지 80% 이상
- [ ] 핵심 비즈니스 로직 테스트 존재
- [ ] 에러 케이스 테스트 존재

**커버리지 확인**:
```bash
open modules/domains/{domain}/build/reports/jacoco/test/html/index.html
```

---

### Layer 6: PR Readiness (PR 준비 상태)

**목표**: 전체 빌드 성공, PR 머지 준비 완료

```bash
./gradlew build
```

**체크포인트**:
- [ ] 전체 빌드 성공
- [ ] 모든 모듈 테스트 통과
- [ ] 다른 모듈에 영향 없음
- [ ] 커밋 메시지 컨벤션 준수

## 전체 검증 스크립트

```bash
#!/bin/bash
# validate.sh

DOMAIN=${1:-user}
MODULE="modules/domains/$DOMAIN"

echo "🔍 Layer 1: Build"
./gradlew :$MODULE:compileKotlin --warning-mode all || exit 1

echo "🔍 Layer 2: Architecture"
./gradlew :apps:service:test --tests "*ArchitectureTest*" || exit 1

echo "🔍 Layer 3: Module Pattern"
if grep -r "@ManyToOne\|@OneToMany" $MODULE/src/main/; then
    echo "❌ JPA 관계 사용 금지"
    exit 1
fi

echo "🔍 Layer 4: Code Quality"
./gradlew :$MODULE:ktlintCheck || exit 1

echo "🔍 Layer 5: Test Coverage"
./gradlew :$MODULE:test || exit 1

echo "🔍 Layer 6: PR Readiness"
./gradlew build || exit 1

echo "✅ All 6 layers passed! Ready for PR."
```

## ✅ 완료 조건

```bash
# 전체 검증 One-liner
./gradlew :modules:domains:{domain}:ktlintFormat \
          :modules:domains:{domain}:compileKotlin --warning-mode all \
          :apps:service:test --tests "*ArchitectureTest*" \
          :modules:domains:{domain}:test \
          build && echo "✅ ALL VALIDATIONS PASSED"
```

## Validation Checklist

### PR 생성 전 최종 체크리스트

```markdown
## Validation Checklist

### Build
- [ ] `./gradlew compileKotlin --warning-mode all` → 경고 0개
- [ ] `./gradlew ktlintCheck` → 통과

### Architecture
- [ ] Domain에 Spring 어노테이션 없음
- [ ] 의존성 방향 준수 (Domain ← Application ← Adapter)

### Module Pattern
- [ ] TSID 사용 (not UUID)
- [ ] Result 타입 사용 (not throw)
- [ ] DTO 직접 반환 (not ResponseEntity)
- [ ] ID reference 사용 (not @ManyToOne)

### Test
- [ ] `./gradlew test` → 전체 통과
- [ ] 커버리지 80%+

### Final
- [ ] `./gradlew build` → 성공
- [ ] 커밋 메시지 컨벤션 준수
```

## 🔧 트러블슈팅

| 문제 | 원인 | 해결 |
|------|------|------|
| Architecture Test 실패 | 도메인에 Spring 의존성 | 도메인 레이어에서 Spring 어노테이션 제거 |
| ktlint 실패 | 코드 스타일 위반 | `ktlintFormat` 실행 후 재검증 |
| 커버리지 부족 | 테스트 부족 | 핵심 비즈니스 로직 + 에러 케이스 테스트 추가 |
| 빌드 실패 | 모듈 간 의존성 오류 | `./gradlew dependencies` 로 의존성 그래프 확인 |
| @ManyToOne 검출 | JPA 관계 매핑 사용 | ID reference 패턴으로 변경 |
| ResponseEntity 검출 | Controller 반환 타입 | DTO 직접 반환으로 변경 |
| 컴파일 경고 발생 | 미사용 import/변수 | `--warning-mode all`로 확인 후 제거 |

## 관련 Skills

| Skill | 용도 |
|-------|------|
| `/implement` | 이전 단계: 코드 구현 |
| `/todolist` | 다음 PR 작업 |

> 📖 **전체 Skill 목록**: [SKILLS.md](../SKILLS.md)

## 다음 단계

검증 통과 후:
1. PR 생성
2. 코드 리뷰 요청
3. 머지 후 다음 PR로 (`/todolist` 참조)
