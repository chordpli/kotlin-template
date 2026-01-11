# Architecture Decision Records (ADR)

이 디렉토리는 프로젝트의 주요 아키텍처 결정사항을 문서화합니다.

## ADR 목록

| # | 제목 | 상태 | 날짜 |
|---|------|------|------|
| [0001](0001-hexagonal-architecture.md) | Hexagonal Architecture 채택 | Accepted | 2024-01 |
| [0002](0002-result-type-error-handling.md) | Result Type 기반 에러 처리 | Accepted | 2024-01 |
| [0003](0003-tsid-identifiers.md) | TSID 기반 ID 생성 | Accepted | 2024-01 |
| [0004](0004-cloudevents-domain-events.md) | CloudEvents 1.0 표준 채택 | Accepted | 2024-01 |
| [0005](0005-saga-pattern-workflows.md) | Saga Pattern 기반 워크플로우 | Accepted | 2024-01 |
| [0006](0006-cursor-pagination.md) | Cursor 기반 페이지네이션 | Accepted | 2024-01 |
| [0007](0007-api-versioning-strategy.md) | API 버전 관리 전략 | Accepted | 2024-01 |
| [0008](0008-integration-testing-strategy.md) | TestContainers 통합 테스트 전략 | Accepted | 2024-01 |

## ADR 템플릿

새로운 ADR 작성 시 아래 템플릿을 사용합니다:

```markdown
# ADR-XXXX: 제목

## Status
[Proposed | Accepted | Deprecated | Superseded by ADR-XXXX]

## Context
[문제 상황과 배경 설명]

## Decision
[결정 내용]

## Consequences
### Positive
- [긍정적 결과]

### Negative
- [부정적 결과 또는 트레이드오프]

## References
- [관련 문서 링크]
```

## 참고사항

- ADR은 한번 Accepted되면 수정하지 않습니다
- 결정이 변경되면 새로운 ADR을 작성하고 기존 ADR을 Superseded로 변경합니다
- 모든 주요 아키텍처 결정은 코드 작성 전 ADR로 문서화합니다
