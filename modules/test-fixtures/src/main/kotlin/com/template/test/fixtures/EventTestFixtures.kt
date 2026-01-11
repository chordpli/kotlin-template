package com.template.test.fixtures

import com.template.core.domain.event.DomainEvent
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 도메인 이벤트 테스트 픽스처.
 *
 * 이벤트 발행 및 소비 테스트를 위한 유틸리티 제공.
 *
 * ## 사용법
 *
 * ```kotlin
 * class UserEventConsumerTest {
 *     private val eventCaptor = EventCaptor<UserCreatedEvent>()
 *
 *     @Test
 *     fun `should capture user created event`() {
 *         // Given
 *         val userId = TSID.fast().toString()
 *
 *         // When
 *         publishUserCreatedEvent(userId)
 *
 *         // Then
 *         eventCaptor.awaitEvent(timeout = Duration.ofSeconds(5)) {
 *             it.userId shouldBe userId
 *         }
 *     }
 * }
 * ```
 */
class EventCaptor<E : DomainEvent> {
    private val capturedEvents = CopyOnWriteArrayList<E>()
    private var latch = CountDownLatch(1)
    private var expectedCount = 1

    /**
     * 이벤트 캡처.
     */
    fun capture(event: E) {
        capturedEvents.add(event)
        if (capturedEvents.size >= expectedCount) {
            latch.countDown()
        }
    }

    /**
     * 이벤트가 도착할 때까지 대기.
     *
     * @param timeout 최대 대기 시간
     * @param assertions 이벤트에 대한 검증
     * @return 캡처된 이벤트
     */
    fun awaitEvent(
        timeout: Duration = Duration.ofSeconds(5),
        assertions: (E) -> Unit = {},
    ): E {
        val received = latch.await(timeout.toMillis(), TimeUnit.MILLISECONDS)
        if (!received) {
            throw AssertionError("이벤트를 $timeout 내에 수신하지 못했습니다")
        }
        val event = capturedEvents.first()
        assertions(event)
        return event
    }

    /**
     * 여러 이벤트가 도착할 때까지 대기.
     *
     * @param count 예상 이벤트 수
     * @param timeout 최대 대기 시간
     * @return 캡처된 이벤트 목록
     */
    fun awaitEvents(
        count: Int,
        timeout: Duration = Duration.ofSeconds(5),
    ): List<E> {
        expectedCount = count
        latch = CountDownLatch(1)

        val received = latch.await(timeout.toMillis(), TimeUnit.MILLISECONDS)
        if (!received) {
            throw AssertionError("$count 개의 이벤트를 $timeout 내에 수신하지 못했습니다. 수신: ${capturedEvents.size}")
        }
        return capturedEvents.toList()
    }

    /**
     * 이벤트가 발생하지 않음을 검증.
     *
     * @param timeout 대기 시간
     */
    fun assertNoEvent(timeout: Duration = Duration.ofMillis(500)) {
        Thread.sleep(timeout.toMillis())
        if (capturedEvents.isNotEmpty()) {
            throw AssertionError("이벤트가 발생하지 않아야 하지만 ${capturedEvents.size}개가 발생했습니다")
        }
    }

    /**
     * 캡처된 이벤트 목록 반환.
     */
    fun events(): List<E> = capturedEvents.toList()

    /**
     * 캡처 상태 초기화.
     */
    fun reset() {
        capturedEvents.clear()
        expectedCount = 1
        latch = CountDownLatch(1)
    }
}

/**
 * 테스트용 이벤트 빌더.
 *
 * 테스트 이벤트 생성을 위한 팩토리 패턴 제공.
 */
object TestEventBuilder {
    /**
     * 기본 이벤트 ID 생성.
     */
    fun generateEventId(): String = UUID.randomUUID().toString()

    /**
     * 현재 시간 반환.
     */
    fun now(): Instant = Instant.now()

    /**
     * 테스트용 상관관계 ID 생성.
     */
    fun generateCorrelationId(): String = "test-correlation-${UUID.randomUUID()}"

    /**
     * 테스트용 인과관계 ID 생성.
     */
    fun generateCausationId(): String = "test-causation-${UUID.randomUUID()}"
}

/**
 * 이벤트 발행 모의 객체.
 *
 * 실제 이벤트 발행 없이 발행된 이벤트를 검증.
 *
 * ```kotlin
 * class UserServiceTest {
 *     private val mockPublisher = MockEventPublisher()
 *     private val userService = UserService(mockPublisher)
 *
 *     @Test
 *     fun `should publish user created event`() {
 *         // When
 *         userService.createUser(command)
 *
 *         // Then
 *         mockPublisher.shouldHavePublished<UserCreatedEvent> {
 *             it.email shouldBe command.email
 *         }
 *     }
 * }
 * ```
 */
class MockEventPublisher {
    @PublishedApi
    internal val publishedEvents = CopyOnWriteArrayList<DomainEvent>()

    /**
     * 이벤트 발행 (캡처용).
     */
    fun publish(event: DomainEvent) {
        publishedEvents.add(event)
    }

    /**
     * 여러 이벤트 발행 (캡처용).
     */
    fun publishAll(events: List<DomainEvent>) {
        publishedEvents.addAll(events)
    }

    /**
     * 특정 타입의 이벤트가 발행되었는지 검증.
     */
    inline fun <reified E : DomainEvent> shouldHavePublished(assertions: (E) -> Unit = {}): E {
        val event =
            publishedEvents.filterIsInstance<E>().firstOrNull()
                ?: throw AssertionError(
                    "${E::class.simpleName} 이벤트가 발행되지 않았습니다. " +
                        "발행된 이벤트: ${publishedEvents.map { it::class.simpleName }}",
                )
        assertions(event)
        return event
    }

    /**
     * 특정 타입의 이벤트가 발행되지 않았는지 검증.
     */
    inline fun <reified E : DomainEvent> shouldNotHavePublished() {
        val events = publishedEvents.filterIsInstance<E>()
        if (events.isNotEmpty()) {
            throw AssertionError(
                "${E::class.simpleName} 이벤트가 발행되지 않아야 하지만 ${events.size}개가 발행되었습니다",
            )
        }
    }

    /**
     * 특정 타입의 모든 이벤트 반환.
     */
    inline fun <reified E : DomainEvent> eventsOfType(): List<E> = publishedEvents.filterIsInstance<E>()

    /**
     * 발행된 모든 이벤트 반환.
     */
    fun allEvents(): List<DomainEvent> = publishedEvents.toList()

    /**
     * 발행된 이벤트 수 반환.
     */
    fun eventCount(): Int = publishedEvents.size

    /**
     * 발행 기록 초기화.
     */
    fun reset() {
        publishedEvents.clear()
    }
}

/**
 * 이벤트 순서 검증 유틸리티.
 */
object EventOrderAssertion {
    /**
     * 이벤트가 특정 순서로 발생했는지 검증.
     *
     * @param events 검증할 이벤트 목록
     * @param expectedOrder 예상 이벤트 타입 순서
     */
    fun assertEventOrder(
        events: List<DomainEvent>,
        expectedOrder: List<Class<out DomainEvent>>,
    ) {
        if (events.size < expectedOrder.size) {
            throw AssertionError(
                "이벤트 수가 부족합니다. 예상: ${expectedOrder.size}, 실제: ${events.size}",
            )
        }

        expectedOrder.forEachIndexed { index, expectedType ->
            val actualType = events[index]::class.java
            if (!expectedType.isAssignableFrom(actualType)) {
                throw AssertionError(
                    "이벤트 순서가 올바르지 않습니다. " +
                        "인덱스 $index 에서 ${expectedType.simpleName} 예상, " +
                        "실제: ${actualType.simpleName}",
                )
            }
        }
    }
}
