# ADR-0002: Result Type 기반 에러 처리

## Status
Accepted

## Context

비즈니스 로직에서 에러를 처리하는 방식을 결정해야 했습니다:

1. **예외 기반 (Exceptions)**: Java/Kotlin 표준 방식
   - 장점: 익숙함, 프레임워크 지원
   - 단점: 암시적 제어 흐름, 타입 시스템 우회

2. **Result Type (Functional)**: Kotlin sealed class 활용
   - 장점: 명시적 에러 처리, 컴파일 타임 안전성
   - 단점: 추가 래핑, 학습 필요

3. **Either/Try (Arrow Library)**: 함수형 라이브러리 사용
   - 장점: 풍부한 연산자
   - 단점: 추가 의존성, 학습 곡선

## Decision

**커스텀 Result Type**과 **도메인별 Sealed Error Interface**를 조합하여 사용합니다.

### Result Type 정의

```kotlin
sealed class Result<out T, out E> {
    data class Success<T>(val value: T) : Result<T, Nothing>()
    data class Failure<E>(val error: E) : Result<Nothing, E>()
}
```

### 도메인 에러 정의

```kotlin
sealed interface UserError {
    val code: String
    val message: String

    data class NotFound(val userId: UserId) : UserError
    data class DuplicateEmail(val email: Email) : UserError
    // ...
}
```

### Use Case 시그니처

```kotlin
interface CreateUserUseCase {
    fun execute(command: CreateUserCommand): Result<User, UserError>
}
```

### 컨트롤러 변환

```kotlin
fun createUser(request: CreateUserRequest): ResponseEntity<Any> {
    return createUserUseCase.execute(request.toCommand())
        .toResponseEntity(HttpStatus.CREATED)
}
```

## Consequences

### Positive

- **명시적 에러 처리**: 모든 에러가 타입 시스템에 표현됨
- **Exhaustive Matching**: `when` 절에서 모든 에러 케이스 강제 처리
- **풍부한 에러 정보**: 도메인 컨텍스트를 담은 구조화된 에러
- **테스트 용이성**: `shouldBeSuccess()`, `shouldBeFailure()` 같은 assertion
- **RFC 7807 호환**: ProblemDetail로 자동 변환

### Negative

- **추가 래핑**: 성공/실패를 Result로 감싸야 함
- **전파 복잡도**: 중첩된 호출에서 Result 전파 필요
- **혼합 사용**: 일부 프레임워크 예외와 공존 필요

### 사용 가이드라인

1. **도메인/애플리케이션 레이어**: Result Type 사용
2. **인프라 레이어**: 예외를 Result로 변환
3. **컨트롤러**: Result를 ResponseEntity로 변환
4. **시스템 예외**: GlobalExceptionHandler에서 처리

## References

- [Result.kt](../../modules/common/src/main/kotlin/com/template/common/result/Result.kt)
- [UserError.kt](../../modules/domains/user/src/main/kotlin/com/template/user/domain/error/UserError.kt)
- [ResultExtensions.kt](../../apps/service/src/main/kotlin/com/template/service/web/user/ResultExtensions.kt)
