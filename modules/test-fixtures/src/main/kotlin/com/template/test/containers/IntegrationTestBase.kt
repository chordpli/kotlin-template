package com.template.test.containers

import org.testcontainers.lifecycle.Startables
import java.util.stream.Stream

/**
 * 통합 테스트 기본 유틸리티.
 *
 * 여러 컨테이너를 조합하여 다양한 통합 테스트 시나리오 지원.
 *
 * ## 사용법
 *
 * 전체 스택 테스트:
 * ```kotlin
 * @SpringBootTest
 * class FullStackIntegrationTest {
 *     companion object {
 *         init {
 *             IntegrationTestContainers.startAll()
 *         }
 *
 *         @DynamicPropertySource
 *         @JvmStatic
 *         fun configureProperties(registry: DynamicPropertyRegistry) {
 *             IntegrationTestContainers.configureAll { key, value ->
 *                 registry.add(key, value)
 *             }
 *         }
 *     }
 * }
 * ```
 */
object IntegrationTestContainers {
    /**
     * 모든 컨테이너를 병렬로 시작.
     * 시작 시간을 최적화하기 위해 병렬 시작 사용.
     */
    @JvmStatic
    fun startAll() {
        Startables
            .deepStart(
                Stream.of(
                    PostgresTestContainer.instance,
                    RedisTestContainer.instance,
                    KafkaTestContainer.instance,
                ),
            ).join()
    }

    /**
     * PostgreSQL과 Redis만 시작.
     * 이벤트 발행이 필요 없는 테스트용.
     */
    @JvmStatic
    fun startPersistence() {
        Startables
            .deepStart(
                Stream.of(
                    PostgresTestContainer.instance,
                    RedisTestContainer.instance,
                ),
            ).join()
    }

    /**
     * PostgreSQL과 Kafka만 시작.
     * 이벤트 기반 테스트용.
     */
    @JvmStatic
    fun startWithEvents() {
        Startables
            .deepStart(
                Stream.of(
                    PostgresTestContainer.instance,
                    KafkaTestContainer.instance,
                ),
            ).join()
    }

    /**
     * 모든 컨테이너의 속성 설정.
     *
     * @param registry 동적 속성 레지스트리
     */
    @JvmStatic
    fun configureAll(registry: (String, () -> Any) -> Unit) {
        PostgresTestContainer.configureProperties(registry)
        RedisTestContainer.configureProperties(registry)
        KafkaTestContainer.configureProperties(registry)
    }

    /**
     * 영속성 계층(PostgreSQL, Redis)의 속성만 설정.
     *
     * @param registry 동적 속성 레지스트리
     */
    @JvmStatic
    fun configurePersistence(registry: (String, () -> Any) -> Unit) {
        PostgresTestContainer.configureProperties(registry)
        RedisTestContainer.configureProperties(registry)
    }

    /**
     * 이벤트 계층(PostgreSQL, Kafka)의 속성만 설정.
     *
     * @param registry 동적 속성 레지스트리
     */
    @JvmStatic
    fun configureWithEvents(registry: (String, () -> Any) -> Unit) {
        PostgresTestContainer.configureProperties(registry)
        KafkaTestContainer.configureProperties(registry)
    }
}

/**
 * 컨테이너 상태 확인 유틸리티.
 */
object ContainerHealthCheck {
    /**
     * PostgreSQL 컨테이너가 정상인지 확인.
     */
    @JvmStatic
    fun isPostgresReady(): Boolean = PostgresTestContainer.instance.isRunning

    /**
     * Redis 컨테이너가 정상인지 확인.
     */
    @JvmStatic
    fun isRedisReady(): Boolean = RedisTestContainer.instance.isRunning

    /**
     * Kafka 컨테이너가 정상인지 확인.
     */
    @JvmStatic
    fun isKafkaReady(): Boolean = KafkaTestContainer.instance.isRunning

    /**
     * 모든 컨테이너가 정상인지 확인.
     */
    @JvmStatic
    fun isAllReady(): Boolean = isPostgresReady() && isRedisReady() && isKafkaReady()

    /**
     * 영속성 컨테이너들이 정상인지 확인.
     */
    @JvmStatic
    fun isPersistenceReady(): Boolean = isPostgresReady() && isRedisReady()
}

/**
 * 테스트 데이터 정리 유틸리티.
 *
 * 테스트 간 데이터 격리를 위한 정리 작업 제공.
 */
object TestDataCleaner {
    /**
     * PostgreSQL 테이블 데이터 정리.
     *
     * @param jdbcTemplate Spring JdbcTemplate
     * @param tables 정리할 테이블 목록
     */
    @JvmStatic
    fun cleanPostgresTables(
        executeUpdate: (String) -> Unit,
        tables: List<String>,
    ) {
        // 외래 키 제약 조건을 일시적으로 비활성화
        executeUpdate("SET session_replication_role = 'replica'")
        tables.forEach { table ->
            executeUpdate("TRUNCATE TABLE $table CASCADE")
        }
        // 외래 키 제약 조건 다시 활성화
        executeUpdate("SET session_replication_role = 'origin'")
    }

    /**
     * Redis 키 정리.
     *
     * @param redisOperations Spring RedisTemplate operations
     * @param pattern 삭제할 키 패턴
     */
    @JvmStatic
    fun cleanRedisKeys(
        deleteKeys: (Set<String>) -> Unit,
        scanKeys: (String) -> Set<String>,
        pattern: String = "*",
    ) {
        val keys = scanKeys(pattern)
        if (keys.isNotEmpty()) {
            deleteKeys(keys)
        }
    }
}

/**
 * 테스트 환경 정보.
 *
 * 통합 테스트에서 컨테이너 연결 정보 조회에 사용.
 */
object TestEnvironment {
    /**
     * PostgreSQL 연결 정보.
     */
    object Postgres {
        val jdbcUrl: String get() = PostgresTestContainer.jdbcUrl
        val username: String get() = PostgresTestContainer.username
        val password: String get() = PostgresTestContainer.password
        val host: String get() = PostgresTestContainer.host
        val port: Int get() = PostgresTestContainer.port
    }

    /**
     * Redis 연결 정보.
     */
    object Redis {
        val host: String get() = RedisTestContainer.host
        val port: Int get() = RedisTestContainer.port
        val uri: String get() = RedisTestContainer.redisUri
    }

    /**
     * Kafka 연결 정보.
     */
    object Kafka {
        val bootstrapServers: String get() = KafkaTestContainer.bootstrapServers
        val host: String get() = KafkaTestContainer.host
        val port: Int get() = KafkaTestContainer.port
    }

    /**
     * 모든 연결 정보를 맵으로 반환.
     */
    @JvmStatic
    fun toMap(): Map<String, String> =
        mapOf(
            "postgres.url" to Postgres.jdbcUrl,
            "postgres.username" to Postgres.username,
            "postgres.host" to Postgres.host,
            "postgres.port" to Postgres.port.toString(),
            "redis.host" to Redis.host,
            "redis.port" to Redis.port.toString(),
            "redis.uri" to Redis.uri,
            "kafka.bootstrap-servers" to Kafka.bootstrapServers,
            "kafka.host" to Kafka.host,
            "kafka.port" to Kafka.port.toString(),
        )
}
