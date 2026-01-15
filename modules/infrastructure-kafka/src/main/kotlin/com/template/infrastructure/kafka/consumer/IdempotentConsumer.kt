package com.template.infrastructure.kafka.consumer

import com.template.core.domain.event.DomainEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import java.time.Instant

private val logger = KotlinLogging.logger {}

/**
 * 멱등성 이벤트 컨슈머를 위한 추상 베이스 클래스.
 *
 * 처리된 이벤트 ID를 추적하여 각 이벤트가 정확히 한 번만 처리되도록 보장합니다.
 * 영속성을 위해 플러그인 가능한 [IdempotencyStore]를 사용합니다.
 *
 * ## 동작 방식
 *
 * 1. 처리 전, 이벤트 ID가 저장소에 존재하는지 확인
 * 2. 존재하면, 처리를 건너뜀 (이미 처리됨)
 * 3. 존재하지 않으면, 이벤트를 처리
 * 4. 성공적인 처리 후, 이벤트 ID를 처리됨으로 표시
 *
 * ## 사용법
 *
 * ```kotlin
 * @Component
 * class PaymentEventConsumer(
 *     idempotencyStore: IdempotencyStore
 * ) : IdempotentDomainEventConsumer<PaymentCompletedEvent>(idempotencyStore) {
 *
 *     override val eventType = "com.template.payment.payment-completed"
 *
 *     override suspend fun processEvent(event: PaymentCompletedEvent, metadata: EventMetadata) {
 *         // 고유 이벤트 ID당 한 번만 실행됨
 *         paymentService.confirmPayment(event.paymentId)
 *     }
 * }
 * ```
 *
 * @param E 도메인 이벤트 타입
 * @see IdempotencyStore
 */
@Suppress("TooGenericExceptionCaught")
abstract class IdempotentDomainEventConsumer<E : DomainEvent>(
    private val idempotencyStore: IdempotencyStore,
) : DomainEventConsumer<E>() {
    /**
     * 처리된 이벤트 ID를 보관할 기간.
     * 보관 기간을 커스터마이즈하려면 오버라이드하세요.
     */
    open val retentionPeriod: Duration = Duration.ofDays(DEFAULT_RETENTION_DAYS)

    companion object {
        const val DEFAULT_RETENTION_DAYS = 7L
    }

    /**
     * 아직 처리되지 않은 이벤트를 처리합니다.
     *
     * [handleEvent] 대신 여기에 비즈니스 로직을 구현하세요.
     */
    abstract suspend fun processEvent(
        event: E,
        metadata: EventMetadata,
    )

    /**
     * 중복 이벤트가 감지되었을 때 호출됩니다.
     *
     * 커스텀 중복 처리를 위해 오버라이드하세요 (예: 로깅, 메트릭).
     */
    open suspend fun onDuplicate(metadata: EventMetadata) {
        logger.debug { "중복 이벤트 건너뜀: type=$eventType, id=${metadata.eventId}" }
    }

    final override suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    ) {
        val eventId = metadata.eventId
        val consumerKey = "$consumerGroup:$eventId"

        // 이미 처리되었는지 확인
        if (idempotencyStore.isProcessed(consumerKey)) {
            onDuplicate(metadata)
            return
        }

        try {
            // 이벤트 처리
            processEvent(event, metadata)

            // 처리됨으로 표시
            idempotencyStore.markProcessed(consumerKey, retentionPeriod)

            logger.debug { "이벤트 처리됨: type=$eventType, id=$eventId" }
        } catch (e: Exception) {
            // 실패 시 처리됨으로 표시하지 않음
            logger.error(e) { "이벤트 처리 실패: type=$eventType, id=$eventId" }
            throw e
        }
    }
}

/**
 * 처리된 이벤트 ID를 추적하기 위한 저장소.
 *
 * 다양한 백엔드를 사용한 구현이 가능합니다:
 * - Redis (분산 시스템에 권장)
 * - 데이터베이스
 * - 인메모리 (테스트 전용)
 *
 * @see InMemoryIdempotencyStore
 */
interface IdempotencyStore {
    /**
     * 이벤트 ID가 처리되었는지 확인합니다.
     *
     * @param key 고유 키 (보통 consumer-group:event-id)
     * @return 이벤트가 처리되었으면 true
     */
    suspend fun isProcessed(key: String): Boolean

    /**
     * 이벤트 ID를 처리됨으로 표시합니다.
     *
     * @param key 고유 키
     * @param ttl 이 마커를 보관할 기간
     */
    suspend fun markProcessed(
        key: String,
        ttl: Duration,
    )

    /**
     * 처리됨 마커를 제거합니다.
     *
     * 테스트나 수동 개입에 유용합니다.
     *
     * @param key 고유 키
     */
    suspend fun remove(key: String)
}

/**
 * [IdempotencyStore]의 인메모리 구현.
 *
 * **테스트 전용** - 재시작 시 영속성이 유지되지 않고
 * 분산 환경에서 동작하지 않아 운영 환경에 적합하지 않습니다.
 */
class InMemoryIdempotencyStore : IdempotencyStore {
    private val store = mutableMapOf<String, Instant>()

    override suspend fun isProcessed(key: String): Boolean {
        val expiry = store[key] ?: return false
        if (Instant.now().isAfter(expiry)) {
            store.remove(key)
            return false
        }
        return true
    }

    override suspend fun markProcessed(
        key: String,
        ttl: Duration,
    ) {
        store[key] = Instant.now().plus(ttl)
    }

    override suspend fun remove(key: String) {
        store.remove(key)
    }

    /**
     * 저장된 모든 항목을 지웁니다.
     * 테스트에 유용합니다.
     */
    fun clear() {
        store.clear()
    }

    /**
     * 저장된 항목 수를 반환합니다.
     */
    fun size(): Int = store.size
}

/**
 * 모든 [DomainEventConsumer]에 멱등성을 추가하는 데코레이터.
 *
 * [IdempotentDomainEventConsumer]를 상속할 수 없을 때 사용하세요:
 *
 * ```kotlin
 * @Bean
 * fun idempotentUserConsumer(
 *     delegate: UserCreatedEventConsumer,
 *     store: IdempotencyStore
 * ) = IdempotencyDecorator(delegate, store)
 * ```
 */
@Suppress("TooGenericExceptionCaught")
class IdempotencyDecorator<E : DomainEvent>(
    private val delegate: DomainEventConsumer<E>,
    private val idempotencyStore: IdempotencyStore,
    private val retentionPeriod: Duration = Duration.ofDays(IdempotentDomainEventConsumer.DEFAULT_RETENTION_DAYS),
) : DomainEventConsumer<E>() {
    override val eventType: String get() = delegate.eventType
    override val consumerGroup: String get() = delegate.consumerGroup

    override suspend fun handleEvent(
        event: E,
        metadata: EventMetadata,
    ) {
        val key = "$consumerGroup:${metadata.eventId}"

        if (idempotencyStore.isProcessed(key)) {
            logger.debug { "중복 이벤트 건너뜀: type=$eventType, id=${metadata.eventId}" }
            return
        }

        delegate.handleEvent(event, metadata)
        idempotencyStore.markProcessed(key, retentionPeriod)
    }

    override suspend fun onFailure(
        event: E?,
        metadata: EventMetadata,
        exception: Throwable,
    ) {
        delegate.onFailure(event, metadata, exception)
    }

    override suspend fun beforeHandle(metadata: EventMetadata): Boolean = delegate.beforeHandle(metadata)

    override suspend fun afterHandle(
        event: E,
        metadata: EventMetadata,
    ) = delegate.afterHandle(event, metadata)
}
