package com.template.core.application.query

import com.template.core.domain.event.DomainEvent

/**
 * 도메인 이벤트로부터 읽기 모델을 업데이트하기 위한 프로젝션 인터페이스.
 *
 * 프로젝션은 도메인 이벤트에 반응하여 읽기 모델을 업데이트하는 이벤트 핸들러입니다.
 * CQRS와 이벤트 소싱의 핵심 구성 요소입니다.
 *
 * 주요 특징:
 * - 멱등성: 동일한 이벤트를 여러 번 처리해도 안전함
 * - 결과적 일관성: 읽기 모델이 쓰기 모델보다 지연될 수 있음
 * - 단일 책임: 각 프로젝션은 특정 이벤트를 처리함
 *
 * 사용 예:
 * ```kotlin
 * @Component
 * class UserProjection(
 *     private val repository: UserReadModelRepository,
 * ) : Projection<UserEvent> {
 *
 *     @EventListener
 *     override fun project(event: UserEvent) {
 *         when (event) {
 *             is UserCreatedEvent -> createReadModel(event)
 *             is UserEmailChangedEvent -> updateEmail(event)
 *             is UserDeletedEvent -> deleteReadModel(event)
 *         }
 *     }
 * }
 * ```
 *
 * @param E 이 프로젝션이 처리하는 기본 이벤트 타입
 */
interface Projection<E : DomainEvent> {
    /**
     * 도메인 이벤트를 투영하여 읽기 모델을 업데이트합니다.
     *
     * 이 메서드는 멱등성을 가져야 합니다 - 동일한 이벤트를 여러 번 처리해도
     * 한 번 처리한 것과 같은 효과를 가져야 합니다.
     *
     * @param event 투영할 도메인 이벤트
     */
    fun project(event: E)

    /**
     * 이 프로젝션이 처리하는 이벤트 타입들을 반환합니다.
     *
     * 이벤트를 올바른 프로젝션으로 라우팅하는 데 사용됩니다.
     * 기본 구현은 빈 집합을 반환합니다 (타입 E의 모든 이벤트 처리).
     *
     * @return 이 프로젝션이 처리하는 이벤트 클래스 타입 집합
     */
    fun handledEventTypes(): Set<Class<out E>> = emptySet()
}

/**
 * 여러 특정 이벤트 타입을 처리하는 프로젝션.
 *
 * 프로젝션 내에서 다양한 이벤트를 처리하기 위한 타입 안전한 방법을 제공합니다.
 *
 * 사용 예:
 * ```kotlin
 * @Component
 * class OrderProjection(
 *     private val repository: OrderReadModelRepository,
 * ) : TypedProjection<OrderEvent>() {
 *
 *     init {
 *         on<OrderCreatedEvent> { event -> createReadModel(event) }
 *         on<OrderShippedEvent> { event -> updateShippingStatus(event) }
 *         on<OrderCancelledEvent> { event -> updateCancelledStatus(event) }
 *     }
 * }
 * ```
 *
 * @param E 기본 이벤트 타입
 */
abstract class TypedProjection<E : DomainEvent> : Projection<E> {
    @PublishedApi
    internal val handlers = mutableMapOf<Class<*>, (E) -> Unit>()

    /**
     * 특정 이벤트 타입에 대한 핸들러를 등록합니다.
     *
     * @param handler 이 이벤트 타입에 대한 핸들러 함수
     */
    @Suppress("UNCHECKED_CAST")
    protected inline fun <reified T : E> on(noinline handler: (T) -> Unit) {
        handlers[T::class.java] = { event -> handler(event as T) }
    }

    override fun project(event: E) {
        handlers[event::class.java]?.invoke(event)
    }

    override fun handledEventTypes(): Set<Class<out E>> {
        @Suppress("UNCHECKED_CAST")
        return handlers.keys as Set<Class<out E>>
    }
}

/**
 * 이벤트를 비동기적으로 처리하는 비동기 프로젝션.
 *
 * 다음과 같은 프로젝션에 유용합니다:
 * - 처리 시간이 오래 걸림
 * - 결과적 일관성을 허용함
 * - 커맨드 흐름과 분리되어야 함
 *
 * @param E 기본 이벤트 타입
 */
interface AsyncProjection<E : DomainEvent> : Projection<E> {
    /**
     * 도메인 이벤트를 비동기적으로 투영합니다.
     *
     * @param event 투영할 도메인 이벤트
     */
    suspend fun projectAsync(event: E)

    /**
     * 기본 동기 프로젝션은 비동기 메서드로 위임하지 않습니다.
     * 비동기 처리가 필요함을 알리기 위해 예외를 던집니다.
     */
    override fun project(event: E) {
        // 구현 참고: 실제 사용 시에는 이 메서드가 Spring의 비동기 이벤트 핸들링이나
        // 전용 코루틴 디스패처에 의해 관리되는 코루틴 스코프 내에서 호출되어야 합니다.
        throw UnsupportedOperationException(
            "비동기 프로젝션에는 projectAsync()를 사용하세요. " +
                "이벤트 리스너가 비동기 처리를 위해 구성되었는지 확인하세요.",
        )
    }
}

/**
 * 이벤트로부터 전체 읽기 모델을 다시 빌드하는 프로젝션.
 *
 * 다음 용도로 사용됩니다:
 * - 초기 읽기 모델 데이터 생성
 * - 스키마 변경 후 재구축
 * - 재해 복구
 *
 * @param E 기본 이벤트 타입
 */
interface ReplayableProjection<E : DomainEvent> : Projection<E> {
    /**
     * 재구축 전 읽기 모델을 초기화합니다.
     *
     * 리플레이를 준비하기 위해 이 프로젝션의 모든 데이터를 삭제해야 합니다.
     */
    fun clear()

    /**
     * 이벤트 스트림으로부터 읽기 모델을 재구축합니다.
     *
     * @param events 리플레이할 이벤트 시퀀스
     */
    fun rebuild(events: Sequence<E>) {
        clear()
        events.forEach { project(it) }
    }

    /**
     * 마지막으로 처리된 이벤트 위치/시퀀스 번호를 반환합니다.
     *
     * 특정 지점부터 프로젝션을 재개하는 데 사용됩니다.
     *
     * @return 마지막 처리 위치, 또는 처리된 적이 없으면 null
     */
    fun lastProcessedPosition(): Long?
}
