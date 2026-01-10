# ADR-0007: API Versioning Strategy 채택

## Status
Accepted

## Context

REST API를 운영하면서 다음 요구사항을 충족해야 했습니다:

1. **하위 호환성**: 기존 클라이언트가 API 변경으로 인해 중단되지 않아야 함
2. **점진적 마이그레이션**: 클라이언트가 새 버전으로 점진적으로 이동할 수 있어야 함
3. **명확한 버전 관리**: API 버전이 명확하게 식별되고 문서화되어야 함
4. **운영 가시성**: 어떤 API 버전이 사용되고 있는지 모니터링 가능해야 함

고려한 대안:
- **URL Path Versioning** (`/api/v1/users`): 명확하고 직관적, 캐싱 친화적
- **Header Versioning** (`Accept: application/vnd.api.v1+json`): URL 깔끔, 하지만 디버깅 어려움
- **Query Parameter** (`/users?version=1`): 구현 간단, 하지만 캐싱 문제
- **Media Type Versioning**: RESTful 하지만 복잡도 높음

## Decision

**URL Path Versioning**을 채택합니다.

### 버전 경로 규칙

```
Public API:  /api/v{version}/{resource}
Admin API:   /admin/v{version}/{resource}
```

예시:
- `GET /api/v1/users` - Public User API v1
- `GET /admin/v1/users` - Admin User API v1
- `GET /api/v2/users` - Public User API v2 (향후)

### 버전 라이프사이클

```kotlin
enum class VersionStatus {
    CURRENT,    // 현재 권장 버전
    DEPRECATED, // 지원되지만 마이그레이션 권장
    PREVIEW,    // 미리보기 (변경 가능)
    SUNSET,     // 곧 제거될 버전
}
```

### 구현 패턴

1. **ApiVersionPaths 상수 사용**
```kotlin
@RestController
@RequestMapping(ApiVersionPaths.V1 + "/users")
class UserController
```

2. **VersionedController 인터페이스**
```kotlin
@RestController
class UserController : VersionedController {
    override val apiVersion = SupportedApiVersion.V1
}
```

3. **ApiVersionFilter로 헤더 자동 추가**
- `X-API-Version: v1` 응답 헤더
- `Deprecation: true` (deprecated 버전일 경우)
- `Link: rel="deprecation"` (문서 링크)

### 버전 변경 정책

| 변경 유형 | 버전 증가 | 예시 |
|----------|----------|------|
| 필드 추가 | 불필요 | 새 응답 필드 추가 |
| 선택적 파라미터 추가 | 불필요 | 새 쿼리 파라미터 |
| 필드 제거/이름 변경 | Major 버전 | `/v1` → `/v2` |
| 응답 구조 변경 | Major 버전 | JSON 구조 변경 |
| 행동 변경 | Major 버전 | 비즈니스 로직 변경 |

### 마이그레이션 전략

1. **Deprecation 공지** (최소 3개월)
   - 응답에 `Deprecation` 헤더 추가
   - API 문서에 경고 표시
   - 릴리스 노트에 마이그레이션 가이드 포함

2. **동시 운영** (최소 6개월)
   - 이전 버전과 새 버전 동시 운영
   - 모니터링으로 이전 버전 사용량 추적

3. **Sunset** (공지 후 최소 1개월)
   - `Sunset` 헤더로 제거 일정 공지
   - 410 Gone 응답으로 전환

## Consequences

### Positive

- **명확성**: URL만 보고 API 버전 확인 가능
- **캐싱 친화적**: CDN/프록시 캐싱에 적합
- **디버깅 용이**: 로그에서 버전 즉시 확인
- **API 문서 분리**: Swagger에서 버전별 문서 자동 분리
- **점진적 마이그레이션**: 클라이언트가 준비되면 URL만 변경

### Negative

- **URL 변경**: 버전 업그레이드 시 클라이언트 URL 수정 필요
- **코드 중복 가능성**: 버전 간 유사한 코드 존재 가능
- **라우팅 복잡도**: 버전별 라우팅 관리 필요

### Mitigation

- **컨트롤러 분리**: 버전별 컨트롤러로 코드 격리
- **공통 로직 추출**: 서비스 레이어에 공통 비즈니스 로직 유지
- **어댑터 패턴**: 버전 간 데이터 변환에 어댑터 사용

## Configuration

```yaml
# application.yml
api:
  version:
    base-path: /api
    admin-base-path: /admin
    default-version: 1
    include-version-header: true
    deprecation-warning-header: true
    minimum-version: 1
```

## References

- [API Versioning Best Practices](https://www.mnot.net/blog/2012/12/04/api-evolution)
- [RFC 8594: The Sunset HTTP Header Field](https://datatracker.ietf.org/doc/html/rfc8594)
- [ApiVersionPaths.kt](../../modules/common/src/main/kotlin/com/template/common/web/version/ApiVersionConfig.kt)
