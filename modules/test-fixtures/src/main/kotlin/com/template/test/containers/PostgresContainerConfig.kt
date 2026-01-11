package com.template.test.containers

import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * 통합 테스트를 위한 공유 PostgreSQL 컨테이너 설정.
 *
 * JUnit 5 사용법:
 * ```kotlin
 * @Testcontainers
 * class MyIntegrationTest {
 *     companion object {
 *         @Container
 *         @JvmStatic
 *         val postgres = PostgresTestContainer.instance
 *     }
 *
 *     @DynamicPropertySource
 *     @JvmStatic
 *     fun configureProperties(registry: DynamicPropertyRegistry) {
 *         PostgresTestContainer.configureProperties(registry)
 *     }
 * }
 * ```
 *
 * 또는 추상 기본 클래스 사용:
 * ```kotlin
 * class MyIntegrationTest : AbstractPostgresIntegrationTest() {
 *     @Test
 *     fun `should do something`() {
 *         // 테스트 코드
 *     }
 * }
 * ```
 */
object PostgresTestContainer {
    private const val POSTGRES_IMAGE = "postgres:16-alpine"
    private const val DATABASE_NAME = "testdb"
    private const val USERNAME = "test"
    private const val PASSWORD = "test"

    /**
     * 싱글톤 PostgreSQL 컨테이너 인스턴스.
     * 테스트 간 컨테이너를 재사용하기 위해 싱글톤 패턴 사용.
     */
    @JvmStatic
    val instance: PostgreSQLContainer<*> by lazy {
        PostgreSQLContainer(DockerImageName.parse(POSTGRES_IMAGE))
            .withDatabaseName(DATABASE_NAME)
            .withUsername(USERNAME)
            .withPassword(PASSWORD)
            .withReuse(true)
            .also { it.start() }
    }

    /**
     * Spring Boot 데이터 소스 속성 설정.
     *
     * @param registry Spring Boot 테스트용 동적 속성 레지스트리
     */
    @JvmStatic
    fun configureProperties(registry: (String, () -> Any) -> Unit) {
        registry("spring.datasource.url") { instance.jdbcUrl }
        registry("spring.datasource.username") { instance.username }
        registry("spring.datasource.password") { instance.password }
        registry("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
        registry("spring.jpa.hibernate.ddl-auto") { "create-drop" }
    }

    /**
     * 실행 중인 컨테이너의 JDBC URL 반환.
     */
    @JvmStatic
    val jdbcUrl: String
        get() = instance.jdbcUrl

    /**
     * 실행 중인 컨테이너의 사용자명 반환.
     */
    @JvmStatic
    val username: String
        get() = instance.username

    /**
     * 실행 중인 컨테이너의 비밀번호 반환.
     */
    @JvmStatic
    val password: String
        get() = instance.password

    /**
     * 실행 중인 컨테이너의 호스트 반환.
     */
    @JvmStatic
    val host: String
        get() = instance.host

    /**
     * 실행 중인 컨테이너의 매핑된 포트 반환.
     */
    @JvmStatic
    val port: Int
        get() = instance.firstMappedPort
}

/**
 * 테스트별 PostgreSQL 컨테이너 생성 팩토리.
 *
 * 공유 싱글톤 대신 테스트 클래스별로 격리된 컨테이너가 필요할 때 사용.
 */
object PostgresContainerFactory {
    private const val POSTGRES_IMAGE = "postgres:16-alpine"

    /**
     * 새 PostgreSQL 컨테이너 생성.
     *
     * @param databaseName 데이터베이스 이름 (기본값: testdb)
     * @param username 사용자명 (기본값: test)
     * @param password 비밀번호 (기본값: test)
     * @return 설정된 PostgreSQLContainer
     */
    @JvmStatic
    fun create(
        databaseName: String = "testdb",
        username: String = "test",
        password: String = "test",
    ): PostgreSQLContainer<*> =
        PostgreSQLContainer(DockerImageName.parse(POSTGRES_IMAGE))
            .withDatabaseName(databaseName)
            .withUsername(username)
            .withPassword(password)

    /**
     * 커스텀 초기화 스크립트가 포함된 PostgreSQL 컨테이너 생성.
     *
     * @param initScript SQL 초기화 스크립트의 리소스 경로
     * @return 초기화 스크립트가 설정된 PostgreSQLContainer
     */
    @JvmStatic
    fun createWithInitScript(
        initScript: String,
        databaseName: String = "testdb",
        username: String = "test",
        password: String = "test",
    ): PostgreSQLContainer<*> =
        create(databaseName, username, password)
            .withInitScript(initScript)
}
