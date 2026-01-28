# 🧪 Member C 보안 테스트 시나리오 (Security Test Plan)

본 문서는 개발자가 구현 시 반드시 검증해야 할 보안 테스트 케이스(TDD Checklist)를 정의합니다.
기능적 성공뿐만 아니라, **보안 위협 상황(Negative Case)**에 대한 방어 로직이 정상 작동하는지 확인하는 것이 목표입니다.

## 1. 회원가입 및 비밀번호 보안 (Registration & Password)

| ID | 구분 | 시나리오 설명 | 예상 결과 | 중요도 |
| :--- | :--- | :--- | :--- | :--- |
| **SEC-01** | 보안 | **평문 비밀번호 저장 여부 확인**<br>DB를 직접 조회하여 `password_hash` 컬럼을 확인한다. | 비밀번호가 `Argon2` 포맷(`$argon2id$...`)으로 저장되어 있어야 하며, 평문과 달라야 함. | 🔴 Critical |
| **SEC-02** | 검증 | **약한 비밀번호 가입 시도**<br>비밀번호를 `1234`, `password` 등으로 설정하여 가입 시도. | `400 Bad Request` (비밀번호 복잡도 미충족). | 🟡 Major |
| **SEC-03** | 검증 | **중복 이메일 가입 시도**<br>이미 존재하는 이메일로 다시 가입 시도. | `409 Conflict` (정보 노출 최소화된 메시지). | 🟡 Major |

---

## 2. 로그인 및 계정 잠금 (Login & Lockout)

| ID | 구분 | 시나리오 설명 | 예상 결과 | 중요도 |
| :--- | :--- | :--- | :--- | :--- |
| **SEC-04** | 보안 | **존재하지 않는 이메일로 로그인**<br>DB에 없는 이메일 입력. | `401 Unauthorized`. 에러 메시지는 "이메일 없음"이 아닌 "자격 증명 오류"여야 함 (User Enumeration 방지). | 🔴 Critical |
| **SEC-05** | 보안 | **틀린 비밀번호로 로그인**<br>존재하는 이메일이나 틀린 비밀번호 입력. | `401 Unauthorized`. 에러 메시지는 위와 동일해야 함. | 🔴 Critical |
| **SEC-06** | 보안 | **계정 잠금 (Brute Force 방어)**<br>동일 계정으로 **5회 연속** 비밀번호 틀림. | 5번째 시도 후 계정이 잠겨야 함 (`lockedUntil` 설정). | 🔴 Critical |
| **SEC-07** | 보안 | **잠긴 계정 로그인 시도**<br>계정이 잠긴 상태에서 **올바른 비밀번호** 입력. | `403 Forbidden` (잠금 상태 알림). 로그인은 여전히 불가능해야 함. | 🔴 Critical |
| **SEC-08** | 기능 | **잠금 자동 해제**<br>30분이 지난 후 올바른 비밀번호 입력. | 정상 로그인 성공 및 `failed_login_attempts` 초기화. | 🟡 Major |

---

## 3. JWT 인증 및 인가 (Authentication & Authorization)

| ID | 구분 | 시나리오 설명 | 예상 결과 | 중요도 |
| :--- | :--- | :--- | :--- | :--- |
| **SEC-09** | 보안 | **만료된 Access Token 사용**<br>유효기간(exp)이 지난 토큰으로 API 호출. | `401 Unauthorized` (Token Expired). | 🔴 Critical |
| **SEC-10** | 보안 | **서명이 조작된 토큰 사용**<br>헤더/페이로드는 그대로 두고 서명 부분만 임의 변경. | `401 Unauthorized` (Invalid Signature). | 🔴 Critical |
| **SEC-11** | 보안 | **다른 알고리즘(None) 공격**<br>헤더의 `alg`를 `None`으로 변경하여 호출. | `401 Unauthorized`. 서버는 `RS256`만 허용해야 함. | 🔴 Critical |
| **SEC-12** | 권한 | **일반 유저가 관리자 API 호출**<br>`ROLE_USER` 토큰으로 `/admin/**` 엔드포인트 호출. | `403 Forbidden` (Access Denied). | 🟡 Major |

---

## 4. 토큰 갱신 및 Rotation (Refresh Token)

| ID | 구분 | 시나리오 설명 | 예상 결과 | 중요도 |
| :--- | :--- | :--- | :--- | :--- |
| **SEC-13** | 보안 | **Refresh Token Rotation 확인**<br>토큰 갱신(`POST /refresh`)을 수행. | 1. 새로운 Access/Refresh Token 발급.<br>2. **기존 Refresh Token은 DB/Redis에서 삭제**되어야 함. | 🔴 Critical |
| **SEC-14** | 보안 | **폐기된 Refresh Token 재사용 (Replay Attack)**<br>갱신 후, **이전(삭제된) Refresh Token**으로 다시 갱신 시도. | `401 Unauthorized` (Token Not Found).<br>(Optional: 해당 유저의 모든 토큰 강제 만료 등 보안 조치 트리거) | 🔴 Critical |
| **SEC-15** | 보안 | **만료된 Refresh Token 사용**<br>Redis TTL이 지난 토큰으로 갱신 시도. | `401 Unauthorized` (Token Expired). | 🟡 Major |

---

## 5. 개인정보 보호 (Privacy)

| ID | 구분 | 시나리오 설명 | 예상 결과 | 중요도 |
| :--- | :--- | :--- | :--- | :--- |
| **SEC-16** | 보안 | **API 응답 마스킹 확인**<br>`GET /users/me` 호출. | 이메일(`te***@test.com`) 등이 마스킹되어 반환되어야 함. 전체 평문 노출 금지. | 🟡 Major |
| **SEC-17** | 권한 | **타인 정보 조회 시도**<br>내 토큰으로 다른 사람의 ID(`GET /users/{otherId}`) 조회 시도. | `403 Forbidden` 또는 `404 Not Found` (접근 불가). | 🔴 Critical |
