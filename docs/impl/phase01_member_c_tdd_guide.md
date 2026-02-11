# Phase 01: Member C (Gatekeeper) TDD 구현 가이드

> **목표**: 테스트를 먼저 작성하고 (RED), 구현으로 통과시키고 (GREEN), 리팩토링 (REFACTOR)
> **원칙**: 모든 파일은 테스트 → 구현 순서로 진행해요

---

## 현재 진행 상태 (2026-02-09 기준)

### Phase 1: 도메인 레이어 ✅ 완전 완료 (코드 + 테스트 모두 GREEN)
- ✅ Value Objects: `HashedPassword`, `UserRole` 완전 구현 + 테스트 통과
- ✅ Error Types: `AuthError` sealed interface with 9 error types + 테스트 통과
- ✅ Domain Model: `RefreshToken` 완전 구현 + 테스트 통과
- ✅ Events: `UserLoggedInEvent`, `UserLoggedOutEvent`, `UserLockedEvent`, `UserPasswordChangedEvent` + 테스트 통과
- ✅ User 엔티티 확장: `passwordHash`, `role`, `failedLoginAttempts`, `lockedUntil` 필드 + 인증 메서드 + 테스트 통과
- ✅ UserStatus 확장: `LOCKED` 추가, `canLogin()` 구현 + 테스트 통과
- ✅ MaskingUtils: PII 마스킹 유틸리티 + 테스트 통과

### Phase 2: 출력 포트 ✅ 완전 완료
- ✅ Ports: `PasswordEncoderPort`, `TokenProviderPort`, `RefreshTokenCachePort` 인터페이스
- ✅ UseCases: `AuthenticateUseCase`, `RefreshTokenUseCase`, `LogoutUseCase` 인터페이스

### Phase 3: 서비스 레이어 ✅ 완전 완료 (15개 테스트 모두 GREEN)
- ✅ `CreateUserService` 확장 완료 (비밀번호 해싱 추가)
- ✅ `AuthenticateService` — 구현 완료, 테스트 7개 GREEN (SEC-04/05/07)
- ✅ `RefreshTokenService` — 구현 완료, 테스트 5개 GREEN (SEC-13/14/15)
- ✅ `LogoutService` — 구현 완료, 테스트 3개 GREEN

### Phase 4: 어댑터 레이어 🎯 TODO 구현 필요 (테스트 작성 완료 = TDD RED)
- 🎯 `Argon2PasswordEncoderAdapter` — 스텁 + 테스트 4개 RED (SEC-01)
- 🎯 `JwtTokenProviderAdapter` — 스텁 + 테스트 8개 RED (SEC-09/10/11)
- 🎯 `RedisRefreshTokenCacheAdapter` — 스텁 (통합 테스트 필요)
- ✅ DB Migration: `V2__add_auth_columns.sql` 완성
- ✅ `UserJpaEntity` + `UserMapper` 인증 필드 매핑 완료
- ✅ `UserServiceConfig` Bean 등록 완료

### Phase 5: 웹 계층 + 통합 테스트 ❌ 미착수
- ❌ `JwtAuthenticationFilter` — 스텁만 존재
- ❌ `SecurityConfig` — 미착수
- ❌ `AuthController` 엔드포인트 연결 — 미착수
- ❌ 통합 테스트 — 미착수

### 테스트 현황 요약

| 구분 | 상태 | 테스트 수 |
|------|------|-----------|
| 도메인 테스트 (Phase 1) | ✅ GREEN | 151개 통과 |
| 서비스 테스트 (Phase 3) | ✅ GREEN | 15개 통과 |
| 어댑터 테스트 (Phase 4) | 🔴 RED (의도적) | 4개 실패 (TODO 스텁) |
| **합계** | | **166 GREEN / 4 RED** |

### 다음 구현 순서 (권장) 🎯
1. **Argon2PasswordEncoderAdapter** — 외부 의존성 없음, 가장 단순 (4개 RED)
2. **JwtTokenProviderAdapter** — RSA 키 로딩 + JJWT 라이브러리 사용 (8개 RED)
3. **RedisRefreshTokenCacheAdapter** — Redis 연동 (통합 테스트 필요)
4. **JwtAuthenticationFilter + SecurityConfig** — 웹 계층
5. **AuthController 연결 + 통합 테스트** — 최종 검증

> **구현 가이드**: [Phase 4~5 Adapter Implementation Doc](./phase04_05_adapter_impldoc.md) 참고

---

## 전체 구현 로드맵

```
Phase 1: 도메인 확장     ✅ 완전 완료 (코드 + 테스트 GREEN)
Phase 2: 출력 포트 정의   ✅ 완전 완료
Phase 3: 서비스 구현      ✅ 완전 완료 (15개 테스트 GREEN)
Phase 4: 어댑터 구현      🎯 스텁 + 테스트 RED → 메서드 구현 필요
Phase 5: 웹 계층 + 통합   ❌ 미착수
```

### 의존 관계 (구현 순서 중요!)

```
Phase 1 (도메인) ─── 독립적, 가장 먼저
    │
Phase 2 (포트) ─── Phase 1에 의존
    │
Phase 3 (서비스) ── Phase 1 + 2에 의존
    │
Phase 4 (어댑터) ── Phase 2에 의존 (서비스와 병렬 가능)
    │
Phase 5 (웹/통합) ─ 모든 Phase에 의존
```

### 병렬 작업 가능 영역

| 병렬 그룹 | 작업 A | 작업 B |
|-----------|--------|--------|
| **Phase 1** | Value Objects (HashedPassword, UserRole) | AuthError 정의 |
| **Phase 1** | 신규 Events 작성 | UserStatus 확장 (LOCKED 추가) |
| **Phase 3** | AuthenticateService | RefreshTokenService |
| **Phase 4** | Argon2Adapter | JwtTokenAdapter |
| **Phase 4** | RedisAdapter | DB Migration (V2) |

---

## Phase 1: 도메인 레이어 확장

### 1.1 Value Object - `HashedPassword` ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/vo/HashedPassword.kt
```

**이미 구현된 내용**:
- ✅ `@JvmInline value class` with private constructor
- ✅ 팩토리 메서드: `of()` (유효성 검증 포함), `fromStorage()` (영속성 복원용), `dummy()` (테스트용)
- ✅ `isValidHash()`: Argon2id/bcrypt 포맷 검증
- ✅ `toString()`: `"[PROTECTED]"` 반환
- ✅ 테스트 파일: `HashedPasswordTest.kt` (스텁 생성됨)

**주의사항**:
- ⚠️ **직접 생성자 호출 불가** (private): `HashedPassword("...")` ❌
- ✅ 반드시 팩토리 메서드 사용: `HashedPassword.of("...")`, `HashedPassword.dummy()`

#### 테스트 작성 가이드 (RED → GREEN)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/vo/HashedPasswordTest.kt
```

**테스트해야 할 케이스**:
1. `of()` - Argon2id/bcrypt 포맷 생성 성공
2. `of()` - 잘못된 포맷은 IllegalArgumentException
3. `fromStorage()` - 검증 없이 복원
4. `dummy()` - 테스트용 더미 생성
5. `toString()` - `[PROTECTED]` 반환 확인
6. 동등성 - 같은 해시값이면 동등

---

### 1.2 Value Object - `UserRole` ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/vo/UserRole.kt
```

**이미 구현된 내용**:
- ✅ `enum class UserRole` with `USER`, `ADMIN`
- ✅ `hasAdminPrivileges()`: ADMIN 여부 확인
- ✅ `toAuthority()`: Spring Security 호환 권한 문자열 반환 (`"ROLE_USER"`, `"ROLE_ADMIN"`)
- ✅ 테스트 파일: `UserRoleTest.kt` (스텁 생성됨)

#### 테스트 작성 가이드 (RED → GREEN)

**테스트해야 할 케이스**:
1. `USER.hasAdminPrivileges()` = false
2. `ADMIN.hasAdminPrivileges()` = true
3. `USER.toAuthority()` = "ROLE_USER"
4. `ADMIN.toAuthority()` = "ROLE_ADMIN"
5. 모든 enum 값 존재 확인

---

### 1.3 UserStatus 확장 - `LOCKED` 추가 ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/vo/UserStatus.kt
```

**이미 구현된 내용**:
- ✅ `LOCKED` enum 값 추가
- ✅ `canLogin()`: ACTIVE, PENDING_VERIFICATION만 true 반환
- ✅ `canBeUnlocked()`: LOCKED 상태만 true 반환
- ✅ 기존 테스트 파일: `UserStatusTest.kt` (기존에 있음)

#### 테스트 작성 가이드 (기존 테스트 확장)

**추가 테스트 케이스**:
1. `LOCKED.canLogin()` = false
2. `LOCKED.canBeUnlocked()` = true
3. `ACTIVE.canLogin()` = true
4. `PENDING_VERIFICATION.canLogin()` = true

---

### 1.4 Error Types - `AuthError` ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/error/AuthError.kt
```

**이미 구현된 내용**:
- ✅ `sealed interface AuthError : DomainError`
- ✅ 9개 에러 타입 정의:
  - `InvalidCredentials` - 잘못된 이메일/비밀번호
  - `AccountLocked(userId, lockedUntil)` - 계정 잠금
  - `AccountSuspended(userId)` - 계정 정지
  - `AccountDeleted(userId)` - 계정 삭제
  - `EmailAlreadyExists(email)` - 이메일 중복
  - `InvalidToken(reason)` - 유효하지 않은 토큰
  - `TokenExpired` - 토큰 만료
  - `RefreshTokenNotFound` - 리프레시 토큰 없음
  - `LoginNotAllowed(reason)` - 로그인 불가
- ✅ 테스트 파일: `AuthErrorTest.kt` (스텁 생성됨)

#### 테스트 작성 가이드 (RED → GREEN)

**테스트해야 할 케이스**:
1. 각 에러 타입 생성 및 메시지 확인
2. `DomainError` 인터페이스 준수 확인
3. sealed interface 계층 구조 확인

---

### 1.5 Domain Events - Auth 관련 이벤트 ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/event/UserEvent.kt
```

**이미 구현된 내용**:
- ✅ `UserLoggedInEvent(userId, deviceInfo?)`
- ✅ `UserLoggedOutEvent(userId)`
- ✅ `UserLockedEvent(userId, failedAttempts)`
- ✅ `UserPasswordChangedEvent(userId)`
- ✅ 모든 이벤트는 `UserEvent` 상속
- ✅ 테스트 파일: `AuthEventTest.kt` (스텁 생성됨)

#### 테스트 작성 가이드 (기존 UserEventTest 확장)

**추가 테스트 케이스**:
1. `UserLoggedInEvent` - userId, deviceInfo 포함 확인
2. `UserLoggedOutEvent` - userId 포함 확인
3. `UserLockedEvent` - userId, failedAttempts 포함 확인
4. `UserPasswordChangedEvent` - userId 포함 확인
5. 각 이벤트의 `aggregateType` = "User" 확인

---

### 1.6 User 엔티티 확장 (핵심!) ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/model/User.kt
```

**이미 구현된 내용**:
- ✅ 필드 추가: `passwordHash`, `role`, `failedLoginAttempts`, `lockedUntil`
- ✅ `create()` 팩토리: passwordHash, role 파라미터 추가
- ✅ `reconstitute()` 팩토리: 인증 필드 모두 포함
- ✅ 상수: `MAX_FAILED_LOGIN_ATTEMPTS = 5`, `LOCK_DURATION_MINUTES = 30`
- ✅ 메서드:
  - `canLogin()`: 상태 + 잠금 확인, 자동 해제 포함
  - `recordLoginSuccess(deviceInfo?)`: 실패 횟수 초기화, 이벤트 발행
  - `recordLoginFailure()`: 5회 실패 시 계정 잠금
  - `changePassword(newPasswordHash)`: 비밀번호 변경, 이벤트 발행
- ✅ 테스트 파일: `UserAuthTest.kt` (스텁 생성됨), `UserTest.kt` (기존, 수정됨)

#### 테스트 작성 가이드 (RED → GREEN)

파일: `modules/domains/user/src/test/kotlin/com/template/user/domain/model/UserAuthTest.kt`

**핵심 테스트 케이스**:
1. **create() 확장**:
   - passwordHash, role 포함 생성
   - 기본 role = USER
   - 초기 failedLoginAttempts = 0, lockedUntil = null

2. **recordLoginSuccess()**:
   - lastLoginAt 업데이트
   - failedLoginAttempts = 0 초기화
   - UserLoggedInEvent 발행
   - DELETED/SUSPENDED 상태에서는 실패

3. **recordLoginFailure()**:
   - 실패 횟수 증가
   - 5회 실패 시 LOCKED 상태로 변경
   - lockedUntil = 현재 + 30분
   - UserLockedEvent 발행

4. **canLogin()**:
   - ACTIVE, PENDING_VERIFICATION = true
   - LOCKED, SUSPENDED, DELETED = false
   - 잠금 시간 경과 시 자동 해제

5. **changePassword()**:
   - passwordHash 변경
   - UserPasswordChangedEvent 발행

---

### 1.7 RefreshToken 도메인 모델 ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/model/RefreshToken.kt
```

**이미 구현된 내용**:
- ✅ `data class RefreshToken` with `RefreshTokenId`
- ✅ `RefreshTokenId` - `@JvmInline value class` with TSID
- ✅ 팩토리 메서드:
  - `create(userId, tokenHash, deviceInfo?)`: 14일 TTL
  - `rotateFrom(oldToken, newTokenHash)`: 토큰 갱신
- ✅ 메서드:
  - `isExpired()`: 만료 확인
  - `ttlSeconds()`: 남은 시간(초)
- ✅ 테스트 파일: `RefreshTokenTest.kt` (스텁 생성됨)

#### 테스트 작성 가이드 (RED → GREEN)

**핵심 테스트 케이스**:
1. **create()**:
   - 새 토큰 생성
   - expiresAt = 현재 + 14일
   - rotatedFrom = null

2. **rotateFrom()**:
   - 새 ID 생성
   - userId, deviceInfo는 oldToken에서 복사
   - tokenHash는 새 값
   - rotatedFrom = oldToken.id

3. **만료 검증**:
   - 만료되지 않은 토큰: isExpired() = false
   - 만료된 토큰: isExpired() = true
   - ttlSeconds() 정확성

#### TEST FIRST (RED)

기존 `UserStatusTest.kt`에 추가할 테스트:

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/vo/UserStatusTest.kt (기존 파일에 추가)
```

```kotlin
// 기존 테스트 클래스 안에 추가

@Nested
@DisplayName("LOCKED 상태")
inner class Locked {
    @Test
    fun `LOCKED 상태에서는 로그인할 수 없어요`() {
        assertThat(UserStatus.LOCKED.canLogin()).isFalse()
    }

    @Test
    fun `LOCKED 상태에서는 활성화할 수 없어요`() {
        assertThat(UserStatus.LOCKED.canBeActivated()).isFalse()
    }

    @Test
    fun `LOCKED 상태에서 잠금 해제할 수 있어요`() {
        assertThat(UserStatus.LOCKED.canBeUnlocked()).isTrue()
    }
}

@Nested
@DisplayName("canLogin 확장")
inner class CanLoginExtended {
    @Test
    fun `PENDING_VERIFICATION 상태에서도 로그인할 수 있어요`() {
        // 스펙 요구사항: PENDING_VERIFICATION + ACTIVE 모두 로그인 가능
        assertThat(UserStatus.PENDING_VERIFICATION.canLogin()).isTrue()
    }

    @Test
    fun `ACTIVE 상태에서 로그인할 수 있어요`() {
        assertThat(UserStatus.ACTIVE.canLogin()).isTrue()
    }

    @Test
    fun `INACTIVE 상태에서는 로그인할 수 없어요`() {
        assertThat(UserStatus.INACTIVE.canLogin()).isFalse()
    }

    @Test
    fun `SUSPENDED 상태에서는 로그인할 수 없어요`() {
        assertThat(UserStatus.SUSPENDED.canLogin()).isFalse()
    }

    @Test
    fun `DELETED 상태에서는 로그인할 수 없어요`() {
        assertThat(UserStatus.DELETED.canLogin()).isFalse()
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/vo/UserStatus.kt (기존 파일 수정)
```

**변경 사항**:
1. `LOCKED` enum 값 추가 (SUSPENDED 뒤에)
2. `canLogin()` 변경: `this in listOf(ACTIVE, PENDING_VERIFICATION)`로 확장
   - **주의**: 기존은 `this == ACTIVE`인데, 스펙에서 PENDING_VERIFICATION도 로그인 가능
3. `canBeUnlocked(): Boolean = this == LOCKED` 추가
4. `canBeSuspended()`에 LOCKED 포함 여부 결정 (포함 권장)

---

### 1.4 Domain Error - `AuthError`

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/error/AuthErrorTest.kt
```

```kotlin
package com.template.user.domain.error

import com.template.common.error.DomainError
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("AuthError")
class AuthErrorTest {

    @Nested
    @DisplayName("DomainError 구현")
    inner class DomainErrorContract {
        @Test
        fun `InvalidCredentials는 DomainError를 구현해요`() {
            val error: DomainError = AuthError.InvalidCredentials
            assertThat(error.code).isEqualTo("AUTH_INVALID_CREDENTIALS")
            assertThat(error.message).isNotBlank()
        }

        @Test
        fun `TokenExpired는 DomainError를 구현해요`() {
            val error: DomainError = AuthError.TokenExpired
            assertThat(error.code).isEqualTo("AUTH_TOKEN_EXPIRED")
        }

        @Test
        fun `AccountLocked는 userId와 lockedUntil을 포함해요`() {
            val userId = UserId.generate()
            val lockedUntil = Instant.now().plusSeconds(1800)
            val error = AuthError.AccountLocked(userId, lockedUntil)

            assertThat(error.code).isEqualTo("AUTH_ACCOUNT_LOCKED")
            assertThat(error.userId).isEqualTo(userId)
            assertThat(error.lockedUntil).isEqualTo(lockedUntil)
        }

        @Test
        fun `EmailAlreadyExists는 이메일 정보를 포함해요`() {
            val email = Email.of("test@example.com")
            val error = AuthError.EmailAlreadyExists(email)

            assertThat(error.code).isEqualTo("AUTH_EMAIL_ALREADY_EXISTS")
            assertThat(error.email).isEqualTo(email)
        }
    }

    @Nested
    @DisplayName("보안 원칙")
    inner class SecurityPrinciples {
        @Test
        fun `InvalidCredentials는 사용자 존재 여부를 노출하지 않아요`() {
            val error = AuthError.InvalidCredentials
            // 메시지에 "이메일 없음", "사용자 없음" 같은 구체적 정보가 없어야 해요
            assertThat(error.message).doesNotContain("not found")
            assertThat(error.message).doesNotContain("없음")
        }
    }

    @Nested
    @DisplayName("모든 에러 타입 존재 확인")
    inner class Completeness {
        @Test
        fun `모든 필수 에러 타입이 정의되어 있어요`() {
            // sealed interface의 모든 하위 타입이 존재하는지 확인
            val errors: List<AuthError> = listOf(
                AuthError.InvalidCredentials,
                AuthError.TokenExpired,
                AuthError.TokenInvalid("test"),
                AuthError.RefreshTokenNotFound,
                AuthError.RefreshTokenExpired,
                AuthError.AccountLocked(UserId.generate(), Instant.now()),
                AuthError.AccountSuspended(UserId.generate()),
                AuthError.AccountDeleted(UserId.generate()),
                AuthError.EmailAlreadyExists(Email.of("test@example.com")),
            )

            assertThat(errors).hasSize(9)
            errors.forEach { error ->
                assertThat(error.code).isNotBlank()
                assertThat(error.message).isNotBlank()
            }
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/error/AuthError.kt
```

**구현 가이드**:
- `sealed interface AuthError : DomainError`
- 스펙 문서의 에러 코드 체계 (Section 8) 참조
- `data object` 사용: InvalidCredentials, TokenExpired, RefreshTokenNotFound, RefreshTokenExpired
- `data class` 사용: TokenInvalid(reason), AccountLocked(userId, lockedUntil), AccountSuspended(userId), AccountDeleted(userId), EmailAlreadyExists(email)

---

### 1.5 Domain Events 확장

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/event/AuthEventTest.kt
```

```kotlin
package com.template.user.domain.event

import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("Auth Domain Events")
class AuthEventTest {

    @Test
    fun `UserLoggedInEvent는 userId와 loginAt을 포함해요`() {
        val userId = UserId.generate()
        val loginAt = Instant.now()
        val event = UserLoggedInEvent(userId = userId, loginAt = loginAt)

        assertThat(event.userId).isEqualTo(userId)
        assertThat(event.loginAt).isEqualTo(loginAt)
        assertThat(event.aggregateType).isEqualTo("User")
        assertThat(event.eventId).isGreaterThan(0)
        assertThat(event.occurredAt).isNotNull()
    }

    @Test
    fun `UserLoggedOutEvent는 allDevices 플래그를 포함해요`() {
        val userId = UserId.generate()
        val event = UserLoggedOutEvent(
            userId = userId,
            logoutAt = Instant.now(),
            allDevices = true,
        )

        assertThat(event.allDevices).isTrue()
    }

    @Test
    fun `UserLockedEvent는 잠금 시간과 사유를 포함해요`() {
        val userId = UserId.generate()
        val lockedUntil = Instant.now().plusSeconds(1800)
        val event = UserLockedEvent(
            userId = userId,
            lockedUntil = lockedUntil,
            reason = "Maximum login attempts exceeded",
        )

        assertThat(event.lockedUntil).isEqualTo(lockedUntil)
        assertThat(event.reason).contains("Maximum login attempts")
    }

    @Test
    fun `UserPasswordChangedEvent는 userId를 포함해요`() {
        val userId = UserId.generate()
        val event = UserPasswordChangedEvent(userId = userId)

        assertThat(event.userId).isEqualTo(userId)
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/event/UserEvent.kt (기존 파일에 추가)
```

**추가할 이벤트 클래스들**:
- `UserLoggedInEvent(userId, loginAt)` : UserEvent 상속
- `UserLoggedOutEvent(userId, logoutAt, allDevices)` : UserEvent 상속
- `UserLockedEvent(userId, lockedUntil, reason)` : UserEvent 상속
- `UserPasswordChangedEvent(userId)` : UserEvent 상속

**패턴 참조**: 기존 `UserCreatedEvent` 패턴을 따라요.

---

### 1.6 User 엔티티 확장 (핵심!)

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/model/UserAuthTest.kt
```

```kotlin
package com.template.user.domain.model

import com.template.common.result.errorOrNull
import com.template.user.domain.error.AuthError
import com.template.user.domain.event.UserLockedEvent
import com.template.user.domain.event.UserLoggedInEvent
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("User Aggregate - Auth 기능")
class UserAuthTest {

    private fun createTestUser(
        email: String = "test@example.com",
        firstName: String = "John",
        lastName: String = "Doe",
        passwordHash: HashedPassword = HashedPassword.dummy(),
        role: UserRole = UserRole.USER,
    ): User = User.create(
        email = Email.of(email),
        name = UserName.of(firstName, lastName),
        passwordHash = passwordHash,
        role = role,
    )

    private fun createActiveUser(): User {
        val user = createTestUser()
        user.activate()
        user.clearDomainEvents()
        return user
    }

    @Nested
    @DisplayName("create() 확장 - 비밀번호/역할 포함")
    inner class CreateWithAuth {
        @Test
        fun `비밀번호 해시와 역할을 포함하여 생성할 수 있어요`() {
            val hash = HashedPassword.dummy()
            val user = createTestUser(passwordHash = hash, role = UserRole.USER)

            assertThat(user.passwordHash).isEqualTo(hash)
            assertThat(user.role).isEqualTo(UserRole.USER)
            assertThat(user.failedLoginAttempts).isEqualTo(0)
            assertThat(user.lockedUntil).isNull()
            assertThat(user.status).isEqualTo(UserStatus.PENDING_VERIFICATION)
        }

        @Test
        fun `기본 역할은 USER예요`() {
            val user = User.create(
                email = Email.of("test@example.com"),
                name = UserName.of("John", "Doe"),
                passwordHash = HashedPassword.dummy(),
            )

            assertThat(user.role).isEqualTo(UserRole.USER)
        }
    }

    @Nested
    @DisplayName("reconstitute() 확장")
    inner class ReconstituteWithAuth {
        @Test
        fun `인증 필드를 포함하여 복원할 수 있어요`() {
            val userId = com.template.user.domain.vo.UserId.generate()
            val hash = HashedPassword.dummy()
            val lockedUntil = Instant.now().plusSeconds(1800)

            val user = User.reconstitute(
                id = userId,
                email = Email.of("test@example.com"),
                name = UserName.of("John", "Doe"),
                passwordHash = hash,
                role = UserRole.ADMIN,
                status = UserStatus.LOCKED,
                lastLoginAt = Instant.now(),
                failedLoginAttempts = 3,
                lockedUntil = lockedUntil,
                createdAt = Instant.now(),
            )

            assertThat(user.passwordHash).isEqualTo(hash)
            assertThat(user.role).isEqualTo(UserRole.ADMIN)
            assertThat(user.failedLoginAttempts).isEqualTo(3)
            assertThat(user.lockedUntil).isEqualTo(lockedUntil)
            assertThat(user.domainEvents()).isEmpty() // 이벤트 없음
        }
    }

    @Nested
    @DisplayName("recordLoginSuccess()")
    inner class RecordLoginSuccess {
        @Test
        fun `로그인 성공을 기록하면 lastLoginAt이 업데이트돼요`() {
            val user = createActiveUser()

            val result = user.recordLoginSuccess()

            assertThat(result.isSuccess).isTrue()
            assertThat(user.lastLoginAt).isNotNull()
            assertThat(user.failedLoginAttempts).isEqualTo(0)
        }

        @Test
        fun `로그인 성공 시 실패 횟수가 초기화돼요`() {
            val user = createActiveUser()
            // 먼저 몇 번 실패 기록
            user.recordLoginFailure()
            user.recordLoginFailure()
            user.clearDomainEvents()

            user.recordLoginSuccess()

            assertThat(user.failedLoginAttempts).isEqualTo(0)
            assertThat(user.lockedUntil).isNull()
        }

        @Test
        fun `로그인 성공 시 UserLoggedInEvent가 발행돼요`() {
            val user = createActiveUser()

            user.recordLoginSuccess()
            val events = user.domainEvents()

            assertThat(events).anyMatch { it is UserLoggedInEvent }
        }

        @Test
        fun `DELETED 상태에서는 로그인 성공을 기록할 수 없어요`() {
            val user = createActiveUser()
            user.delete()
            user.clearDomainEvents()

            val result = user.recordLoginSuccess()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.AccountDeleted::class.java)
        }

        @Test
        fun `SUSPENDED 상태에서는 로그인 성공을 기록할 수 없어요`() {
            val user = createActiveUser()
            user.suspend()
            user.clearDomainEvents()

            val result = user.recordLoginSuccess()

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.AccountSuspended::class.java)
        }
    }

    @Nested
    @DisplayName("recordLoginFailure()")
    inner class RecordLoginFailure {
        @Test
        fun `로그인 실패를 기록하면 실패 횟수가 증가해요`() {
            val user = createActiveUser()

            user.recordLoginFailure()

            assertThat(user.failedLoginAttempts).isEqualTo(1)
        }

        @Test
        fun `5회 연속 실패하면 계정이 잠겨요`() {
            val user = createActiveUser()

            repeat(5) { user.recordLoginFailure() }

            assertThat(user.status).isEqualTo(UserStatus.LOCKED)
            assertThat(user.lockedUntil).isNotNull()
            assertThat(user.failedLoginAttempts).isEqualTo(5)
        }

        @Test
        fun `5회 실패 시 UserLockedEvent가 발행돼요`() {
            val user = createActiveUser()

            repeat(5) { user.recordLoginFailure() }
            val events = user.domainEvents()

            assertThat(events).anyMatch { it is UserLockedEvent }
        }

        @Test
        fun `잠금 시간은 현재 시간 + 30분이에요`() {
            val user = createActiveUser()
            val beforeLock = Instant.now()

            repeat(5) { user.recordLoginFailure() }

            val lockedUntil = user.lockedUntil!!
            assertThat(lockedUntil).isAfter(beforeLock.plusSeconds(1700)) // ~30분
            assertThat(lockedUntil).isBefore(beforeLock.plusSeconds(1900))
        }

        @Test
        fun `4회까지는 잠기지 않아요`() {
            val user = createActiveUser()

            repeat(4) { user.recordLoginFailure() }

            assertThat(user.status).isNotEqualTo(UserStatus.LOCKED)
            assertThat(user.lockedUntil).isNull()
            assertThat(user.failedLoginAttempts).isEqualTo(4)
        }
    }

    @Nested
    @DisplayName("canLogin()")
    inner class CanLogin {
        @Test
        fun `ACTIVE 상태면 로그인 가능해요`() {
            val user = createActiveUser()
            assertThat(user.canLogin()).isTrue()
        }

        @Test
        fun `PENDING_VERIFICATION 상태면 로그인 가능해요`() {
            val user = createTestUser() // PENDING_VERIFICATION
            assertThat(user.canLogin()).isTrue()
        }

        @Test
        fun `LOCKED 상태면 로그인 불가능해요`() {
            val user = createActiveUser()
            repeat(5) { user.recordLoginFailure() }

            assertThat(user.canLogin()).isFalse()
        }

        @Test
        fun `SUSPENDED 상태면 로그인 불가능해요`() {
            val user = createActiveUser()
            user.suspend()

            assertThat(user.canLogin()).isFalse()
        }

        @Test
        fun `DELETED 상태면 로그인 불가능해요`() {
            val user = createActiveUser()
            user.delete()

            assertThat(user.canLogin()).isFalse()
        }

        @Test
        fun `잠금 시간이 지났으면 자동으로 해제돼요`() {
            val userId = com.template.user.domain.vo.UserId.generate()
            // lockedUntil을 과거로 설정하여 복원
            val user = User.reconstitute(
                id = userId,
                email = Email.of("test@example.com"),
                name = UserName.of("John", "Doe"),
                passwordHash = HashedPassword.dummy(),
                role = UserRole.USER,
                status = UserStatus.LOCKED,
                lastLoginAt = null,
                failedLoginAttempts = 5,
                lockedUntil = Instant.now().minusSeconds(1), // 과거 시간
                createdAt = Instant.now(),
            )

            assertThat(user.canLogin()).isTrue()
            // 자동 해제 확인
            assertThat(user.lockedUntil).isNull()
            assertThat(user.failedLoginAttempts).isEqualTo(0)
            assertThat(user.status).isEqualTo(UserStatus.ACTIVE)
        }
    }

    @Nested
    @DisplayName("changePassword()")
    inner class ChangePassword {
        @Test
        fun `비밀번호를 변경할 수 있어요`() {
            val user = createActiveUser()
            val newHash = HashedPassword("\$argon2id\$v=19\$m=65536,t=3,p=4\$newSalt\$newHash")

            val result = user.changePassword(newHash)

            assertThat(result.isSuccess).isTrue()
            assertThat(user.passwordHash).isEqualTo(newHash)
        }

        @Test
        fun `비밀번호 변경 시 UserPasswordChangedEvent가 발행돼요`() {
            val user = createActiveUser()
            val newHash = HashedPassword("\$argon2id\$v=19\$m=65536,t=3,p=4\$newSalt\$newHash")

            user.changePassword(newHash)
            val events = user.domainEvents()

            assertThat(events).anyMatch {
                it is com.template.user.domain.event.UserPasswordChangedEvent
            }
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/model/User.kt (기존 파일 수정)
```

**변경 사항**:

1. **생성자에 필드 추가**:
   ```
   private var _passwordHash: HashedPassword
   private var _role: UserRole
   private var _failedLoginAttempts: Int
   private var _lockedUntil: Instant?
   ```

2. **public getter 추가**:
   ```
   val passwordHash: HashedPassword get() = _passwordHash
   val role: UserRole get() = _role
   val failedLoginAttempts: Int get() = _failedLoginAttempts
   val lockedUntil: Instant? get() = _lockedUntil
   ```

3. **companion object 상수**:
   ```
   private const val MAX_FAILED_ATTEMPTS = 5
   private val LOCK_DURATION = Duration.ofMinutes(30)
   ```

4. **`create()` 팩토리 수정** - passwordHash, role 파라미터 추가

5. **`reconstitute()` 팩토리 수정** - passwordHash, role, failedLoginAttempts, lockedUntil 파라미터 추가

6. **새 메서드 추가**:
   - `recordLoginSuccess(): Result<User, AuthError>` - 기존 `recordLogin()` 교체
   - `recordLoginFailure(): Result<User, AuthError>`
   - `canLogin(): Boolean` - 상태 + 잠금 시간 확인, 자동 해제 포함
   - `changePassword(newPasswordHash): Result<User, AuthError>`

7. **기존 `recordLogin()` 제거** (recordLoginSuccess로 대체)

> **주의**: 기존 `recordLogin()` 메서드를 사용하는 코드(UserTest.kt 등)도 함께 업데이트 필요

---

### 1.7 RefreshToken 도메인 모델

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/domain/model/RefreshTokenTest.kt
```

```kotlin
package com.template.user.domain.model

import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("RefreshToken")
class RefreshTokenTest {

    @Nested
    @DisplayName("create()")
    inner class Create {
        @Test
        fun `새 리프레시 토큰을 생성할 수 있어요`() {
            val userId = UserId.generate()
            val token = RefreshToken.create(
                userId = userId,
                tokenHash = "sha256:abc123",
                deviceInfo = "iPhone 15",
            )

            assertThat(token.id.value).isGreaterThan(0)
            assertThat(token.userId).isEqualTo(userId)
            assertThat(token.tokenHash).isEqualTo("sha256:abc123")
            assertThat(token.deviceInfo).isEqualTo("iPhone 15")
            assertThat(token.rotatedFrom).isNull()
        }

        @Test
        fun `만료 시간은 14일 뒤예요`() {
            val before = Instant.now()
            val token = RefreshToken.create(
                userId = UserId.generate(),
                tokenHash = "hash",
            )
            val after = Instant.now()

            // 14일 = 1,209,600초
            val fourteenDaysInSeconds = 14 * 24 * 60 * 60L
            assertThat(token.expiresAt)
                .isAfter(before.plusSeconds(fourteenDaysInSeconds - 1))
                .isBefore(after.plusSeconds(fourteenDaysInSeconds + 1))
        }
    }

    @Nested
    @DisplayName("rotateFrom()")
    inner class RotateFrom {
        @Test
        fun `기존 토큰에서 새 토큰을 생성해요 (Rotation)`() {
            val oldToken = RefreshToken.create(
                userId = UserId.generate(),
                tokenHash = "old-hash",
                deviceInfo = "iPhone 15",
            )

            val newToken = RefreshToken.rotateFrom(
                oldToken = oldToken,
                newTokenHash = "new-hash",
            )

            assertThat(newToken.id).isNotEqualTo(oldToken.id)
            assertThat(newToken.userId).isEqualTo(oldToken.userId)
            assertThat(newToken.tokenHash).isEqualTo("new-hash")
            assertThat(newToken.deviceInfo).isEqualTo(oldToken.deviceInfo)
            assertThat(newToken.rotatedFrom).isEqualTo(oldToken.id)
        }
    }

    @Nested
    @DisplayName("만료 검증")
    inner class Expiration {
        @Test
        fun `만료되지 않은 토큰은 유효해요`() {
            val token = RefreshToken.create(
                userId = UserId.generate(),
                tokenHash = "hash",
            )

            assertThat(token.isExpired()).isFalse()
            assertThat(token.isValid()).isTrue()
        }

        @Test
        fun `만료된 토큰은 유효하지 않아요`() {
            val token = RefreshToken(
                id = RefreshTokenId.generate(),
                userId = UserId.generate(),
                tokenHash = "hash",
                deviceInfo = null,
                expiresAt = Instant.now().minusSeconds(1), // 이미 만료
                createdAt = Instant.now().minusSeconds(100),
                rotatedFrom = null,
            )

            assertThat(token.isExpired()).isTrue()
            assertThat(token.isValid()).isFalse()
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/domain/model/RefreshToken.kt
```

**구현 가이드**:
- `data class RefreshToken` (Aggregate Root가 아님, 인프라 모델)
- `RefreshTokenId` - `@JvmInline value class` with TSID
- `companion object` 에 `create()` 와 `rotateFrom()` 팩토리
- `isExpired()`, `isValid()` 메서드
- TTL: `Duration.ofDays(14)`

---

## Phase 2: 출력 포트 (Output Ports) 정의 ✅ 완료

### 2.1 PasswordEncoderPort ✅ 정의 완료

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/output/PasswordEncoderPort.kt
```

**이미 정의된 내용**:
- ✅ `encode(rawPassword: String): HashedPassword` - 평문 → 해시
- ✅ `matches(rawPassword: String, encodedPassword: HashedPassword): Boolean` - 비밀번호 검증

**어댑터 구현 필요**: `Argon2PasswordEncoderAdapter` (Phase 4)

---

### 2.2 TokenProviderPort ✅ 정의 완료

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/output/TokenProviderPort.kt
```

**이미 정의된 내용**:
- ✅ `generateAccessToken(user: User): String`
- ✅ `generateRefreshTokenValue(): String`
- ✅ `validateAccessToken(token: String): Boolean`
- ✅ `extractUserId(token: String): UserId`
- ✅ `extractRole(token: String): UserRole`
- ✅ `getAccessTokenTtlSeconds(): Long`
- ✅ `getRefreshTokenTtlSeconds(): Long`
- ✅ `hashRefreshToken(tokenValue: String): String`

**어댑터 구현 필요**: `JwtTokenProviderAdapter` (Phase 4)

---

### 2.3 RefreshTokenCachePort ✅ 정의 완료

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/output/RefreshTokenCachePort.kt
```

**이미 정의된 내용**:
- ✅ `save(token: RefreshToken)`
- ✅ `findById(id: RefreshTokenId): RefreshToken?`
- ✅ `findByTokenHash(tokenHash: String): RefreshToken?`
- ✅ `delete(id: RefreshTokenId)`
- ✅ `deleteByTokenHash(tokenHash: String)`
- ✅ `deleteAllByUserId(userId: UserId)`
- ✅ `findAllByUserId(userId: UserId): List<RefreshToken>`

**어댑터 구현 필요**: `RedisRefreshTokenCacheAdapter` (Phase 4)

---

## Phase 3: 서비스 레이어 (Use Cases) ✅ 완전 완료

### 3.1 CreateUserService 확장 (회원가입에 비밀번호 해싱 추가) ✅ 수정 완료

#### 구현 상태: ✅ 완전 구현됨

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/CreateUserService.kt
```

**이미 수정된 내용**:
- ✅ `CreateUserCommand`에 `password: String` 필드 추가
- ✅ 생성자에 `PasswordEncoderPort` 의존성 추가
- ✅ `execute()` 내에서 비밀번호 해싱: `passwordEncoder.encode(command.password)`
- ✅ `User.create()`에 `passwordHash` 전달

**주의사항**:
- User.create() 호출 시 반드시 `passwordHash` 파라미터 포함 필요

---

### 3.2 AuthenticateService (로그인) ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨 (7개 테스트 GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/AuthenticateService.kt
```

**현재 상태**:
- ✅ 클래스 생성됨
- ✅ 의존성 주입: `UserRepositoryPort`, `PasswordEncoderPort`, `TokenProviderPort`, `RefreshTokenCachePort`
- ✅ `execute(command: AuthenticateCommand)` 메서드 스텁 with TODO

**TODO: 구현해야 할 로직**:
1. 이메일로 사용자 조회 (없으면 `InvalidCredentials`)
2. `user.canLogin()` 확인 (실패 시 적절한 AuthError 반환)
3. 비밀번호 검증: `passwordEncoder.matches(command.password, user.passwordHash)`
   - **실패 시**: `user.recordLoginFailure()` → 저장 → `InvalidCredentials` 반환
   - **성공 시**: 계속 진행
4. `user.recordLoginSuccess(deviceInfo)` → 저장
5. Access Token 생성: `tokenProvider.generateAccessToken(user)`
6. Refresh Token 생성:
   - `tokenValue = tokenProvider.generateRefreshTokenValue()`
   - `tokenHash = tokenProvider.hashRefreshToken(tokenValue)`
   - `RefreshToken.create(userId, tokenHash, deviceInfo)`
7. Refresh Token을 Redis에 저장: `refreshTokenCache.save(refreshToken)`
8. `TokenResponse` 반환 (accessToken, refreshToken, tokenType, expiresIn)

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/application/service/CreateUserServiceAuthTest.kt
```

```kotlin
package com.template.user.application.service

import com.template.common.result.errorOrNull
import com.template.common.result.getOrNull
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.input.RegisterCommand
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("CreateUserService (Auth 확장)")
class CreateUserServiceAuthTest {

    private lateinit var userRepository: UserRepositoryPort
    private lateinit var passwordEncoder: PasswordEncoderPort
    private lateinit var eventPublisher: EventPublisher
    private lateinit var service: CreateUserService

    @BeforeEach
    fun setUp() {
        userRepository = mockk(relaxed = true)
        passwordEncoder = mockk()
        eventPublisher = mockk(relaxed = true)
        service = CreateUserService(userRepository, passwordEncoder, eventPublisher)
    }

    private fun validCommand() = RegisterCommand(
        email = "test@example.com",
        password = "SecureP@ss123!",
        firstName = "길동",
        lastName = "홍",
    )

    @Nested
    @DisplayName("회원가입 성공")
    inner class Success {
        @Test
        fun `비밀번호가 해싱되어 저장돼요`() {
            val hashedPw = HashedPassword.dummy()
            every { passwordEncoder.encode("SecureP@ss123!") } returns hashedPw
            every { userRepository.existsByEmail(any()) } returns false
            val userSlot = slot<User>()
            every { userRepository.save(capture(userSlot)) } answers { userSlot.captured }

            val result = service.execute(validCommand())

            assertThat(result.isSuccess).isTrue()
            val savedUser = userSlot.captured
            assertThat(savedUser.passwordHash).isEqualTo(hashedPw)
            verify { passwordEncoder.encode("SecureP@ss123!") }
        }

        @Test
        fun `초기 상태는 PENDING_VERIFICATION이에요`() {
            every { passwordEncoder.encode(any()) } returns HashedPassword.dummy()
            every { userRepository.existsByEmail(any()) } returns false
            val userSlot = slot<User>()
            every { userRepository.save(capture(userSlot)) } answers { userSlot.captured }

            service.execute(validCommand())

            assertThat(userSlot.captured.status).isEqualTo(UserStatus.PENDING_VERIFICATION)
        }
    }

    @Nested
    @DisplayName("회원가입 실패")
    inner class Failure {
        @Test
        fun `이메일이 중복되면 EmailAlreadyExists 에러를 반환해요`() {
            every { userRepository.existsByEmail(any()) } returns true

            val result = service.execute(validCommand())

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.EmailAlreadyExists::class.java)
        }
    }
}
```

#### 테스트 작성 가이드

파일: `modules/domains/user/src/test/kotlin/com/template/user/application/service/AuthenticateServiceTest.kt` (스텁 생성됨)

**핵심 테스트 케이스**:

**로그인 성공**:
1. 유효한 자격 증명으로 토큰 쌍 발급
2. Refresh Token이 Redis에 저장됨
3. 로그인 성공 시 실패 횟수 초기화
4. lastLoginAt 업데이트
5. UserLoggedInEvent 발행

**로그인 실패**:
1. 존재하지 않는 이메일 → InvalidCredentials
2. 비밀번호 불일치 → InvalidCredentials
3. 비밀번호 오류 시 실패 횟수 증가
4. 5회 실패 시 계정 잠금
5. 잠긴 계정은 올바른 비밀번호로도 로그인 불가
6. SUSPENDED 상태 → AccountSuspended
7. DELETED 상태 → AccountDeleted

#### 구현 가이드 (GREEN)

```kotlin
// AuthenticateService.execute() 구현 가이드
override fun execute(command: AuthenticateCommand): Result<TokenResponse, AuthError> {
    // 1. 사용자 조회
    val user = userRepository.findByEmail(Email.of(command.email))
        ?: return Result.failure(AuthError.InvalidCredentials)

    // 2. 로그인 가능 여부 확인
    user.canLogin().onFailure { return Result.failure(it) }

    // 3. 비밀번호 검증
    if (!passwordEncoder.matches(command.password, user.passwordHash)) {
        user.recordLoginFailure()
        userRepository.save(user)
        return Result.failure(AuthError.InvalidCredentials)
    }

    // 4. 로그인 성공 처리
    user.recordLoginSuccess(command.deviceInfo)
    userRepository.save(user)

    // 5. 토큰 생성
    val accessToken = tokenProvider.generateAccessToken(user)
    val refreshTokenValue = tokenProvider.generateRefreshTokenValue()
    val refreshTokenHash = tokenProvider.hashRefreshToken(refreshTokenValue)

    // 6. RefreshToken 모델 생성 및 저장
    val refreshToken = RefreshToken.create(
        userId = user.id,
        tokenHash = refreshTokenHash,
        deviceInfo = command.deviceInfo
    )
    refreshTokenCache.save(refreshToken)

    // 7. 응답 반환
    return Result.success(
        TokenResponse(
            accessToken = accessToken,
            refreshToken = refreshTokenValue,
            tokenType = "Bearer",
            accessTokenExpiresIn = tokenProvider.getAccessTokenTtlSeconds(),
            refreshTokenExpiresIn = tokenProvider.getRefreshTokenTtlSeconds()
        )
    )
}
```

---

### 3.3 RefreshTokenService (토큰 갱신) ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨 (5개 테스트 GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/RefreshTokenService.kt
```

**TODO: 구현해야 할 로직**:
1. Refresh Token 해시 계산: `tokenProvider.hashRefreshToken(command.refreshToken)`
2. Redis에서 RefreshToken 조회: `refreshTokenCache.findByTokenHash(tokenHash)`
3. 없으면 `RefreshTokenNotFound` 반환
4. 만료 확인: `token.isExpired()` → true면 `TokenExpired` 반환
5. UserId로 사용자 조회
6. 새 Access Token 생성
7. 새 Refresh Token 생성 및 rotation: `RefreshToken.rotateFrom(oldToken, newTokenHash)`
8. 기존 토큰 삭제, 새 토큰 저장
9. TokenResponse 반환

#### 테스트 작성 가이드

파일: `modules/domains/user/src/test/kotlin/com/template/user/application/service/RefreshTokenServiceTest.kt` (스텁 생성됨)

**핵심 테스트 케이스**:
1. 유효한 Refresh Token으로 새 토큰 쌍 발급
2. 기존 Refresh Token은 삭제됨
3. 새 Refresh Token은 rotatedFrom 필드 포함
4. 존재하지 않는 토큰 → RefreshTokenNotFound
5. 만료된 토큰 → TokenExpired
6. 사용자가 삭제됨 → UserNotFound

---

### 3.4 LogoutService (로그아웃) ✅ 구현 완료

#### 구현 상태: ✅ 완전 구현됨 (3개 테스트 GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/LogoutService.kt
```

**TODO: 구현해야 할 로직**:
1. Refresh Token 해시 계산
2. Redis에서 해당 토큰 삭제: `refreshTokenCache.deleteByTokenHash(tokenHash)`
3. (선택) `allDevices = true`면 사용자의 모든 토큰 삭제: `refreshTokenCache.deleteAllByUserId(userId)`
4. UserLoggedOutEvent 발행
5. `Result.success(Unit)` 반환

#### 테스트 작성 가이드

파일: `modules/domains/user/src/test/kotlin/com/template/user/application/service/LogoutServiceTest.kt` (스텁 생성됨)

**핵심 테스트 케이스**:
1. 단일 디바이스 로그아웃 (해당 토큰만 삭제)
2. 모든 디바이스 로그아웃 (사용자의 모든 토큰 삭제)
3. UserLoggedOutEvent 발행
4. 존재하지 않는 토큰도 성공 반환 (멱등성)

---

## Phase 4: 어댑터 레이어 🎯 TODO 구현 필요

### 4.1 Argon2PasswordEncoderAdapter 🎯 TODO 구현 필요

#### 구현 상태: ✅ 스텁 완료 → 🎯 TODO 구현 필요

```
파일: modules/infrastructure/src/main/kotlin/com/template/infrastructure/security/Argon2PasswordEncoderAdapter.kt
```

```kotlin
package com.template.user.application.service

import com.template.common.result.errorOrNull
import com.template.common.result.getOrNull
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.dto.TokenResponse
import com.template.user.application.port.output.PasswordEncoderPort
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import com.template.user.domain.vo.UserId
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("AuthenticateService")
class AuthenticateServiceTest {

    private lateinit var userRepository: UserRepositoryPort
    private lateinit var passwordEncoder: PasswordEncoderPort
    private lateinit var tokenProvider: TokenProviderPort
    private lateinit var tokenCache: RefreshTokenCachePort
    private lateinit var eventPublisher: EventPublisher
    private lateinit var service: AuthenticateService

    @BeforeEach
    fun setUp() {
        userRepository = mockk(relaxed = true)
        passwordEncoder = mockk()
        tokenProvider = mockk()
        tokenCache = mockk(relaxed = true)
        eventPublisher = mockk(relaxed = true)
        service = AuthenticateService(
            userRepository, passwordEncoder, tokenProvider, tokenCache, eventPublisher
        )
    }

    private fun createActiveUser(): User {
        val user = User.reconstitute(
            id = UserId.generate(),
            email = Email.of("user@example.com"),
            name = UserName.of("길동", "홍"),
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            status = UserStatus.ACTIVE,
            lastLoginAt = null,
            failedLoginAttempts = 0,
            lockedUntil = null,
            createdAt = Instant.now(),
        )
        return user
    }

    private fun loginCommand(
        email: String = "user@example.com",
        password: String = "SecureP@ss123!",
    ) = AuthenticateCommand(email = email, password = password)

    @Nested
    @DisplayName("로그인 성공")
    inner class LoginSuccess {
        @Test
        fun `유효한 자격 증명으로 토큰 쌍이 발급돼요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns true
            every { userRepository.save(any()) } answers { firstArg() }
            every { tokenProvider.generateAccessToken(any()) } returns "access-token-value"
            every { tokenProvider.generateRefreshToken() } returns "refresh-token-value"

            val result = service.execute(loginCommand())

            assertThat(result.isSuccess).isTrue()
            val tokens = result.getOrNull()!!
            assertThat(tokens.accessToken).isEqualTo("access-token-value")
            assertThat(tokens.refreshToken).isEqualTo("refresh-token-value")
            assertThat(tokens.tokenType).isEqualTo("Bearer")
            assertThat(tokens.accessTokenExpiresIn).isEqualTo(1800L) // 30분
            assertThat(tokens.refreshTokenExpiresIn).isEqualTo(1209600L) // 14일
        }

        @Test
        fun `로그인 성공 시 Refresh Token이 Redis에 저장돼요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns true
            every { userRepository.save(any()) } answers { firstArg() }
            every { tokenProvider.generateAccessToken(any()) } returns "at"
            every { tokenProvider.generateRefreshToken() } returns "rt"

            service.execute(loginCommand())

            verify { tokenCache.save(any()) }
        }

        @Test
        fun `로그인 성공 시 실패 횟수가 초기화돼요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns true
            val userSlot = slot<User>()
            every { userRepository.save(capture(userSlot)) } answers { userSlot.captured }
            every { tokenProvider.generateAccessToken(any()) } returns "at"
            every { tokenProvider.generateRefreshToken() } returns "rt"

            service.execute(loginCommand())

            assertThat(userSlot.captured.failedLoginAttempts).isEqualTo(0)
        }
    }

    @Nested
    @DisplayName("로그인 실패")
    inner class LoginFailure {
        @Test
        fun `존재하지 않는 이메일이면 InvalidCredentials를 반환해요`() {
            every { userRepository.findByEmail(any()) } returns null

            val result = service.execute(loginCommand(email = "unknown@example.com"))

            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isEqualTo(AuthError.InvalidCredentials)
        }

        @Test
        fun `비밀번호가 틀리면 InvalidCredentials를 반환해요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns false
            every { userRepository.save(any()) } answers { firstArg() }

            val result = service.execute(loginCommand(password = "wrong"))

            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isEqualTo(AuthError.InvalidCredentials)
        }

        @Test
        fun `비밀번호 오류 시 실패 횟수가 증가해요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns false
            val userSlot = slot<User>()
            every { userRepository.save(capture(userSlot)) } answers { userSlot.captured }

            service.execute(loginCommand(password = "wrong"))

            assertThat(userSlot.captured.failedLoginAttempts).isEqualTo(1)
        }

        @Test
        fun `5회 연속 실패하면 계정이 잠겨요`() {
            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns false
            every { userRepository.save(any()) } answers { firstArg() }

            repeat(5) {
                service.execute(loginCommand(password = "wrong"))
            }

            assertThat(user.failedLoginAttempts).isEqualTo(5)
            assertThat(user.status).isEqualTo(UserStatus.LOCKED)
        }

        @Test
        fun `잠긴 계정에 올바른 비밀번호를 입력해도 로그인할 수 없어요`() {
            val lockedUser = User.reconstitute(
                id = UserId.generate(),
                email = Email.of("locked@example.com"),
                name = UserName.of("Locked", "User"),
                passwordHash = HashedPassword.dummy(),
                role = UserRole.USER,
                status = UserStatus.LOCKED,
                lastLoginAt = null,
                failedLoginAttempts = 5,
                lockedUntil = Instant.now().plusSeconds(1800),
                createdAt = Instant.now(),
            )
            every { userRepository.findByEmail(any()) } returns lockedUser

            val result = service.execute(loginCommand(email = "locked@example.com"))

            assertThat(result.isFailure).isTrue()
            val error = result.errorOrNull()
            assertThat(error).isInstanceOf(AuthError.AccountLocked::class.java)
        }

        @Test
        fun `존재하지 않는 이메일과 잘못된 비밀번호의 에러 메시지가 동일해요 (User Enumeration 방지)`() {
            every { userRepository.findByEmail(any()) } returns null
            val result1 = service.execute(loginCommand(email = "unknown@example.com"))

            val user = createActiveUser()
            every { userRepository.findByEmail(any()) } returns user
            every { passwordEncoder.matches(any(), any()) } returns false
            every { userRepository.save(any()) } answers { firstArg() }
            val result2 = service.execute(loginCommand(password = "wrong"))

            // 두 에러 모두 동일한 InvalidCredentials
            assertThat(result1.errorOrNull()).isEqualTo(AuthError.InvalidCredentials)
            assertThat(result2.errorOrNull()).isEqualTo(AuthError.InvalidCredentials)
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/input/AuthenticateUseCase.kt
```

**구현 가이드**:
- `data class AuthenticateCommand(email, password, deviceInfo?) : Command`
- `interface AuthenticateUseCase : UseCase<AuthenticateCommand, Result<TokenResponse, AuthError>>`

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/AuthenticateService.kt
```

**구현 가이드** (스펙 Section 4.2 참조):
1. 이메일로 사용자 조회 → 없으면 InvalidCredentials
2. `user.canLogin()` 체크 → false면 적절한 AuthError 반환
3. 비밀번호 검증 → 불일치시 `user.recordLoginFailure()` + InvalidCredentials
4. 성공시 `user.recordLoginSuccess()` + 토큰 발급
5. RefreshToken을 해시하여 Redis에 저장

---

### 3.3 RefreshTokenService (토큰 갱신)

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/application/service/RefreshTokenServiceTest.kt
```

```kotlin
package com.template.user.application.service

import com.template.common.result.errorOrNull
import com.template.common.result.getOrNull
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.application.port.output.TokenProviderPort
import com.template.user.application.port.output.UserRepositoryPort
import com.template.user.domain.error.AuthError
import com.template.user.domain.model.RefreshToken
import com.template.user.domain.model.RefreshTokenId
import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import com.template.user.domain.vo.UserId
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

@DisplayName("RefreshTokenService")
class RefreshTokenServiceTest {

    private lateinit var userRepository: UserRepositoryPort
    private lateinit var tokenProvider: TokenProviderPort
    private lateinit var tokenCache: RefreshTokenCachePort
    private lateinit var eventPublisher: EventPublisher
    private lateinit var service: RefreshTokenService

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        tokenProvider = mockk()
        tokenCache = mockk(relaxed = true)
        eventPublisher = mockk(relaxed = true)
        service = RefreshTokenService(userRepository, tokenProvider, tokenCache, eventPublisher)
    }

    private fun createStoredToken(userId: UserId = UserId.generate()): RefreshToken {
        return RefreshToken(
            id = RefreshTokenId.generate(),
            userId = userId,
            tokenHash = "hashed-token",
            deviceInfo = "iPhone",
            expiresAt = Instant.now().plusSeconds(86400), // 1일 뒤
            createdAt = Instant.now(),
            rotatedFrom = null,
        )
    }

    private fun createActiveUser(userId: UserId): User {
        return User.reconstitute(
            id = userId,
            email = Email.of("user@example.com"),
            name = UserName.of("John", "Doe"),
            passwordHash = HashedPassword.dummy(),
            role = UserRole.USER,
            status = UserStatus.ACTIVE,
            lastLoginAt = null,
            failedLoginAttempts = 0,
            lockedUntil = null,
            createdAt = Instant.now(),
        )
    }

    @Nested
    @DisplayName("토큰 갱신 성공")
    inner class RefreshSuccess {
        @Test
        fun `유효한 Refresh Token으로 새 토큰 쌍을 발급받아요`() {
            val userId = UserId.generate()
            val storedToken = createStoredToken(userId)
            val user = createActiveUser(userId)

            every { tokenCache.findByTokenHash(any()) } returns storedToken
            every { userRepository.findById(userId) } returns user
            every { tokenProvider.generateAccessToken(any()) } returns "new-access-token"
            every { tokenProvider.generateRefreshToken() } returns "new-refresh-token"

            val result = service.execute(RefreshTokenCommand("old-refresh-token"))

            assertThat(result.isSuccess).isTrue()
            val tokens = result.getOrNull()!!
            assertThat(tokens.accessToken).isEqualTo("new-access-token")
            assertThat(tokens.refreshToken).isEqualTo("new-refresh-token")
        }

        @Test
        fun `갱신 시 기존 토큰은 즉시 폐기돼요 (Rotation)`() {
            val userId = UserId.generate()
            val storedToken = createStoredToken(userId)
            val user = createActiveUser(userId)

            every { tokenCache.findByTokenHash(any()) } returns storedToken
            every { userRepository.findById(userId) } returns user
            every { tokenProvider.generateAccessToken(any()) } returns "at"
            every { tokenProvider.generateRefreshToken() } returns "rt"

            service.execute(RefreshTokenCommand("old-token"))

            verify { tokenCache.delete(storedToken.id) }
        }

        @Test
        fun `갱신 시 새 Refresh Token이 Redis에 저장돼요`() {
            val userId = UserId.generate()
            val storedToken = createStoredToken(userId)
            val user = createActiveUser(userId)

            every { tokenCache.findByTokenHash(any()) } returns storedToken
            every { userRepository.findById(userId) } returns user
            every { tokenProvider.generateAccessToken(any()) } returns "at"
            every { tokenProvider.generateRefreshToken() } returns "rt"

            service.execute(RefreshTokenCommand("old-token"))

            verify { tokenCache.save(any()) }
        }
    }

    @Nested
    @DisplayName("토큰 갱신 실패")
    inner class RefreshFailure {
        @Test
        fun `존재하지 않는 Refresh Token이면 RefreshTokenNotFound를 반환해요`() {
            every { tokenCache.findByTokenHash(any()) } returns null

            val result = service.execute(RefreshTokenCommand("unknown-token"))

            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isEqualTo(AuthError.RefreshTokenNotFound)
        }

        @Test
        fun `만료된 Refresh Token이면 RefreshTokenExpired를 반환해요`() {
            val expiredToken = RefreshToken(
                id = RefreshTokenId.generate(),
                userId = UserId.generate(),
                tokenHash = "hash",
                deviceInfo = null,
                expiresAt = Instant.now().minusSeconds(1), // 이미 만료
                createdAt = Instant.now().minusSeconds(100),
                rotatedFrom = null,
            )
            every { tokenCache.findByTokenHash(any()) } returns expiredToken

            val result = service.execute(RefreshTokenCommand("expired-token"))

            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isEqualTo(AuthError.RefreshTokenExpired)
        }

        @Test
        fun `사용자가 존재하지 않으면 InvalidCredentials를 반환해요`() {
            val storedToken = createStoredToken()
            every { tokenCache.findByTokenHash(any()) } returns storedToken
            every { userRepository.findById(any<UserId>()) } returns null

            val result = service.execute(RefreshTokenCommand("token"))

            assertThat(result.isFailure).isTrue()
            assertThat(result.errorOrNull()).isEqualTo(AuthError.InvalidCredentials)
        }

        @Test
        fun `사용자가 잠긴 상태면 모든 토큰을 삭제하고 에러를 반환해요`() {
            val userId = UserId.generate()
            val storedToken = createStoredToken(userId)
            val lockedUser = User.reconstitute(
                id = userId,
                email = Email.of("user@example.com"),
                name = UserName.of("John", "Doe"),
                passwordHash = HashedPassword.dummy(),
                role = UserRole.USER,
                status = UserStatus.LOCKED,
                lastLoginAt = null,
                failedLoginAttempts = 5,
                lockedUntil = Instant.now().plusSeconds(1800),
                createdAt = Instant.now(),
            )

            every { tokenCache.findByTokenHash(any()) } returns storedToken
            every { userRepository.findById(userId) } returns lockedUser

            val result = service.execute(RefreshTokenCommand("token"))

            assertThat(result.isFailure).isTrue()
            verify { tokenCache.deleteAllByUserId(userId) }
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/input/RefreshTokenUseCase.kt
```

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/RefreshTokenService.kt
```

**구현 가이드** (스펙 Section 4.4 참조):
1. Refresh Token 해시 → Redis 조회
2. 만료 확인
3. 사용자 조회 + 상태 확인
4. 기존 토큰 폐기 (delete)
5. 새 토큰 발급 (Rotation)
6. 새 Refresh Token Redis 저장
7. TokenRotatedEvent 발행

---

### 3.4 LogoutService (로그아웃)

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/application/service/LogoutServiceTest.kt
```

```kotlin
package com.template.user.application.service

import com.template.common.security.CurrentUser
import com.template.core.application.port.output.EventPublisher
import com.template.user.application.port.output.RefreshTokenCachePort
import com.template.user.domain.vo.UserId
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("LogoutService")
class LogoutServiceTest {

    private lateinit var tokenCache: RefreshTokenCachePort
    private lateinit var eventPublisher: EventPublisher
    private lateinit var service: LogoutService

    @BeforeEach
    fun setUp() {
        tokenCache = mockk(relaxed = true)
        eventPublisher = mockk(relaxed = true)
        service = LogoutService(tokenCache, eventPublisher)
    }

    private fun currentUser(userId: Long = UserId.generate().value) = CurrentUser(
        id = userId,
        email = "user@example.com",
        roles = setOf("USER"),
    )

    @Nested
    @DisplayName("단일 기기 로그아웃")
    inner class SingleDeviceLogout {
        @Test
        fun `특정 Refresh Token을 폐기해요`() {
            val user = currentUser()
            val command = LogoutCommand(refreshToken = "my-refresh-token", allDevices = false)

            val result = service.execute(command, user)

            assertThat(result.isSuccess).isTrue()
            verify { tokenCache.deleteByTokenHash(any()) }
        }
    }

    @Nested
    @DisplayName("모든 기기 로그아웃")
    inner class AllDevicesLogout {
        @Test
        fun `사용자의 모든 Refresh Token을 삭제해요`() {
            val userId = UserId.generate().value
            val user = currentUser(userId)
            val command = LogoutCommand(refreshToken = null, allDevices = true)

            val result = service.execute(command, user)

            assertThat(result.isSuccess).isTrue()
            verify { tokenCache.deleteAllByUserId(any()) }
        }
    }

    @Nested
    @DisplayName("로그아웃 이벤트")
    inner class LogoutEvents {
        @Test
        fun `로그아웃 시 이벤트가 발행돼요`() {
            val user = currentUser()
            val command = LogoutCommand(refreshToken = "token", allDevices = false)

            service.execute(command, user)

            verify { eventPublisher.publish(any()) }
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/application/port/input/LogoutUseCase.kt
파일: modules/domains/user/src/main/kotlin/com/template/user/application/service/LogoutService.kt
```

---

## Phase 4: 어댑터 레이어 + 인프라

> Phase 3과 병렬 작업 가능!

### 4.1 Argon2PasswordEncoderAdapter

#### TEST FIRST (RED)

```
파일: modules/domains/user/src/test/kotlin/com/template/user/adapter/output/security/Argon2PasswordEncoderAdapterTest.kt
```

```kotlin
package com.template.user.adapter.output.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Argon2PasswordEncoderAdapter")
class Argon2PasswordEncoderAdapterTest {

    private val adapter = Argon2PasswordEncoderAdapter()

    @Nested
    @DisplayName("encode()")
    inner class Encode {
        @Test
        fun `비밀번호를 Argon2 형식으로 해싱해요`() {
            val hashed = adapter.encode("SecureP@ss123!")

            assertThat(hashed.value).startsWith("\$argon2id\$")
        }

        @Test
        fun `동일한 비밀번호를 해싱해도 결과가 달라요 (salt)`() {
            val hash1 = adapter.encode("password")
            val hash2 = adapter.encode("password")

            assertThat(hash1.value).isNotEqualTo(hash2.value)
        }

        @Test
        fun `해시된 값은 원본 비밀번호와 다릅니다 (SEC-01)`() {
            val raw = "SecureP@ss123!"
            val hashed = adapter.encode(raw)

            assertThat(hashed.value).isNotEqualTo(raw)
        }
    }

    @Nested
    @DisplayName("matches()")
    inner class Matches {
        @Test
        fun `올바른 비밀번호로 매칭하면 true예요`() {
            val raw = "SecureP@ss123!"
            val hashed = adapter.encode(raw)

            assertThat(adapter.matches(raw, hashed)).isTrue()
        }

        @Test
        fun `틀린 비밀번호로 매칭하면 false예요`() {
            val hashed = adapter.encode("correct-password")

            assertThat(adapter.matches("wrong-password", hashed)).isFalse()
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: modules/domains/user/src/main/kotlin/com/template/user/adapter/output/security/Argon2PasswordEncoderAdapter.kt
```

**구현 가이드**:
- `@Component` 어노테이션
- Spring Security의 `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()` 사용
- `PasswordEncoderPort` 구현

---

### 4.2 JwtTokenProviderAdapter

#### TEST FIRST (RED)

```
파일: apps/service/src/test/kotlin/com/template/service/security/JwtTokenProviderAdapterTest.kt
```

```kotlin
package com.template.service.security

import com.template.user.domain.model.User
import com.template.user.domain.vo.Email
import com.template.user.domain.vo.HashedPassword
import com.template.user.domain.vo.UserName
import com.template.user.domain.vo.UserRole
import com.template.user.domain.vo.UserStatus
import com.template.user.domain.vo.UserId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.security.KeyPairGenerator
import java.time.Instant

@DisplayName("JwtTokenProviderAdapter")
class JwtTokenProviderAdapterTest {

    private lateinit var adapter: JwtTokenProviderAdapter

    @BeforeEach
    fun setUp() {
        // 테스트용 RSA 키 쌍 생성
        val keyPair = KeyPairGenerator.getInstance("RSA").apply {
            initialize(2048)
        }.generateKeyPair()

        adapter = JwtTokenProviderAdapter(
            privateKey = keyPair.private,
            publicKey = keyPair.public,
            accessTokenTtlMinutes = 30,
            issuer = "test-issuer",
        )
    }

    private fun createTestUser(): User = User.reconstitute(
        id = UserId.generate(),
        email = Email.of("user@example.com"),
        name = UserName.of("John", "Doe"),
        passwordHash = HashedPassword.dummy(),
        role = UserRole.USER,
        status = UserStatus.ACTIVE,
        lastLoginAt = null,
        failedLoginAttempts = 0,
        lockedUntil = null,
        createdAt = Instant.now(),
    )

    @Nested
    @DisplayName("Access Token 생성")
    inner class GenerateAccessToken {
        @Test
        fun `유효한 JWT Access Token을 생성해요`() {
            val user = createTestUser()
            val token = adapter.generateAccessToken(user)

            assertThat(token).isNotBlank()
            assertThat(token.split(".")).hasSize(3) // header.payload.signature
        }

        @Test
        fun `생성된 토큰은 즉시 검증 가능해요`() {
            val user = createTestUser()
            val token = adapter.generateAccessToken(user)

            assertThat(adapter.validateToken(token)).isTrue()
        }

        @Test
        fun `토큰에서 UserId를 추출할 수 있어요`() {
            val user = createTestUser()
            val token = adapter.generateAccessToken(user)

            val extractedId = adapter.getUserIdFromToken(token)
            assertThat(extractedId).isEqualTo(user.id)
        }

        @Test
        fun `토큰에서 Role을 추출할 수 있어요`() {
            val user = createTestUser()
            val token = adapter.generateAccessToken(user)

            val extractedRole = adapter.getRoleFromToken(token)
            assertThat(extractedRole).isEqualTo(UserRole.USER)
        }
    }

    @Nested
    @DisplayName("Access Token 검증")
    inner class ValidateToken {
        @Test
        fun `조작된 서명의 토큰은 검증 실패해요 (SEC-10)`() {
            val user = createTestUser()
            val token = adapter.generateAccessToken(user)
            val tampered = token.dropLast(5) + "XXXXX" // 서명 변조

            assertThat(adapter.validateToken(tampered)).isFalse()
        }

        @Test
        fun `빈 토큰은 검증 실패해요`() {
            assertThat(adapter.validateToken("")).isFalse()
        }

        @Test
        fun `형식이 잘못된 토큰은 검증 실패해요`() {
            assertThat(adapter.validateToken("not.a.valid.jwt")).isFalse()
        }
    }

    @Nested
    @DisplayName("Refresh Token 생성")
    inner class GenerateRefreshToken {
        @Test
        fun `Refresh Token은 무작위 문자열이에요`() {
            val rt1 = adapter.generateRefreshToken()
            val rt2 = adapter.generateRefreshToken()

            assertThat(rt1).isNotBlank()
            assertThat(rt2).isNotBlank()
            assertThat(rt1).isNotEqualTo(rt2)
        }

        @Test
        fun `Refresh Token은 충분한 길이를 가져요`() {
            val rt = adapter.generateRefreshToken()
            assertThat(rt.length).isGreaterThanOrEqualTo(32)
        }
    }
}
```

#### IMPLEMENTATION (GREEN)

```
파일: apps/service/src/main/kotlin/com/template/service/config/security/JwtTokenProviderAdapter.kt
```

**구현 가이드**:
- JJWT 라이브러리 사용 (io.jsonwebtoken)
- RS256 서명 (비대칭키)
- `@Component` + `@ConfigurationProperties` 또는 `@Value`
- Access Token: sub=userId, email, role, iss, aud, iat, exp
- Refresh Token: `SecureRandom` + Base64 인코딩

---

### 4.3 DB 마이그레이션

```
파일: apps/service/src/main/resources/db/migration/V2__add_auth_columns.sql
```

```sql
-- Member C: 인증 관련 컬럼 추가
ALTER TABLE users
ADD COLUMN password_hash VARCHAR(255) NOT NULL DEFAULT '',
ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER',
ADD COLUMN failed_login_attempts INT NOT NULL DEFAULT 0,
ADD COLUMN locked_until TIMESTAMP WITH TIME ZONE NULL;

-- 인덱스
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_locked_until ON users(locked_until) WHERE locked_until IS NOT NULL;

COMMENT ON COLUMN users.password_hash IS 'Argon2id 해시된 비밀번호';
COMMENT ON COLUMN users.role IS '사용자 권한 (USER, ADMIN)';
COMMENT ON COLUMN users.failed_login_attempts IS '연속 로그인 실패 횟수';
COMMENT ON COLUMN users.locked_until IS '계정 잠금 해제 시간';
```

---

### 4.4 UserJpaEntity / UserMapper 수정

기존 `UserJpaEntity`에 필드 추가, `UserMapper`에 매핑 로직 추가가 필요해요.

**UserJpaEntity 추가 필드**:
```kotlin
@Column(name = "password_hash", nullable = false)
var passwordHash: String = ""

@Column(name = "role", nullable = false)
@Enumerated(EnumType.STRING)
var role: String = "USER"

@Column(name = "failed_login_attempts", nullable = false)
var failedLoginAttempts: Int = 0

@Column(name = "locked_until")
var lockedUntil: Instant? = null
```

**UserMapper 변경**:
- `toDomain()`: HashedPassword, UserRole, failedLoginAttempts, lockedUntil 매핑
- `toEntity()`: 역방향 매핑
- `updateEntity()`: 변경된 필드 반영

---

## Phase 5: 웹 계층 + 통합 테스트

### 5.1 AuthController

#### TEST FIRST (RED)

```
파일: apps/service/src/test/kotlin/com/template/service/web/auth/AuthControllerTest.kt
```

```kotlin
package com.template.service.web.auth

import com.template.common.result.Result
import com.template.user.application.dto.TokenResponse
import com.template.user.application.port.input.AuthenticateUseCase
import com.template.user.application.port.input.LogoutUseCase
import com.template.user.application.port.input.RefreshTokenUseCase
import com.template.user.application.service.AuthenticateCommand
import com.template.user.application.service.LogoutCommand
import com.template.user.application.service.RefreshTokenCommand
import com.template.user.domain.error.AuthError
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.bean.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@WebMvcTest(AuthController::class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var objectMapper: ObjectMapper
    @MockBean lateinit var authenticateUseCase: AuthenticateUseCase
    @MockBean lateinit var refreshTokenUseCase: RefreshTokenUseCase
    @MockBean lateinit var logoutUseCase: LogoutUseCase

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    inner class Login {
        @Test
        fun `로그인 성공 시 200과 토큰을 반환해요`() {
            val tokenResponse = TokenResponse(
                accessToken = "at",
                refreshToken = "rt",
                accessTokenExpiresIn = 1800,
                refreshTokenExpiresIn = 1209600,
            )
            whenever(authenticateUseCase.execute(any()))
                .thenReturn(Result.success(tokenResponse))

            mockMvc.post("/api/v1/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"test@example.com","password":"pass"}"""
            }.andExpect {
                status { isOk() }
                jsonPath("$.accessToken") { value("at") }
                jsonPath("$.tokenType") { value("Bearer") }
            }
        }

        @Test
        fun `로그인 실패 시 401을 반환해요`() {
            whenever(authenticateUseCase.execute(any()))
                .thenReturn(Result.failure(AuthError.InvalidCredentials))

            mockMvc.post("/api/v1/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"test@example.com","password":"wrong"}"""
            }.andExpect {
                status { isUnauthorized() }
            }
        }

        @Test
        fun `잠긴 계정 로그인 시 403을 반환해요`() {
            whenever(authenticateUseCase.execute(any()))
                .thenReturn(Result.failure(
                    AuthError.AccountLocked(
                        com.template.user.domain.vo.UserId.generate(),
                        java.time.Instant.now().plusSeconds(1800)
                    )
                ))

            mockMvc.post("/api/v1/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"test@example.com","password":"pass"}"""
            }.andExpect {
                status { isForbidden() }
            }
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/refresh")
    inner class Refresh {
        @Test
        fun `토큰 갱신 성공 시 200과 새 토큰을 반환해요`() {
            val tokenResponse = TokenResponse(
                accessToken = "new-at",
                refreshToken = "new-rt",
                accessTokenExpiresIn = 1800,
                refreshTokenExpiresIn = 1209600,
            )
            whenever(refreshTokenUseCase.execute(any()))
                .thenReturn(Result.success(tokenResponse))

            mockMvc.post("/api/v1/auth/refresh") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"refreshToken":"old-rt"}"""
            }.andExpect {
                status { isOk() }
                jsonPath("$.accessToken") { value("new-at") }
            }
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/logout")
    inner class Logout {
        @Test
        fun `로그아웃 성공 시 204를 반환해요`() {
            // 인증된 사용자로 요청 (SecurityContext 설정 필요)
            // 실제 구현 시 @WithMockUser 또는 테스트 SecurityConfig 활용
        }
    }
}
```

---

### 5.2 MaskingUtils (PII 마스킹)

#### TEST FIRST (RED)

```
파일: modules/common/src/test/kotlin/com/template/common/security/MaskingUtilsTest.kt
```

```kotlin
package com.template.common.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("MaskingUtils")
class MaskingUtilsTest {

    @Nested
    @DisplayName("이메일 마스킹")
    inner class MaskEmail {
        @Test
        fun `이메일의 로컬 파트를 마스킹해요 (SEC-16)`() {
            assertThat(MaskingUtils.maskEmail("test@example.com"))
                .isEqualTo("te***@example.com")
        }

        @Test
        fun `짧은 이메일도 마스킹해요`() {
            assertThat(MaskingUtils.maskEmail("ab@example.com"))
                .isEqualTo("**@example.com")
        }

        @Test
        fun `한 글자 이메일도 마스킹해요`() {
            assertThat(MaskingUtils.maskEmail("a@example.com"))
                .isEqualTo("*@example.com")
        }
    }

    @Nested
    @DisplayName("전화번호 마스킹")
    inner class MaskPhone {
        @Test
        fun `중간 자리를 마스킹해요`() {
            assertThat(MaskingUtils.maskPhone("010-1234-5678"))
                .isEqualTo("010-****-5678")
        }
    }

    @Nested
    @DisplayName("이름 마스킹")
    inner class MaskName {
        @Test
        fun `첫 글자만 보이고 나머지를 마스킹해요`() {
            assertThat(MaskingUtils.maskName("홍길동")).isEqualTo("홍**")
        }

        @Test
        fun `한 글자 이름은 별표로 대체해요`() {
            assertThat(MaskingUtils.maskName("홍")).isEqualTo("*")
        }
    }
}
```

---

## 파일 체크리스트 (전체)

### Phase 1: 도메인 (테스트 7 + 구현 7)

| 순서 | 테스트 파일 | 구현 파일 | 상태 |
|------|-----------|----------|------|
| 1.1 | `domain/vo/HashedPasswordTest.kt` | `domain/vo/HashedPassword.kt` | ⬜ |
| 1.2 | `domain/vo/UserRoleTest.kt` | `domain/vo/UserRole.kt` | ⬜ |
| 1.3 | `domain/vo/UserStatusTest.kt` (수정) | `domain/vo/UserStatus.kt` (수정) | ⬜ |
| 1.4 | `domain/error/AuthErrorTest.kt` | `domain/error/AuthError.kt` | ⬜ |
| 1.5 | `domain/event/AuthEventTest.kt` | `domain/event/UserEvent.kt` (수정) | ⬜ |
| 1.6 | `domain/model/UserAuthTest.kt` | `domain/model/User.kt` (수정) | ⬜ |
| 1.7 | `domain/model/RefreshTokenTest.kt` | `domain/model/RefreshToken.kt` | ⬜ |

### Phase 2: 포트 (테스트 없음, 인터페이스만)

| 순서 | 구현 파일 | 상태 |
|------|----------|------|
| 2.1 | `application/port/output/PasswordEncoderPort.kt` | ⬜ |
| 2.2 | `application/port/output/TokenProviderPort.kt` | ⬜ |
| 2.3 | `application/port/output/RefreshTokenCachePort.kt` | ⬜ |

### Phase 3: 서비스 (테스트 4 + 구현 6)

| 순서 | 테스트 파일 | 구현 파일 | 상태 |
|------|-----------|----------|------|
| 3.1 | `service/CreateUserServiceAuthTest.kt` | `port/input/CreateUserUseCase.kt` (수정) + `service/CreateUserService.kt` (수정) | ⬜ |
| 3.2 | `service/AuthenticateServiceTest.kt` | `port/input/AuthenticateUseCase.kt` + `service/AuthenticateService.kt` | ⬜ |
| 3.3 | `service/RefreshTokenServiceTest.kt` | `port/input/RefreshTokenUseCase.kt` + `service/RefreshTokenService.kt` | ⬜ |
| 3.4 | `service/LogoutServiceTest.kt` | `port/input/LogoutUseCase.kt` + `service/LogoutService.kt` | ⬜ |

### Phase 4: 어댑터 + 인프라 (테스트 2 + 구현 5)

| 순서 | 테스트 파일 | 구현 파일 | 상태 |
|------|-----------|----------|------|
| 4.1 | `adapter/security/Argon2PasswordEncoderAdapterTest.kt` | `adapter/security/Argon2PasswordEncoderAdapter.kt` | ⬜ |
| 4.2 | `security/JwtTokenProviderAdapterTest.kt` (apps/) | `security/JwtTokenProviderAdapter.kt` (apps/) | ⬜ |
| 4.3 | - | `db/migration/V2__add_auth_columns.sql` | ⬜ |
| 4.4 | - | `persistence/UserJpaEntity.kt` (수정) + `UserMapper.kt` (수정) | ⬜ |
| 4.5 | (통합 테스트에서 검증) | `RedisRefreshTokenCacheAdapter.kt` | ⬜ |

### Phase 5: 웹 + 통합 (테스트 3 + 구현 3)

| 순서 | 테스트 파일 | 구현 파일 | 상태 |
|------|-----------|----------|------|
| 5.1 | `web/auth/AuthControllerTest.kt` | `web/auth/AuthController.kt` (수정) | ⬜ |
| 5.2 | `security/MaskingUtilsTest.kt` | `security/MaskingUtils.kt` | ⬜ |
| 5.3 | (SecurityConfig + Filter는 통합 테스트) | `SecurityConfig.kt` (수정) + `JwtAuthenticationFilter.kt` | ⬜ |

---

## Gradle 의존성 추가 필요

### `gradle/libs.versions.toml`
```toml
[versions]
jjwt = "0.12.5"
bouncycastle = "1.77"

[libraries]
jjwt-api = { module = "io.jsonwebtoken:jjwt-api", version.ref = "jjwt" }
jjwt-impl = { module = "io.jsonwebtoken:jjwt-impl", version.ref = "jjwt" }
jjwt-jackson = { module = "io.jsonwebtoken:jjwt-jackson", version.ref = "jjwt" }
bouncycastle = { module = "org.bouncycastle:bcprov-jdk18on", version.ref = "bouncycastle" }
```

### `apps/service/build.gradle.kts`
```kotlin
implementation(libs.jjwt.api)
runtimeOnly(libs.jjwt.impl)
runtimeOnly(libs.jjwt.jackson)
runtimeOnly(libs.bouncycastle)
```

---

## 보안 테스트 체크리스트 (SEC-XX 매핑)

| SEC ID | 테스트 위치 | 설명 |
|--------|-----------|------|
| SEC-01 | `Argon2PasswordEncoderAdapterTest` | 평문 비밀번호 저장 방지 |
| SEC-03 | `CreateUserServiceAuthTest` | 중복 이메일 차단 |
| SEC-04 | `AuthenticateServiceTest` | 존재하지 않는 이메일 - 동일 에러 |
| SEC-05 | `AuthenticateServiceTest` | 틀린 비밀번호 - 동일 에러 |
| SEC-06 | `AuthenticateServiceTest` + `UserAuthTest` | 5회 실패 계정 잠금 |
| SEC-07 | `AuthenticateServiceTest` | 잠긴 계정 로그인 거부 |
| SEC-08 | `UserAuthTest.canLogin()` | 잠금 자동 해제 |
| SEC-10 | `JwtTokenProviderAdapterTest` | 조작된 서명 거부 |
| SEC-13 | `RefreshTokenServiceTest` | Token Rotation 확인 |
| SEC-14 | `RefreshTokenServiceTest` | 폐기된 토큰 재사용 차단 |
| SEC-15 | `RefreshTokenServiceTest` | 만료된 Refresh Token 거부 |
| SEC-16 | `MaskingUtilsTest` | PII 마스킹 검증 |
