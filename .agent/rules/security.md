# Security Rules

OWASP Top 10 기반 보안 규칙이에요. 보안 위반은 머지 차단 사유가 돼요.

---

## SEC-001: 하드코딩된 시크릿 금지

코드에 API 키, 비밀번호, 토큰 등을 직접 작성 금지

```kotlin
// ❌ 금지
val apiKey = "sk-1234567890abcdef"
val dbPassword = "password123"
val jwtSecret = "my-secret-key"

// ✅ 허용
@Value("\${api.key}")
private lateinit var apiKey: String

// 또는 환경변수
val apiKey = System.getenv("API_KEY")
```

**검출 패턴**:
- `password\s*=\s*["']`
- `secret\s*=\s*["']`
- `api[_-]?key\s*=\s*["']`
- `token\s*=\s*["']`
- `Bearer [A-Za-z0-9-_]+`

**Hook 검증**: `hooks/ktlint-format.sh`

---

## SEC-002: SQL Injection 방지

동적 쿼리 생성 시 파라미터 바인딩 필수

```kotlin
// ❌ 금지 - 문자열 연결
@Query("SELECT u FROM User u WHERE u.email = '$email'")
fun findByEmail(email: String): User?

// ❌ 금지 - 문자열 템플릿
val query = "SELECT * FROM users WHERE email = '${email}'"

// ✅ 허용 - 파라미터 바인딩
@Query("SELECT u FROM User u WHERE u.email = :email")
fun findByEmail(@Param("email") email: String): User?

// ✅ 허용 - JPA Criteria/QueryDSL
queryFactory
    .selectFrom(user)
    .where(user.email.eq(email))
    .fetchOne()
```

---

## SEC-003: Soft Delete 조건

Repository `@Query`에서 `deletedAt IS NULL` 조건 필수

```kotlin
// ❌ 금지 - 삭제된 데이터 조회 가능
@Query("SELECT u FROM UserJpaEntity u WHERE u.email = :email")
fun findByEmail(email: String): UserJpaEntity?

// ✅ 허용 - Soft Delete 조건 포함
@Query("SELECT u FROM UserJpaEntity u WHERE u.email = :email AND u.deletedAt IS NULL")
fun findByEmail(email: String): UserJpaEntity?

// ✅ 허용 - @Where 어노테이션 사용 (Entity 레벨)
@Entity
@Where(clause = "deleted_at IS NULL")
class UserJpaEntity(...)
```

---

## SEC-004: 입력값 검증

Controller/Handler에서 모든 입력값 검증 필수

```kotlin
// ✅ 요청 DTO에 validation 적용
data class CreateUserRequest(
    @field:NotBlank(message = "이메일은 필수예요")
    @field:Email(message = "올바른 이메일 형식이 아니에요")
    val email: String,

    @field:NotBlank(message = "이름은 필수예요")
    @field:Size(min = 2, max = 50, message = "이름은 2~50자여야 해요")
    val name: String
)

// ✅ Controller에서 @Valid 사용
@PostMapping("/users")
fun createUser(@Valid @RequestBody request: CreateUserRequest): ResponseEntity<*>
```

---

## SEC-005: 민감정보 로깅 금지

비밀번호, 토큰, 개인정보 등을 로그에 출력 금지

```kotlin
// ❌ 금지
logger.info("User login: email=${user.email}, password=${user.password}")
logger.debug("Token: $accessToken")

// ✅ 허용 - 마스킹 처리
logger.info("User login: email=${maskEmail(user.email)}")
logger.debug("Token: ${accessToken.take(10)}...")

// ✅ 허용 - ID만 로깅
logger.info("User login: userId=${user.id}")
```

---

## SEC-006: 인증/인가 검증

보호된 리소스 접근 시 인증/인가 검증 필수

```kotlin
// ✅ Spring Security 어노테이션
@PreAuthorize("hasRole('ADMIN')")
@GetMapping("/admin/users")
fun getUsers(): List<UserResponse>

// ✅ 리소스 소유권 검증 (Result 타입 사용 - ARCH-007 준수)
// Application Service에서 검증
class GetUserService(
    private val userRepository: UserRepositoryPort
) : GetUserUseCase {
    override fun execute(query: GetUserQuery, requesterId: UserId): Result<User, UserError> {
        val user = userRepository.findById(query.userId)
            ?: return Result.failure(UserError.NotFound(query.userId))

        // 소유권 검증
        if (user.id != requesterId && !query.hasAdminRole) {
            return Result.failure(UserError.AccessDenied(query.userId))
        }
        return Result.success(user)
    }
}

// Controller에서 Result 처리
@GetMapping("/{id}")
fun getUser(
    @PathVariable id: Long,
    @AuthenticationPrincipal user: UserPrincipal
): UserResponse {
    val result = getUserUseCase.execute(
        GetUserQuery(UserId(id), hasAdminRole = user.hasRole("ADMIN")),
        requesterId = user.userId
    )
    return result.fold(
        onSuccess = { UserResponse.from(it) },
        onFailure = { throw it.toException() }  // GlobalExceptionHandler에서 처리
    )
}
```

**주의**: Domain/Application 레이어에서는 `throw`를 사용하지 않고 `Result`를 반환해요.
Controller에서만 예외로 변환하여 Spring이 처리하도록 해요.

---

## SEC-007: CORS 설정

프로덕션 환경에서 와일드카드(*) CORS 금지

```kotlin
// ❌ 금지 (프로덕션)
@CrossOrigin(origins = ["*"])

// ✅ 허용
@CrossOrigin(origins = ["\${cors.allowed-origins}"])

// ✅ 허용 - 설정 파일에서 관리
@Configuration
class CorsConfig {
    @Value("\${cors.allowed-origins}")
    private lateinit var allowedOrigins: List<String>
}
```

---

## SEC-008: 에러 메시지 정보 노출 금지

내부 시스템 정보가 포함된 에러 메시지 클라이언트 반환 금지

```kotlin
// ❌ 금지 - 스택트레이스 노출
@ExceptionHandler(Exception::class)
fun handleException(e: Exception): ResponseEntity<*> {
    return ResponseEntity.status(500).body(e.stackTraceToString())
}

// ✅ 허용 - 일반화된 메시지
@ExceptionHandler(Exception::class)
fun handleException(e: Exception): ResponseEntity<ProblemDetail> {
    logger.error("Unexpected error", e)  // 서버 로그에만 기록
    return ResponseEntity.status(500).body(
        ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 오류가 발생했어요. 잠시 후 다시 시도해 주세요."
        )
    )
}
```

---

## 검증 체크리스트

- [ ] 코드에 하드코딩된 시크릿 없음
- [ ] 동적 쿼리는 파라미터 바인딩 사용
- [ ] Repository 쿼리에 deletedAt IS NULL 조건 포함
- [ ] Controller 입력값 검증(@Valid) 적용
- [ ] 로그에 민감정보 출력 없음
- [ ] 보호된 리소스에 인증/인가 적용
- [ ] CORS 설정 적절히 제한
- [ ] 에러 메시지에 시스템 정보 미포함
