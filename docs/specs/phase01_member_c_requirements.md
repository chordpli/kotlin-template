# 📋 Phase 01: Member C (Gatekeeper) 요구사항 정의서

> **역할**: 시스템 관문 (인증 및 인가 담당)
> **목표**: 금융 도메인 규칙을 준수하며, 단일 서비스 컨텍스트 내에서 보안성이 높은 인증 시스템 구축
> **참조 문서**: `docs/reference/phase01.md` & `docs/specs/phase1-auth-technical-spec.md`

---

## 1. 기능적 요구사항

### C-01. 회원가입 (Register)
*   **기능**: 사용자의 이메일, 비밀번호, 실명 정보를 등록하여 새로운 계정을 생성합니다.
*   **입력 데이터**: 이메일, 비밀번호, 이름(성/이름).
*   **핵심 규칙**:
    *   **중복 방지**: 시스템 내에서 이메일은 반드시 유일해야 합니다.
    *   **비밀번호 보안**: 비밀번호는 반드시 **Argon2id** 알고리즘으로 해싱하여 저장합니다 (평문 저장 절대 금지).
    *   **초기 상태**: 계정 생성 시 초기 상태는 `PENDING_VERIFICATION`(인증 대기)으로 설정합니다.
    *   **이벤트**: 계정 생성 성공 시 `UserCreatedEvent`를 발행합니다.

### C-02. 로그인 및 인증 (Authenticate)
*   **기능**: 사용자의 자격 증명을 검증하고 서비스 접근을 위한 토큰을 발급합니다.
*   **입력 데이터**: 이메일, 비밀번호, 디바이스 정보(선택).
*   **출력 데이터**: Access Token (JWT), Refresh Token.
*   **핵심 규칙**:
    *   **보안 응답**: 인증 실패 시 사용자 존재 여부를 노출하지 않도록 공통된 `InvalidCredentials` 에러를 반환합니다.
    *   **계정 잠금**: **5회 연속 로그인 실패** 시, 해당 계정을 **30분간 잠금**(`lockedUntil` 설정) 처리합니다.
    *   **토큰 명세**:
        *   **Access Token**: 30분 만료, RS256(비대칭키) 서명, Stateless 방식.
        *   **Refresh Token**: 14일 만료, Redis 저장, Stateful 방식.

### C-03. 인증 필터 (Authentication Filter)
*   **기능**: 모든 API 요청의 헤더를 가로채어 신원을 확인합니다.
*   **메커니즘**: Spring Security 체인 내 `JwtAuthenticationFilter` 구현.
*   **핵심 규칙**:
    *   `Authorization: Bearer <token>` 헤더의 유효성을 검사합니다.
    *   JWT 서명(RS256 공개키) 및 만료 여부를 검증합니다.
    *   유효한 요청에 대해 `CurrentUser` 객체를 생성하여 `SecurityContext`에 주입합니다.
    *   유효하지 않거나 만료된 토큰의 경우 `401 Unauthorized`를 반환합니다.

### C-04. 토큰 갱신 (Refresh Token Rotation)
*   **기능**: 유효한 Refresh Token을 사용하여 새로운 Access Token을 발급받습니다.
*   **핵심 규칙**:
    *   **Rotation 정책**: 갱신 시 새로운 Refresh Token을 발급하고 **기존 토큰은 즉시 폐기**합니다.
    *   **재사용 감지**: 이미 폐기된 Refresh Token으로 접근 시도 시, 보안 경고를 발생시키고 해당 사용자의 모든 세션을 무효화할 수 있는 구조를 갖춥니다.

### C-05. 로그아웃 (Logout)
*   **기능**: 현재 세션을 종료하고 토큰을 무효화합니다.
*   **핵심 규칙**:
    *   Redis에 저장된 특정 Refresh Token을 삭제합니다.
    *   "모든 기기에서 로그아웃" 기능을 지원하여 해당 사용자의 모든 리프레시 토큰을 일괄 삭제할 수 있어야 합니다.

### C-06. 내 정보 관리 및 개인정보 보호
*   **기능**: 본인의 프로필 정보를 조회하고 수정합니다.
*   **핵심 규칙**:
    *   **개인정보 보호**: API 응답 시 이메일, 전화번호 등 민감한 개인식별정보(PII)는 반드시 **마스킹(Masking)** 처리하여 반환합니다.
    *   **권한**: 오직 본인 또는 관리자(ADMIN)만이 데이터에 접근하거나 수정할 수 있습니다.

---

## 2. 기술적 및 비기능적 요구사항

### 보안 (Security)
*   **알고리즘 표준**:
    *   비밀번호: **Argon2id** (Spring Security Crypto).
    *   JWT 서명: **RS256** (비대칭 암호화, Private/Public Key).
    *   데이터 암호화: DB 내 민감 컬럼 저장 시 **AES-256-GCM** 적용.
*   **규정 준수**: DB 로그나 애플리케이션 로그에 비밀번호나 암호화 키가 평문으로 노출되지 않도록 합니다.

### 아키텍처 (Architecture)
*   **패턴**: 헥사고날 아키텍처 (포트 및 어댑터)를 철저히 준수합니다.
*   **도메인 순수성**:
    *   `User` 엔티티는 순수 Kotlin 클래스여야 하며 인프라 의존성을 가지지 않습니다.
    *   인증 로직(비밀번호 매칭, 잠금 정책 등)은 도메인 또는 서비스 레이어에 위치합니다.
*   **인프라 구성**:
    *   **Redis**: 리프레시 토큰의 Stateful 관리를 위한 Key-Value 저장소로 활용.
    *   **PostgreSQL**: 확장된 `users` 테이블 스키마 사용.

### 데이터 모델 확장 (User Entity)
*   **신규 추가 필드**:
    *   `passwordHash`: 해싱된 비밀번호 (`HashedPassword` VO)
    *   `role`: 사용자 권한 (`UserRole` Enum: USER, ADMIN)
    *   `failedLoginAttempts`: 로그인 실패 횟수 카운터
    *   `lockedUntil`: 계정 잠금 해제 시간
    *   `lastLoginAt`: 마지막 로그인 성공 일시

---

## 3. 완료 조건 (Definition of Done)

- [ ] **API 구현 완료**: 회원가입, 로그인, 토큰 갱신, 로그아웃, 내 정보 조회 API가 명세대로 동작함.
- [ ] **보안 검증 완료**: 비밀번호가 해싱되어 저장되며(Argon2), API 응답 시 PII가 마스킹 처리됨.
- [ ] **인증 흐름 검증**: JWT 서명 및 만료 검증이 정상이며, `CurrentUser`가 하위 서비스에 정상 주입됨.
- [ ] **예외 처리 완료**: 5회 로그인 실패 시 계정 잠금, 토큰 Rotation 및 폐기 로직이 정상 작동함.
- [ ] **코드 품질**: 도메인 순수성 유지 및 유닛/통합 테스트 통과.

---

## 4. 현재 상태 대비 추가 구현 필요 사항 (Gap Analysis)

현재 `modules/domains/user` 모듈은 기초적인 사용자 정보 관리(CRUD)만 구현되어 있습니다. Member C (Gatekeeper) 역할을 수행하기 위해 추가로 구현해야 할 핵심 사항은 다음과 같습니다.

### 4.1 도메인 레이어 (Domain Layer)
*   **User 엔티티 확장**:
    *   `passwordHash`, `role`, `failedLoginAttempts`, `lockedUntil` 필드 추가.
    *   로그인 실패 기록(`recordLoginFailure`), 잠금 해제 확인 등의 도메인 로직 구현.
*   **Value Objects 추가**:
    *   `HashedPassword`: Argon2 해시 전용 값 객체.
    *   `UserRole`: USER, ADMIN 권한 상수.
*   **도메인 에러 추가**:
    *   `AuthError`: `InvalidCredentials`, `AccountLocked`, `TokenExpired` 등 인증 전용 에러 정의.

### 4.2 애플리케이션 레이어 (Application Layer)
*   **신규 유스케이스(UseCase) 정의 및 구현**:
    *   `AuthenticateUseCase`: 로그인 및 토큰 발급 로직.
    *   `RefreshTokenUseCase`: 토큰 갱신(Rotation) 로직.
    *   `LogoutUseCase`: 세션 무효화 로직.
*   **출력 포트(Output Port) 추가**:
    *   `PasswordEncoderPort`: 비밀번호 암호화 인터페이스.
    *   `TokenProviderPort`: JWT 생성 및 검증 인터페이스.
    *   `RefreshTokenCachePort`: 리프레시 토큰 저장(Redis) 인터페이스.

### 4.3 어댑터 레이어 (Adapter Layer)
*   **보안 어댑터 구현**:
    *   `Argon2PasswordEncoderAdapter`: Spring Security Crypto 라이브러리 연동.
    *   `JwtTokenProviderAdapter`: RS256 기반 JWT 처리 (JJWT 라이브러리 등 활용).
    *   `RedisRefreshTokenCacheAdapter`: Redis를 이용한 토큰 관리.
*   **웹 어댑터**:
    *   `AuthController`: 로그인, 토큰 갱신, 로그아웃 전용 API 엔드포인트.
    *   `UserMapper` 수정: 신규 추가된 필드(비밀번호 등) 매핑 로직 추가.

### 4.4 인프라 및 보안 (Infrastructure)
*   **Spring Security 설정**:
    *   `SecurityConfig`: 인증/인가 필터 체인 구성.
    *   `JwtAuthenticationFilter`: 모든 요청에서 JWT를 검증하고 `CurrentUser`를 주입하는 필터.
*   **개인정보 보호**:
    *   응답 DTO(`UserResponse`) 반환 시 PII 마스킹 로직 적용.
    *   필요 시 민감 컬럼(전화번호 등) 저장을 위한 `EncryptionPort` 구현.

### 4.5 데이터베이스 (Database)
*   **스키마 변경**: `docs/ddl/20260127_member_c_auth.sql`에 정의된 컬럼들을 실제 DB와 `UserJpaEntity`에 반영.