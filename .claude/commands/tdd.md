# /tdd Command

TDD 워크플로우를 시작하는 커맨드.

## Usage

```
/tdd [feature-description]
/tdd "Create user registration feature"
/tdd --domain user --feature activate
```

## Workflow

### Step 1: 요구사항 분석

```
1. 어떤 기능을 구현하려는지 확인
2. 필요한 인터페이스 (UseCase, Port) 식별
3. 예상되는 성공/실패 시나리오 파악
```

### Step 2: RED - 실패하는 테스트 작성

```kotlin
// 1. Command/Query 정의
data class CreateUserCommand(
    val email: String,
    val firstName: String,
    val lastName: String,
) : Command

// 2. UseCase 인터페이스 정의
interface CreateUserUseCase : UseCase<CreateUserCommand, Result<User, UserError>>

// 3. 테스트 작성
@Test
fun `should create user with valid email`() {
    // Given
    val command = CreateUserCommand(...)

    // When
    val result = createUserService.execute(command)

    // Then
    result.shouldBeSuccess()
}
```

### Step 3: GREEN - 최소 구현

```kotlin
@Service
class CreateUserService(...) : CreateUserUseCase {
    override fun execute(command: CreateUserCommand): Result<User, UserError> {
        // 테스트를 통과하는 최소한의 구현
    }
}
```

### Step 4: REFACTOR - 개선

```kotlin
// 코드 품질 개선
// - 중복 제거
// - 네이밍 개선
// - 작은 함수로 분리
```

### Step 5: VERIFY - 검증

```bash
./gradlew test jacocoTestReport
# 커버리지 80% 이상 확인
```

## Arguments

| Argument | Description | Example |
|----------|-------------|---------|
| `[feature]` | 구현할 기능 설명 | "user registration" |
| `--domain` | 대상 도메인 모듈 | `user`, `order` |
| `--feature` | 특정 기능명 | `activate`, `create` |
| `--type` | 테스트 유형 | `unit`, `integration`, `e2e` |

## Output

1. 테스트 파일 생성/수정
2. 인터페이스 정의
3. 구현 코드 생성
4. 테스트 실행 결과
5. 커버리지 리포트

## Example Session

```
User: /tdd "Create user activation feature"

Claude:
📋 TDD Workflow Starting: User Activation

## Phase 1: RED - Writing Tests

### Test Cases Identified:
1. ✅ Should activate pending user successfully
2. ✅ Should fail when user is already active
3. ✅ Should fail when user is suspended
4. ✅ Should publish UserActivatedEvent

### Generated Test:
[테스트 코드 생성]

### Running Tests:
❌ 3 tests failed (expected - not implemented yet)

## Phase 2: GREEN - Minimal Implementation

### Implementation:
[구현 코드 생성]

### Running Tests:
✅ All 4 tests passed

## Phase 3: REFACTOR - Code Improvement

[리팩토링된 코드]

### Running Tests:
✅ All 4 tests still passing

## Phase 4: VERIFY - Coverage Check

📊 Coverage: 87% (target: 80%)
✅ TDD workflow completed successfully
```

## Related

- `/arch-review` - 아키텍처 검토
- `/test` - 테스트 실행
- `/build` - 빌드 실행
