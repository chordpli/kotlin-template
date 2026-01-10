# 💾 Infrastructure: Persistence (JPA) Module

> **Mentor's Note**:
> 이 모듈은 **Spring Data JPA**와 **Hibernate**를 사용한 관계형 데이터베이스(RDB) 어댑터 모음입니다.
> `QueryDSL` 설정과 `BaseEntity` 같은 공통 영속성 패턴이 포함되어 있습니다.

---

## 1. 🚀 시작하기 (Getting Started)

### 1.1 의존성 추가
대부분의 도메인 모듈(`modules/user` 등)은 이 모듈이 필요합니다.

```kotlin
dependencies {
    implementation(projects.modules.infrastructure)
}
```

---

## 2. 📝 주요 컴포넌트

### 2.1 BaseTimeEntity
모든 엔티티는 생성 시간과 수정 시간을 가져야 합니다. 이를 상속받아 사용하세요.

```kotlin
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseTimeEntity {
    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: Instant = Instant.now()
}
```

### 2.2 어댑터 패턴 구현 (Repository Adapter)
헥사고날 아키텍처에서 가장 중요한 부분입니다.

1.  **Port (Interface)**: `core` 모듈에 정의됨 (`UserRepositoryPort`)
2.  **Adapter (Class)**: `infrastructure` (또는 도메인 모듈 내 infra 패키지)에 정의됨

```kotlin
@Repository
class UserRepositoryAdapter(
    private val jpaRepository: UserJpaRepository, // Spring Data JPA
    private val queryFactory: JPAQueryFactory     // QueryDSL
) : UserRepositoryPort {
    
    override fun save(user: User): User {
        // Domain Model -> JPA Entity 변환
        val entity = UserEntity.from(user)
        return jpaRepository.save(entity).toDomain()
    }
}
```

---

## 3. 🧠 시니어의 조언 (Best Practices)

1.  **엔티티 ≠ 도메인 모델**: JPA Entity(`@Entity`)를 도메인 로직(`modules/core`)까지 침범시키지 마세요. 번거롭더라도 **변환(Mapping)** 과정을 거치는 것이 장기적으로 훨씬 유연합니다. (DB 테이블을 바꾼다고 비즈니스 로직을 수정하고 싶진 않으시죠?)

2.  **지연 로딩 (Lazy Loading)**: 기본적으로 `FetchType.LAZY`를 사용하세요. `EAGER`는 N+1 문제의 주범입니다. 필요한 경우 `JOIN FETCH`나 `EntityGraph`를 사용하세요.

3.  **OSIV (Open Session In View)**: 이 템플릿의 기본 설정(`application.yml`)을 확인하세요. 대규모 트래픽 환경에서는 OSIV를 `false`로 끄는 것이 DB 커넥션 고갈을 막는 길입니다. (대신 트랜잭션 범위 내에서 필요한 데이터를 모두 로딩해야 합니다.)
