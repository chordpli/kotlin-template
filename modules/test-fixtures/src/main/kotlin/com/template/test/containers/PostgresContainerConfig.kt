package com.template.test.containers

import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * Shared PostgreSQL container configuration for integration tests.
 *
 * Usage in JUnit 5:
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
 * Or use the abstract base class:
 * ```kotlin
 * class MyIntegrationTest : AbstractPostgresIntegrationTest() {
 *     @Test
 *     fun `should do something`() {
 *         // Test code here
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
     * Singleton PostgreSQL container instance.
     * Uses a singleton pattern to reuse the container across tests.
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
     * Configures Spring Boot data source properties.
     *
     * @param registry Dynamic property registry for Spring Boot test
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
     * Gets the JDBC URL for the running container.
     */
    @JvmStatic
    val jdbcUrl: String
        get() = instance.jdbcUrl

    /**
     * Gets the username for the running container.
     */
    @JvmStatic
    val username: String
        get() = instance.username

    /**
     * Gets the password for the running container.
     */
    @JvmStatic
    val password: String
        get() = instance.password

    /**
     * Gets the host for the running container.
     */
    @JvmStatic
    val host: String
        get() = instance.host

    /**
     * Gets the mapped port for the running container.
     */
    @JvmStatic
    val port: Int
        get() = instance.firstMappedPort
}

/**
 * Factory for creating test-specific PostgreSQL containers.
 *
 * Use this when you need isolated containers per test class
 * instead of the shared singleton.
 */
object PostgresContainerFactory {
    private const val POSTGRES_IMAGE = "postgres:16-alpine"

    /**
     * Creates a new PostgreSQL container.
     *
     * @param databaseName Database name (default: testdb)
     * @param username Username (default: test)
     * @param password Password (default: test)
     * @return Configured PostgreSQLContainer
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
     * Creates a PostgreSQL container with custom init script.
     *
     * @param initScript Resource path to SQL init script
     * @return Configured PostgreSQLContainer with init script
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
