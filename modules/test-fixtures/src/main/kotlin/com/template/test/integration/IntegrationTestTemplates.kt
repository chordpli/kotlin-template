package com.template.test.integration

import com.template.test.containers.IntegrationTestContainers
import com.template.test.containers.KafkaTestContainer
import com.template.test.containers.PostgresTestContainer
import com.template.test.containers.RedisTestContainer
import io.kotest.core.spec.style.DescribeSpec
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

// 사용 가능한 템플릿:
// - PostgresOnlyIntegrationTemplate: PostgreSQL만 필요한 테스트
// - FullStackIntegrationTemplate: 모든 인프라가 필요한 테스트
// - KafkaIntegrationTemplate: Kafka 이벤트 테스트
// - RedisIntegrationTemplate: Redis 캐싱 테스트

/**
 * PostgreSQL 통합 테스트 템플릿.
 *
 * JPA/JDBC 기반 영속성 테스트에 사용.
 *
 * ## 사용법
 *
 * ```kotlin
 * @SpringBootTest
 * class UserRepositoryIntegrationTest : PostgresOnlyIntegrationTemplate() {
 *
 *     @Autowired
 *     lateinit var userRepository: UserRepository
 *
 *     @Test
 *     fun `should save and find user`() {
 *         // Given
 *         val user = UserBuilder.create()
 *
 *         // When
 *         val saved = userRepository.save(user)
 *         val found = userRepository.findById(saved.id)
 *
 *         // Then
 *         found shouldNotBe null
 *         found?.name shouldBe user.name
 *     }
 * }
 * ```
 */
abstract class PostgresOnlyIntegrationTemplate {
    companion object {
        init {
            PostgresTestContainer.instance // 컨테이너 시작
        }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            PostgresTestContainer.configureProperties { key, value ->
                registry.add(key, value)
            }
        }
    }
}

/**
 * 전체 스택 통합 테스트 템플릿.
 *
 * PostgreSQL, Redis, Kafka 모두 필요한 E2E 테스트에 사용.
 *
 * ## 사용법
 *
 * ```kotlin
 * @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
 * class OrderFlowIntegrationTest : FullStackIntegrationTemplate() {
 *
 *     @Autowired
 *     lateinit var testRestTemplate: TestRestTemplate
 *
 *     @Test
 *     fun `should complete order flow`() {
 *         // Given
 *         val orderRequest = CreateOrderRequest(...)
 *
 *         // When
 *         val response = testRestTemplate.postForEntity(
 *             "/api/orders", orderRequest, OrderResponse::class.java
 *         )
 *
 *         // Then
 *         response.statusCode shouldBe HttpStatus.CREATED
 *     }
 * }
 * ```
 */
abstract class FullStackIntegrationTemplate {
    companion object {
        init {
            IntegrationTestContainers.startAll()
        }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            IntegrationTestContainers.configureAll { key, value ->
                registry.add(key, value)
            }
        }
    }
}

/**
 * Kafka 통합 테스트 템플릿.
 *
 * 이벤트 발행/소비 테스트에 사용.
 *
 * ## 사용법
 *
 * ```kotlin
 * @SpringBootTest
 * class OrderEventPublisherIntegrationTest : KafkaIntegrationTemplate() {
 *
 *     @Autowired
 *     lateinit var orderEventPublisher: OrderEventPublisher
 *
 *     @Autowired
 *     lateinit var kafkaTemplate: KafkaTemplate<String, String>
 *
 *     private val eventCaptor = EventCaptor<OrderCreatedEvent>()
 *
 *     @Test
 *     fun `should publish order created event`() {
 *         // Given
 *         val orderId = TSID.fast().toString()
 *
 *         // When
 *         orderEventPublisher.publish(OrderCreatedEvent(orderId))
 *
 *         // Then
 *         eventCaptor.awaitEvent(timeout = Duration.ofSeconds(5)) {
 *             it.orderId shouldBe orderId
 *         }
 *     }
 * }
 * ```
 */
abstract class KafkaIntegrationTemplate {
    companion object {
        init {
            KafkaTestContainer.instance // 컨테이너 시작
        }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            KafkaTestContainer.configureProperties { key, value ->
                registry.add(key, value)
            }
        }
    }
}

/**
 * Redis 통합 테스트 템플릿.
 *
 * 캐싱 및 세션 관리 테스트에 사용.
 *
 * ## 사용법
 *
 * ```kotlin
 * @SpringBootTest
 * class UserCacheIntegrationTest : RedisIntegrationTemplate() {
 *
 *     @Autowired
 *     lateinit var redisTemplate: RedisTemplate<String, String>
 *
 *     @Autowired
 *     lateinit var userCacheService: UserCacheService
 *
 *     @Test
 *     fun `should cache user data`() {
 *         // Given
 *         val userId = TSID.fast().toString()
 *         val userData = UserData(userId, "John")
 *
 *         // When
 *         userCacheService.cache(userData)
 *
 *         // Then
 *         val cached = userCacheService.get(userId)
 *         cached shouldNotBe null
 *         cached?.name shouldBe "John"
 *     }
 * }
 * ```
 */
abstract class RedisIntegrationTemplate {
    companion object {
        init {
            RedisTestContainer.instance // 컨테이너 시작
        }

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            RedisTestContainer.configureProperties { key, value ->
                registry.add(key, value)
            }
        }
    }
}

/**
 * Kotest DescribeSpec 기반 통합 테스트 템플릿.
 *
 * BDD 스타일 테스트에 사용.
 *
 * ## 사용법
 *
 * ```kotlin
 * @SpringBootTest
 * class UserServiceKotestIntegrationTest(
 *     private val userService: UserService
 * ) : KotestIntegrationSpec() {
 *
 *     init {
 *         describe("UserService") {
 *             context("사용자 생성 시") {
 *                 it("should save user to database") {
 *                     // Given
 *                     val command = CreateUserCommand(...)
 *
 *                     // When
 *                     val result = userService.createUser(command)
 *
 *                     // Then
 *                     result.shouldBeSuccess()
 *                 }
 *             }
 *         }
 *     }
 * }
 * ```
 */
abstract class KotestIntegrationSpec : DescribeSpec() {
    companion object {
        init {
            IntegrationTestContainers.startAll()
        }
    }
}

/**
 * 데이터베이스 정리 확장 함수.
 *
 * @Transactional을 사용하지 않을 때 테스트 간 격리 보장.
 */
interface DatabaseCleaner {
    /**
     * 지정된 테이블의 모든 데이터 삭제.
     *
     * @param tables 정리할 테이블 이름 목록
     */
    fun cleanTables(tables: List<String>)

    /**
     * 모든 테이블 데이터 삭제.
     */
    fun cleanAll()
}

/**
 * 통합 테스트 유틸리티 확장 함수.
 */
object IntegrationTestUtils {
    /**
     * 조건이 충족될 때까지 폴링.
     *
     * @param timeout 최대 대기 시간 (밀리초)
     * @param interval 폴링 간격 (밀리초)
     * @param condition 확인할 조건
     */
    fun waitUntil(
        timeout: Long = 5000,
        interval: Long = 100,
        condition: () -> Boolean,
    ) {
        val endTime = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < endTime) {
            if (condition()) return
            Thread.sleep(interval)
        }
        throw AssertionError("조건이 ${timeout}ms 내에 충족되지 않았습니다")
    }

    /**
     * 지정된 시간 동안 대기.
     *
     * 비동기 작업 완료 대기 시 사용.
     *
     * @param millis 대기 시간 (밀리초)
     */
    fun waitFor(millis: Long) {
        Thread.sleep(millis)
    }
}
