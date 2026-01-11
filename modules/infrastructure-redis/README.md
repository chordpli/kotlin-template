# 📮 Infrastructure: Redis Module

> **Mentor's Note**:
> 이 모듈은 **Redis**를 활용한 캐싱(Caching) 및 고속 데이터 저장소를 제공합니다.
> 단순 캐싱(`@Cacheable`)뿐만 아니라, `Scenario B`(예산 차감)나 `Scenario D`(좌석 선점) 같은 고성능 원자적 연산이 필요한 경우를 위해 `RedisTemplate`도 제공합니다.

---

## 1. 🚀 시작하기 (Getting Started)

### 1.1 의존성 추가
사용하고자 하는 앱 모듈(`apps/service` 등)의 `build.gradle.kts`에 추가합니다.

```kotlin
dependencies {
    implementation(projects.modules.infrastructureRedis)
}
```

### 1.2 로컬 환경 실행
프로젝트 루트의 `docker-compose.yml`을 통해 실행합니다.

```bash
docker-compose up -d redis
```

### 1.3 설정 (application.yml)

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

---

## 2. 📝 사용 방법 (Usage)

### 2.1 메서드 캐싱 (@Cacheable)
가장 쉬운 사용법입니다. DB 조회 결과를 자동으로 캐싱합니다.
`RedisConfig`에 `GenericJackson2JsonRedisSerializer`가 설정되어 있어 JSON으로 저장됩니다.

```kotlin
@Service
class ProductService(private val productRepository: ProductRepositoryPort) {

    // cacheNames: 캐시 키 prefix
    // key: 캐시 키 suffix (SpEL 사용)
    @Cacheable(cacheNames = ["products"], key = "#productId")
    fun getProduct(productId: Long): Product {
        return productRepository.findById(productId) 
            ?: throw ProductNotFoundException(productId)
    }
    
    @CacheEvict(cacheNames = ["products"], key = "#productId")
    fun updateProduct(productId: Long, ...) {
        // 업데이트 시 캐시 제거
    }
}
```

### 2.2 직접 접근 (RedisTemplate)
더 정교한 제어가 필요할 때(List, Set, SortedSet, HyperLogLog 등) 사용합니다.

```kotlin
@Service
class BudgetService(
    // 1. JSON 객체 저장이 필요할 때
    private val redisTemplate: RedisTemplate<String, Any>,
    
    // 2. 단순 문자열/숫자 처리가 필요할 때 (성능이 약간 더 좋음)
    private val stringRedisTemplate: StringRedisTemplate
) {
    fun deductBudget(campaignId: String, amount: Long) {
        val key = "budget:$campaignId"
        
        // decrement는 원자적(Atomic) 연산이라 동시성 문제에 안전합니다.
        val remaining = stringRedisTemplate.opsForValue().decrement(key, amount)
        
        if (remaining != null && remaining < 0) {
            // 롤백 (보상 트랜잭션)
            stringRedisTemplate.opsForValue().increment(key, amount)
            throw BudgetExceededException()
        }
    }
}
```

---

## 3. 🧠 시니어의 조언 (Best Practices)

1.  **JSON 직렬화 주의점**: Kotlin 클래스를 JSON으로 저장하려면 기본 생성자나 `jackson-module-kotlin` 설정이 중요합니다. 현재 모듈에는 설정이 되어 있지만, 캐싱 대상 객체는 가급적 **DTO**나 **불변 객체**를 사용하는 것이 좋습니다.

2.  **TTL (만료 시간)**: Redis는 메모리 기반입니다. 용량은 무한하지 않습니다. 캐시를 심을 때는 **반드시 만료 시간(TTL)** 정책을 고민하세요. (`@Cacheable` 기본 설정은 무제한일 수 있으니 `CacheConfig` 커스터마이징 필요)

3.  **Key Naming**: 키 충돌 방지를 위해 `domain:id` 형태(예: `user:123`, `session:abc`)의 네임스페이스 규칙을 팀 내에서 정하는 것이 중요합니다.
