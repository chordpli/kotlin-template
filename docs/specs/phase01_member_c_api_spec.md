# 🚀 Phase 01: Member C (Gatekeeper) API 명세서

본 문서는 Phase 01의 인증(Authentication) 및 사용자 관리 기능을 위한 API 상세 명세를 정의합니다.

## 1. 공통 사항
- **Base URL**: `http://localhost:8080/api/v1`
- **인증 방식**: JWT (JSON Web Token)
- **에러 응답**: RFC 7807 Problem Details 형식 준수

---

## 2. 사용자 관리 API

### 2.1 회원가입 (Register)
- **Endpoint**: `POST /users/register`
- **인증 필요 여부**: ❌
- **Request Body**:

  | 필드명 | 타입 | 필수 | 설명 |
  | :--- | :--- | :--- | :--- |
  | email | String | O | 이메일 (로그인 ID) |
  | password | String | O | 비밀번호 (최소 8자, 영문/숫자/특수문자 포함) |
  | firstName | String | O | 이름 |
  | lastName | String | O | 성 |

- **Response (201 Created)**:
  ```json
  {
    "id": "438792157348929536",
    "email": "user@example.com",
    "firstName": "길동",
    "lastName": "홍",
    "status": "PENDING_VERIFICATION",
    "createdAt": "2026-01-27T10:30:00Z"
  }
  ```

---

## 3. 인증 API

### 3.1 로그인 (Login)
- **Endpoint**: `POST /auth/login`
- **인증 필요 여부**: ❌
- **Request Body**:

  | 필드명 | 타입 | 필수 | 설명 |
  | :--- | :--- | :--- | :--- |
  | email | String | O | 이메일 |
  | password | String | O | 비밀번호 |
  | deviceInfo | String | X | 디바이스 정보 (로그 추적용) |

- **Response (200 OK)**:
  ```json
  {
    "accessToken": "eyJhbGciOiJSUzI1Ni...",
    "refreshToken": "dGhpcyBpcyBhIHJlZnJlc2g...",
    "accessTokenExpiresIn": 1800,
    "refreshTokenExpiresIn": 1209600,
    "tokenType": "Bearer"
  }
  ```

### 3.2 토큰 갱신 (Refresh Token)
- **Endpoint**: `POST /auth/refresh`
- **인증 필요 여부**: ❌ (Refresh Token 전달)
- **Request Body**:
  | 필드명 | 타입 | 필수 | 설명 |
  | :--- | :--- | :--- | :--- |
  | refreshToken | String | O | 발급받은 Refresh Token |

- **Response (200 OK)**:
  - 로그인 응답과 동일하게 새로운 Access/Refresh Token 쌍 발급 (Token Rotation)

### 3.3 로그아웃 (Logout)
- **Endpoint**: `POST /auth/logout`
- **인증 필요 여부**: ✅ (Header: `Authorization: Bearer {AT}`)
- **Request Body**:

  | 필드명 | 타입 | 필수 | 설명 |
  | :--- | :--- | :--- | :--- |
  | refreshToken | String | X | 특정 기기 로그아웃 시 필요 |
  | allDevices | Boolean | X | 모든 기기 로그아웃 여부 (기본 false) |

- **Response (204 No Content)**: 성공 시 바디 없음

---

## 4. 내 정보 조회 및 관리

### 4.1 내 정보 조회 (Get My Profile)
- **Endpoint**: `GET /users/me`
- **인증 필요 여부**: ✅
- **Response (200 OK)**:
  ```json
  {
    "id": "438792157348929536",
    "email": "te***@example.com",
    "firstName": "길동",
    "lastName": "홍",
    "status": "ACTIVE",
    "role": "USER"
  }
  ```

---

## 5. 에러 코드 (Error Codes)

| 코드 | HTTP 상태 | 설명 |
| :--- | :--- | :--- |
| `AUTH_INVALID_CREDENTIALS` | 401 | 이메일 또는 비밀번호 불일치 |
| `AUTH_TOKEN_EXPIRED` | 401 | 인증 토큰 만료 |
| `AUTH_ACCOUNT_LOCKED` | 403 | 5회 실패로 인한 계정 잠금 |
| `AUTH_EMAIL_ALREADY_EXISTS` | 409 | 이미 존재하는 이메일 |
