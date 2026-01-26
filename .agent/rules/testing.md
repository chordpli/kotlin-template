# Testing Rules

테스트 작성 규칙이에요. 품질 유지를 위해 필수로 준수해야 해요.

---

## TEST-001: 테스트 구조

Given-When-Then 패턴 사용

```kotlin
@Test
fun `이메일로 사용자를 조회할 수 있어요`() {
    // Given: 테스트 데이터 준비
    val email = Email("test@example.com")
    val user = User.create(UserId(TsidGenerator.generate()), email, "테스트")
    userRepository.save(user)

    // When: 테스트 대상 실행
    val result = userRepository.findByEmail(email)

    // Then: 결과 검증
    assertThat(result).isNotNull
    assertThat(result?.email).isEqualTo(email)
}
```

---

## TEST-002: 테스트 네이밍

한글 백틱 메서드명 사용 (의도 명확화)

```kotlin
// ❌ 지양
@Test
fun testCreateUser() { }

@Test
fun createUser_success() { }

// ✅ 권장
@Test
fun `사용자를 생성할 수 있어요`() { }

@Test
fun `중복 이메일로 사용자 생성 시 실패해요`() { }

@Test
fun `삭제된 사용자는 조회되지 않아요`() { }
```

---

## TEST-003: 테스트 격리

각 테스트는 독립적으로 실행 가능해야 해요

```kotlin
// ❌ 금지 - 테스트 간 상태 공유
class UserServiceTest {
    companion object {
        var savedUser: User? = null  // 공유 상태
    }

    @Test
    fun `사용자 생성`() {
        savedUser = userService.create(...)
    }

    @Test
    fun `사용자 조회`() {
        val user = userService.findById(savedUser!!.id)  // 이전 테스트에 의존
    }
}

// ✅ 허용 - 각 테스트 독립적
class UserServiceTest {
    @BeforeEach
    fun setUp() {
        // 테스트마다 초기화
    }

    @Test
    fun `사용자를 생성할 수 있어요`() {
        val user = userService.create(...)
        assertThat(user).isNotNull
    }

    @Test
    fun `사용자를 조회할 수 있어요`() {
        // Given: 이 테스트에서 직접 데이터 생성
        val user = userService.create(...)

        // When & Then
        val found = userService.findById(user.id)
        assertThat(found).isEqualTo(user)
    }
}
```

---

## TEST-004: 테스트 유형별 위치

| 유형 | 위치 | Base Class | 용도 |
|------|------|------------|------|
| Unit | `modules/*/src/test` | 없음 | 도메인 로직, 순수 함수 |
| Integration | `apps/*/src/test` | `PostgresOnlyIntegrationTemplate` | DB + JPA |
| Full Stack | `apps/*/src/test` | `FullStackIntegrationTemplate` | DB + Redis + Kafka |
| Architecture | `apps/service/src/test` | ArchUnit | 아키텍처 규칙 검증 |

---

## TEST-005: 단위 테스트 커버리지

도메인 로직 테스트 커버리지 80% 이상

```kotlin
// 테스트 대상: 도메인 모델의 비즈니스 로직
class UserTest {

    @Test
    fun `이메일을 변경할 수 있어요`() {
        // Given
        val user = createTestUser()
        val newEmail = Email("new@example.com")

        // When
        val updated = user.updateEmail(newEmail)

        // Then
        assertThat(updated.email).isEqualTo(newEmail)
    }

    @Test
    fun `비활성 사용자는 이메일을 변경할 수 없어요`() {
        // Given
        val user = createTestUser().deactivate()
        val newEmail = Email("new@example.com")

        // When
        val result = user.updateEmail(newEmail)

        // Then
        result.isFailure shouldBe true
        result.errorOrNull() shouldBe UserError.InactiveUser(user.id)
    }
}
```

---

## TEST-006: 통합 테스트 템플릿

```kotlin
// DB만 필요한 경우
class UserRepositoryIntegrationTest : PostgresOnlyIntegrationTemplate() {

    @Autowired
    private lateinit var userRepository: UserRepositoryPort

    @Test
    fun `사용자를 저장하고 조회할 수 있어요`() {
        // Given
        val user = createTestUser()

        // When
        val saved = userRepository.save(user)
        val found = userRepository.findById(saved.id)

        // Then
        assertThat(found).isEqualTo(saved)
    }
}

// DB + Redis + Kafka 필요한 경우
class UserServiceFullStackTest : FullStackIntegrationTemplate() {
    // ...
}
```

---

## TEST-007: Mock 사용 규칙

외부 의존성만 Mock 처리

```kotlin
// ✅ 허용 - 외부 시스템 Mock
@Test
fun `외부 API 호출 실패 시 재시도해요`() {
    // Given
    val externalApi = mockk<ExternalApiClient>()
    every { externalApi.call(any()) } throws TimeoutException()

    // When & Then
    // ...
}

// ❌ 지양 - 도메인 로직 Mock (테스트 의미 없음)
@Test
fun `사용자 생성`() {
    val user = mockk<User>()
    every { user.email } returns Email("test@test.com")
    // 도메인 로직을 테스트하지 않음
}
```

---

## TEST-008: 테스트 데이터 팩토리

테스트 데이터는 팩토리 함수로 생성

```kotlin
// modules/test-fixtures/src/main/kotlin/.../UserTestFixtures.kt

object UserTestFixtures {

    fun createUser(
        id: UserId = UserId(TsidGenerator.generate()),
        email: Email = Email("test@example.com"),
        name: String = "테스트 사용자",
        status: UserStatus = UserStatus.ACTIVE
    ): User = User.reconstitute(
        id = id,
        email = email,
        name = name,
        status = status,
        createdAt = Instant.now()
    )

    fun createCreateUserCommand(
        email: String = "test@example.com",
        name: String = "테스트 사용자"
    ): CreateUserCommand = CreateUserCommand(
        email = email,
        name = name
    )
}

// 테스트에서 사용
@Test
fun `사용자를 생성할 수 있어요`() {
    val user = UserTestFixtures.createUser(
        email = Email("custom@example.com")
    )
    // ...
}
```

---

## TEST-009: 에러 케이스 테스트

성공 케이스뿐 아니라 실패 케이스도 필수 테스트

```kotlin
class CreateUserServiceTest {

    @Test
    fun `사용자를 생성할 수 있어요`() {
        // 성공 케이스
    }

    @Test
    fun `중복 이메일로 생성 시 EmailAlreadyExists 에러를 반환해요`() {
        // Given
        val existingEmail = Email("existing@example.com")
        userRepository.save(createUser(email = existingEmail))

        // When
        val result = createUserService.execute(
            CreateUserCommand(email = existingEmail.value, name = "테스트")
        )

        // Then
        result.isFailure shouldBe true
        result.errorOrNull() shouldBeInstanceOf UserError.EmailAlreadyExists::class
    }

    @Test
    fun `잘못된 이메일 형식으로 생성 시 InvalidEmail 에러를 반환해요`() {
        // ...
    }
}
```

---

## TEST-010: 테스트 실행

```bash
# 전체 테스트
make test

# 특정 모듈 테스트
./gradlew :modules:domains:user:test

# 특정 테스트 클래스
./gradlew :modules:domains:user:test --tests "UserTest"

# 특정 테스트 메서드
./gradlew :modules:domains:user:test --tests "UserTest.사용자를 생성할 수 있어요"

# 아키텍처 테스트
./gradlew :apps:service:test --tests "*ArchitectureTest*"
```

---

## 체크리스트

- [ ] Given-When-Then 구조 사용
- [ ] 한글 백틱 메서드명 사용
- [ ] 각 테스트 독립적으로 실행 가능
- [ ] 도메인 로직 테스트 커버리지 80% 이상
- [ ] 성공/실패 케이스 모두 테스트
- [ ] 테스트 데이터는 팩토리 함수로 생성
- [ ] 외부 의존성만 Mock 처리
