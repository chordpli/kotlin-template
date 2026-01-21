# Rules Directory

프로젝트 전반에 적용되는 규칙 문서들이에요.

## 규칙 파일 목록

| 파일 | 설명 | 우선순위 |
|------|------|----------|
| `architecture.md` | 헥사고날 아키텍처 규칙 | 1 (최고) |
| `security.md` | OWASP Top 10 보안 규칙 | 2 |
| `codestyle.md` | Kotlin 코드 스타일 규칙 | 3 |
| `testing.md` | 테스트 작성 규칙 | 4 |

## 규칙 위반 시

1. **ARCH-xxx**: 아키텍처 규칙 위반 → 즉시 수정 필요
2. **SEC-xxx**: 보안 규칙 위반 → 머지 차단
3. **STYLE-xxx**: 스타일 규칙 위반 → ktlint로 자동 수정
4. **TEST-xxx**: 테스트 규칙 위반 → 리뷰 시 지적

## hooks와 연동

`hooks/ktlint-format.sh`에서 Edit/Write 후 자동으로 일부 규칙을 검증해요:
- ARCH-001: Domain에서 Spring 어노테이션 사용 금지
- ARCH-002: Domain에서 JPA 어노테이션 사용 금지
- SEC-001: 하드코딩된 시크릿 검사
