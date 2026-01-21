# Hooks Directory

Claude Code 자동화 훅 스크립트들이에요.

## 훅 유형

| 훅 | 트리거 | 용도 |
|-----|--------|------|
| **PostToolUse** | Edit/Write/MultiEdit 후 | 자동 포맷팅, 아키텍처 검증 |
| **PreToolUse** | git push 전 | 위험한 명령어 경고 |
| **Stop** | 세션 종료 시 | 디버깅 코드 체크 |

## 스크립트 목록

| 파일 | 설명 | 트리거 |
|------|------|--------|
| `ktlint-format.sh` | ktlint 자동 포맷 + 아키텍처 검증 | PostToolUse (Kotlin 파일) |
| `check-debug-code.sh` | println/TODO/FIXME 검사 | Stop (세션 종료) |
| `pre-git-push.sh` | git push 전 체크리스트 | PreToolUse (git push) |

## 설정 방법

settings.json 또는 settings.local.json에서 hooks를 설정해요.
자세한 설정은 각 스크립트 파일 상단 주석을 참고해요.

## 검증 항목

### ktlint-format.sh

1. **자동 포맷팅**: ktlint로 코드 스타일 정리
2. **ARCH-001 검증**: Domain 레이어에 Spring 어노테이션 사용 금지
3. **ARCH-002 검증**: Domain 레이어에 JPA 어노테이션 사용 금지
4. **SEC-001 검증**: 하드코딩된 시크릿 검사

### check-debug-code.sh

1. `println` / `System.out` 검사
2. `TODO` / `FIXME` 검사

### pre-git-push.sh

1. 빌드/테스트 확인 체크리스트 출력

## 트러블슈팅

### 스크립트 실행 권한 오류

```bash
chmod +x .claude/hooks/*.sh
```
