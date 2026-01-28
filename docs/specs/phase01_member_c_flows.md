# 🔐 Member C 인증 흐름 시퀀스 다이어그램

본 문서는 Member C(Gatekeeper)의 핵심 인증 프로세스를 시각화하여, 각 컴포넌트 간의 상호작용과 데이터 흐름을 명확히 정의합니다.

## 1. 로그인 (Login) 프로세스

사용자가 이메일/비밀번호를 입력하여 인증을 시도하고, 성공 시 JWT 토큰 쌍을 발급받는 과정입니다.

```mermaid
sequenceDiagram
    actor User
    participant API as AuthController
    participant Service as AuthenticateService
    participant UserRepo as UserRepository
    participant Encoder as PasswordEncoder
    participant Token as TokenProvider
    participant Cache as RedisCache

    User->>API: POST /auth/login (email, password)
    API->>Service: execute(command)
    
    Service->>UserRepo: findByEmail(email)
    UserRepo-->>Service: User Entity

    alt User Not Found or Status Invalid
        Service-->>API: Error (InvalidCredentials)
        API-->>User: 401 Unauthorized
    else User Exists
        Service->>Encoder: matches(rawPw, hashedPw)
        
        alt Password Mismatch
            Encoder-->>Service: false
            Service->>UserRepo: recordLoginFailure()
            Service-->>API: Error (InvalidCredentials)
            API-->>User: 401 Unauthorized
        else Password Match
            Encoder-->>Service: true
            Service->>UserRepo: recordLoginSuccess()
            
            Service->>Token: generateAccessToken(user)
            Token-->>Service: AccessToken (JWT)
            
            Service->>Token: generateRefreshToken()
            Token-->>Service: RefreshToken (String)
            
            Service->>Cache: save(RefreshToken)
            Cache-->>Service: OK
            
            Service-->>API: Result(AccessToken, RefreshToken)
            API-->>User: 200 OK (Tokens)
        end
    end
```

---

## 2. API 요청 인증 (Authentication Filter)

클라이언트가 보호된 API(예: 내 정보 조회)를 호출할 때, `JwtAuthenticationFilter`가 요청을 가로채어 검증하는 과정입니다.

```mermaid
sequenceDiagram
    actor Client
    participant Filter as JwtAuthenticationFilter
    participant Token as TokenProvider
    participant Context as SecurityContext
    participant Controller as ProtectedController

    Client->>Filter: GET /api/v1/users/me (Header: Bearer AT)
    
    Filter->>Filter: extractToken()
    
    alt Token Missing
        Filter->>Controller: (Proceed without Auth)
        Controller-->>Client: 401 Unauthorized
    else Token Present
        Filter->>Token: validateToken(AT)
        
        alt Token Invalid / Expired
            Token-->>Filter: false
            Filter->>Controller: (Proceed without Auth)
            Controller-->>Client: 401 Unauthorized
        else Token Valid
            Token-->>Filter: true
            Filter->>Token: getUserId(AT), getRole(AT)
            Token-->>Filter: UserId, Role
            
            Filter->>Context: setAuthentication(CurrentUser)
            Filter->>Controller: doFilter()
            
            Note over Controller: @AuthenticationPrincipal<br/>CurrentUser injected
            
            Controller-->>Client: 200 OK (Response)
        end
    end
```

---

## 3. 토큰 갱신 (Token Refresh / Rotation)

Access Token이 만료되었을 때, Refresh Token을 사용하여 토큰 쌍을 교체(Rotation)하는 과정입니다. **기존 토큰 폐기**가 핵심입니다.

```mermaid
sequenceDiagram
    actor Client
    participant API as AuthController
    participant Service as RefreshTokenService
    participant Cache as RedisCache
    participant Token as TokenProvider

    Client->>API: POST /auth/refresh (RefreshToken A)
    API->>Service: execute(command)
    
    Service->>Cache: findByToken(RefreshToken A)
    
    alt Token Not Found
        Cache-->>Service: null
        Service-->>API: Error (TokenNotFound / Reuse Detected)
        API-->>Client: 401 Unauthorized (Re-login required)
    else Token Found
        Cache-->>Service: RefreshToken Entity
        
        Service->>Cache: delete(RefreshToken A)
        Note right of Cache: 💥 Token A 즉시 폐기 (Rotation)
        
        Service->>Token: generateAccessToken(user)
        Token-->>Service: New AT
        
        Service->>Token: generateRefreshToken()
        Token-->>Service: New RefreshToken B
        
        Service->>Cache: save(RefreshToken B)
        
        Service-->>API: Result(New AT, New RT B)
        API-->>Client: 200 OK
    end
```

---

## 4. 로그아웃 (Logout)

사용자가 로그아웃을 요청하여 서버 측 세션(Refresh Token)을 정리하는 과정입니다.

```mermaid
sequenceDiagram
    actor Client
    participant API as AuthController
    participant Service as LogoutService
    participant Cache as RedisCache

    Client->>API: POST /auth/logout (Header: Bearer AT)
    Note right of Client: Body: { refreshToken: "RT-B" }
    
    API->>Service: execute(userId, refreshToken)
    
    alt Single Device Logout
        Service->>Cache: delete(refreshToken)
        Cache-->>Service: OK
    else All Devices Logout
        Service->>Cache: deleteAllByUserId(userId)
        Cache-->>Service: OK
    end
    
    Service-->>API: Success
    API-->>Client: 204 No Content
```
