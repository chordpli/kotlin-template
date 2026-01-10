package com.template.test.containers

import com.redis.testcontainers.RedisContainer
import org.testcontainers.utility.DockerImageName

/**
 * Redis 컨테이너 테스트 설정.
 *
 * Redis 통합 테스트를 위한 공유 컨테이너 제공.
 * 싱글톤 패턴을 사용하여 테스트 간 컨테이너 재사용.
 *
 * ## 사용법
 *
 * JUnit 5 직접 사용:
 * ```kotlin
 * @Testcontainers
 * class MyIntegrationTest {
 *     companion object {
 *         @Container
 *         @JvmStatic
 *         val redis = RedisTestContainer.instance
 *     }
 *
 *     @DynamicPropertySource
 *     @JvmStatic
 *     fun configureProperties(registry: DynamicPropertyRegistry) {
 *         RedisTestContainer.configureProperties(registry)
 *     }
 * }
 * ```
 *
 * 또는 추상 기본 클래스 사용:
 * ```kotlin
 * class MyIntegrationTest : AbstractRedisIntegrationTest() {
 *     @Test
 *     fun `should do something`() {
 *         // 테스트 코드
 *     }
 * }
 * ```
 */
object RedisTestContainer {
    private const val REDIS_IMAGE = "redis:7-alpine"

    /**
     * 싱글톤 Redis 컨테이너 인스턴스.
     * 테스트 간 재사용을 위해 싱글톤 패턴 사용.
     */
    @JvmStatic
    val instance: RedisContainer by lazy {
        RedisContainer(DockerImageName.parse(REDIS_IMAGE))
            .withReuse(true)
            .also { it.start() }
    }

    /**
     * Spring Boot Redis 속성 설정.
     *
     * @param registry 동적 속성 레지스트리
     */
    @JvmStatic
    fun configureProperties(registry: (String, () -> Any) -> Unit) {
        registry("spring.data.redis.host") { instance.host }
        registry("spring.data.redis.port") { instance.firstMappedPort }
    }

    /**
     * Redis 호스트 반환.
     */
    @JvmStatic
    val host: String
        get() = instance.host

    /**
     * Redis 포트 반환.
     */
    @JvmStatic
    val port: Int
        get() = instance.firstMappedPort

    /**
     * Redis 연결 URI 반환.
     */
    @JvmStatic
    val redisUri: String
        get() = "redis://$host:$port"
}

/**
 * Redis 컨테이너 팩토리.
 *
 * 공유 싱글톤 대신 테스트별로 격리된 컨테이너가 필요할 때 사용.
 */
object RedisContainerFactory {
    private const val REDIS_IMAGE = "redis:7-alpine"

    /**
     * 새 Redis 컨테이너 생성.
     *
     * @return 설정된 RedisContainer
     */
    @JvmStatic
    fun create(): RedisContainer = RedisContainer(DockerImageName.parse(REDIS_IMAGE))

    /**
     * 비밀번호 인증이 활성화된 Redis 컨테이너 생성.
     *
     * @param password Redis 비밀번호
     * @return 인증이 설정된 RedisContainer
     */
    @JvmStatic
    fun createWithAuth(password: String): RedisContainer =
        RedisContainer(DockerImageName.parse(REDIS_IMAGE))
            .withEnv("REDIS_PASSWORD", password)
}
