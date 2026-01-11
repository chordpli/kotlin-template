# ADR-0005: Saga Pattern 기반 워크플로우

## Status
Accepted

## Context

분산 트랜잭션을 처리하기 위한 패턴을 결정해야 했습니다. proposal.md에서 Banking 시나리오의 Transfer Orchestrator가 Saga 패턴을 명시했습니다.

고려한 대안:
1. **2PC (Two-Phase Commit)**: 강한 일관성, 성능 저하
2. **Saga (Choreography)**: 이벤트 기반, 느슨한 결합
3. **Saga (Orchestration)**: 중앙 조정자, 명시적 흐름
4. **TCC (Try-Confirm-Cancel)**: 예약 기반, 복잡한 구현

## Decision

**Orchestration Saga Pattern**을 채택하며, 두 가지 구현체를 제공합니다:

1. **Saga**: 인메모리 실행 (테스트/단순 워크플로우)
2. **PersistentSaga**: 영속성 기반 (프로덕션/복잡 워크플로우)

### Saga 구조

```kotlin
val transferSaga = saga<TransferContext> {
    step("validate-balance") {
        execute { ctx -> validateBalance(ctx.amount) }
        compensate { ctx -> /* no-op */ }
    }
    step("debit-source") {
        execute { ctx -> debitAccount(ctx.sourceAccount, ctx.amount) }
        compensate { ctx -> creditAccount(ctx.sourceAccount, ctx.amount) }
        retry(maxRetries = 3, delayMs = 1000)
    }
    step("credit-target") {
        execute { ctx -> creditAccount(ctx.targetAccount, ctx.amount) }
        compensate { ctx -> debitAccount(ctx.targetAccount, ctx.amount) }
        timeout(5000)
    }
}
```

### PersistentSaga 특징

| 기능 | 설명 |
|------|------|
| 상태 저장 | JPA를 통한 실행 상태 영속화 |
| 재시도 | 지수 백오프 기반 자동 재시도 |
| 복구 | SagaRecoveryProcessor로 미완료 사가 재실행 |
| 타임아웃 | 단계별 타임아웃 설정 |
| 보상 | 실패 시 역순 보상 트랜잭션 |

### 실행 흐름

```
[Start] → [Step1] → [Step2] → [Step3] → [Complete]
              ↓         ↓         ↓
           [Fail] → [Compensate2] → [Compensate1] → [Rolled Back]
```

## Consequences

### Positive

- **분산 트랜잭션**: 마이크로서비스 간 일관성 보장
- **명시적 흐름**: 오케스트레이터에서 전체 흐름 파악
- **복구 가능**: 영속화로 시스템 재시작 후에도 완료
- **재시도 정책**: 일시적 오류에 대한 자동 복구
- **proposal.md 준수**: Banking 시나리오 Transfer Orchestrator 구현 가능

### Negative

- **복잡도**: 보상 로직 설계 필요
- **최종 일관성**: 즉시 일관성 보장 불가
- **디버깅**: 분산 실행으로 추적 어려움

### 사용 가이드라인

| 시나리오 | 권장 구현체 |
|----------|-------------|
| 단순 워크플로우 (<3 단계) | Saga (인메모리) |
| 장기 실행 프로세스 | PersistentSaga |
| 외부 서비스 호출 | PersistentSaga + 타임아웃 |
| 테스트 | Saga (인메모리) |

## References

- [proposal.md - Scenario C: Virtual Banking](../proposal.md)
- [Saga.kt](../../modules/core/src/main/kotlin/com/template/core/application/saga/Saga.kt)
- [PersistentSaga.kt](../../modules/core/src/main/kotlin/com/template/core/application/saga/PersistentSaga.kt)
- [SagaRecoveryProcessor.kt](../../modules/infrastructure/src/main/kotlin/com/template/infrastructure/saga/SagaRecoveryProcessor.kt)
