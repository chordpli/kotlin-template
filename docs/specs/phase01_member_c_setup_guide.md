# 🛠 Member C 개발 환경 설정 가이드 (Setup Guide)

본 문서는 Member C(인증 시스템) 개발 및 로컬 실행을 위해 필요한 암호화 키 생성 방법과 환경 변수 설정을 안내합니다.

> **🚨 경고**: 본 문서에서 생성하는 키는 **로컬 개발용**입니다. 실제 운영 환경(Production)의 키는 별도의 보안 절차(Vault 등)를 통해 관리해야 하며, **절대 Git에 커밋하지 마십시오.**

---

## 1. JWT 서명용 RSA 키 쌍 생성

Member C는 **RS256** 알고리즘을 사용하여 JWT를 서명합니다. 이를 위해 RSA Private Key(서명용)와 Public Key(검증용)가 필요합니다.

### 1.1 OpenSSL을 이용한 키 생성

터미널에서 아래 명령어를 순서대로 실행하세요.

```bash
# 1. 키 저장 디렉토리 생성 (Git Ignore 처리 필수)
mkdir -p .secrets

# 2. 2048비트 RSA Private Key 생성
openssl genpkey -algorithm RSA -out .secrets/private_key.pem -pkeyopt rsa_keygen_bits:2048

# 3. Private Key에서 Public Key 추출
openssl rsa -pubout -in .secrets/private_key.pem -out .secrets/public_key.pem

# 4. (선택) 환경 변수 등록을 위해 한 줄로 변환 (Base64 인코딩)
cat .secrets/private_key.pem | base64 > .secrets/private_key_b64.txt
cat .secrets/public_key.pem | base64 > .secrets/public_key_b64.txt
```

---

## 2. PII 암호화용 AES 키 생성

전화번호 등 민감 정보를 DB에 암호화하여 저장하기 위해 **AES-256** 키가 필요합니다.

```bash
# 32바이트(256비트) 랜덤 키 생성 후 Base64 인코딩
openssl rand -base64 32 > .secrets/encryption_key.txt
```

---

## 3. 환경 변수 설정 (Environment Variables)

애플리케이션(`application.yml`)은 보안을 위해 키 값을 직접 포함하지 않고 환경 변수를 참조합니다.
IntelliJ 실행 설정이나 `docker-compose.yml`에 아래 변수들을 등록하세요.

### 3.1 필수 환경 변수 목록

| 변수명 | 설명 | 예시 값 |
| :--- | :--- | :--- |
| `JWT_PRIVATE_KEY` | RSA Private Key (PEM 형식) | `-----BEGIN PRIVATE KEY-----...` |
| `JWT_PUBLIC_KEY` | RSA Public Key (PEM 형식) | `-----BEGIN PUBLIC KEY-----...` |
| `SECURITY_ENCRYPTION_KEY` | AES-256 Secret Key (Base64) | `u7a/8x...` (32 bytes) |
| `SPRING_REDIS_HOST` | Redis 호스트 | `localhost` |
| `SPRING_REDIS_PORT` | Redis 포트 | `6379` |

### 3.2 IntelliJ 실행 설정 (Edit Configurations)

`Run/Debug Configurations` -> `Environment variables` 항목에 값을 입력합니다.
PEM 키의 경우 줄바꿈(`\n`) 처리가 까다로울 수 있으므로, **Base64로 인코딩된 문자열**을 사용하는 방식을 권장합니다 (코드에서 디코딩 로직 필요).

또는, 로컬 개발 편의를 위해 파일 경로를 사용할 수도 있습니다 (코드 수정 필요 가능성 있음).

**[권장] `.env` 파일 예시 (Docker Compose용)**

```properties
# .env file
POSTGRES_USER=postgres
POSTGRES_PASSWORD=password
REDIS_HOST=redis
JWT_PRIVATE_KEY="-----BEGIN PRIVATE KEY-----\nMIIEvQwIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...\n-----END PRIVATE KEY-----"
JWT_PUBLIC_KEY="-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...\n-----END PUBLIC KEY-----"
SECURITY_ENCRYPTION_KEY="u7a/8x..."
```

---

## 4. Gradle 의존성 확인

암호화 기능을 사용하기 위해 `build.gradle.kts`에 다음 라이브러리가 포함되어야 합니다.

```kotlin
dependencies {
    // JWT (JJWT)
    implementation("io.jsonwebtoken:jjwt-api:0.12.5")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.5")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.5")

    // Spring Security (Argon2, Crypto)
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.bouncycastle:bcprov-jdk18on:1.77") // RSA 키 로딩용
}
```

---

## 5. 체크리스트

- [ ] `.secrets` 폴더가 `.gitignore`에 등록되어 있는가?
- [ ] RSA 키 쌍(Private/Public)이 정상적으로 생성되었는가?
- [ ] 환경 변수가 주입된 상태로 애플리케이션이 `ApplicationContext` 로딩에 성공하는가?
