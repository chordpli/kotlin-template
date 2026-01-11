# Quick Start - 빠른 시작 가이드

> 5분 안에 프로젝트를 실행하고 구조를 파악하는 가이드

---

## 🚀 실행하기

### 1. 요구사항
- JDK 24+
- Docker (DB용, 선택사항)

### 2. 빌드 및 실행

```bash
# 빌드
./gradlew build

# Service API 실행 (포트 8080)
./gradlew :apps:service:bootRun

# Admin Portal 실행 (포트 8081)
./gradlew :apps:admin:bootRun

# 또는 JAR 실행
java -jar apps/service/build/libs/service.jar
java -jar apps/admin/build/libs/admin.jar
```

### 3. API 테스트

**Service Swagger UI**: http://localhost:8080/swagger-ui.html
**Admin Swagger UI**: http://localhost:8081/swagger-ui.html

```bash
# 사용자 생성
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"email": "test@example.com", "firstName": "홍", "lastName": "길동"}'

# 사용자 조회
curl http://localhost:8080/api/v1/users/{id}

# 사용자 목록 (커서 페이지네이션)
curl "http://localhost:8080/api/v1/users?limit=10"

# 다음 페이지
curl "http://localhost:8080/api/v1/users?cursor={nextCursor}&limit=10"
```

---

## 📁 폴더 구조 한눈에 보기

```
새 기능 개발할 때 수정하는 파일들
──────────────────────────────

modules/user/                        # 도메인 모듈
├── domain/
│   ├── model/User.kt               # ⭐ 비즈니스 로직 여기!
│   ├── vo/*.kt                     # 값 객체들
│   └── event/*.kt                  # 도메인 이벤트
│
├── application/
│   ├── port/input/*.kt             # UseCase 인터페이스
│   ├── service/*.kt                # ⭐ UseCase 구현체
│   └── dto/*.kt                    # Request/Response DTO
│
└── adapter/
    ├── input/web/                  # ⭐ Controller
    └── output/persistence/         # ⭐ JPA Entity, Repository

apps/service/                        # Service API (포트 8080)
└── src/main/kotlin/com/template/service/
    ├── ServiceApplication.kt       # 진입점
    ├── config/                     # 설정
    └── web/                        # 예외 처리 등

apps/admin/                          # Admin Portal (포트 8081)
└── src/main/kotlin/com/template/admin/
    ├── AdminApplication.kt         # 진입점
    └── web/user/                   # Admin 전용 컨트롤러
```

---

## 🔄 요청 흐름 따라가기

```
HTTP 요청
    │
    ▼
UserController.kt          ← Request DTO 받음
    │
    ▼
CreateUserUseCase          ← Command 객체로 변환
    │
    ▼
CreateUserService.kt       ← 비즈니스 로직 조율
    │
    ▼
User.create()              ← 순수 도메인 로직
    │
    ▼
UserRepositoryAdapter.kt   ← DB 저장
    │
    ▼
HTTP 응답 (UserResponse)
```

---

## ✍️ 새 API 추가하기 (5단계)

### 예: "사용자 비밀번호 변경" 기능

**1단계: Command/Query 정의**
```kotlin
// application/port/input/ChangePasswordUseCase.kt
data class ChangePasswordCommand(
    val userId: Long,
    val currentPassword: String,
    val newPassword: String,
) : Command

interface ChangePasswordUseCase : UseCase<ChangePasswordCommand, User>
```

**2단계: Domain 로직 추가**
```kotlin
// domain/model/User.kt
fun changePassword(currentPassword: String, newPassword: String) {
    // 비즈니스 규칙 검증
    require(verifyPassword(currentPassword)) { "Current password is incorrect" }
    require(newPassword.length >= 8) { "Password must be at least 8 characters" }

    this._password = hashPassword(newPassword)
    registerEvent(PasswordChangedEvent(userId = id))
}
```

**3단계: Service 구현**
```kotlin
// application/service/UserServices.kt
@Service
class ChangePasswordService(
    private val userRepository: UserRepositoryPort,
    private val eventPublisher: EventPublisher,
) : ChangePasswordUseCase {
    override fun execute(command: ChangePasswordCommand): User {
        val user = userRepository.findById(UserId.from(command.userId))
            ?: throw UserNotFoundException(UserId.from(command.userId))

        user.changePassword(command.currentPassword, command.newPassword)

        val savedUser = userRepository.save(user)
        eventPublisher.publishAll(savedUser.domainEvents())
        savedUser.clearDomainEvents()

        return savedUser
    }
}
```

**4단계: DTO 정의**
```kotlin
// application/dto/UserDto.kt
data class ChangePasswordRequest(
    @field:NotBlank val currentPassword: String,
    @field:Size(min = 8) val newPassword: String,
)
```

**5단계: Controller 추가**
```kotlin
// adapter/input/web/UserController.kt
@PatchMapping("/{id}/password")
fun changePassword(
    @PathVariable id: Long,
    @Valid @RequestBody request: ChangePasswordRequest,
): UserResponse {
    val user = changePasswordUseCase.execute(
        ChangePasswordCommand(
            userId = id,
            currentPassword = request.currentPassword,
            newPassword = request.newPassword,
        )
    )
    return UserResponse.from(user)
}
```

---

## 🧪 테스트 실행

```bash
# 전체 테스트
./gradlew test

# 특정 모듈만
./gradlew :modules:user:test

# 아키텍처 테스트만
./gradlew :apps:service:test --tests "*ArchitectureTest*"
```

---

## 📋 코드 품질 체크

```bash
# Kotlin 린터
./gradlew ktlintCheck

# 린터 자동 수정
./gradlew ktlintFormat

# 정적 분석
./gradlew detekt
```

---

## 🔧 주요 설정 파일

| 파일 | 용도 |
|-----|------|
| `gradle/libs.versions.toml` | 의존성 버전 중앙 관리 |
| `settings.gradle.kts` | 모듈 구성 |
| `gradle/plugins/` | 커스텀 빌드 로직 |
| `apps/service/src/main/resources/application.yml` | Service API 설정 |
| `apps/admin/src/main/resources/application.yml` | Admin Portal 설정 |

---

## 💡 자주 쓰는 명령어

```bash
# 클린 빌드
./gradlew clean build

# 의존성 트리 확인
./gradlew :modules:user:dependencies

# 테스트 리포트
open apps/service/build/reports/tests/test/index.html

# API 문서
open http://localhost:8080/swagger-ui.html
```

---

## 📚 다음 단계

1. [ARCHITECTURE.md](./ARCHITECTURE.md) - 상세 아키텍처 문서
2. 코드 따라가기: `UserController` → `CreateUserService` → `User.create()`
3. 테스트 코드 살펴보기: `apps/service/src/test/`
4. Admin 컨트롤러 확인: `apps/admin/src/main/kotlin/.../AdminUserController.kt`
