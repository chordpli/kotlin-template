package com.template.core.application.saga

/**
 * Saga의 단일 스텝을 나타냅니다.
 *
 * 각 스텝은 다음을 가집니다:
 * - 비즈니스 로직을 수행하는 실행 액션
 * - 이후 스텝이 실패할 경우 변경사항을 롤백하는 보상 액션
 *
 * @param T saga 스텝 간에 공유되는 컨텍스트 타입
 * @param R 이 스텝의 결과 타입
 */
interface SagaStep<T : SagaContext, R> {
    /**
     * 로깅과 추적에 사용되는 이 스텝의 고유 이름.
     */
    val name: String

    /**
     * 스텝의 비즈니스 로직을 실행합니다.
     *
     * @param context 공유 데이터가 포함된 saga 컨텍스트
     * @return 스텝 실행 결과
     * @throws Exception 스텝이 실패할 경우
     */
    suspend fun execute(context: T): R

    /**
     * 스텝의 변경사항을 보상(롤백)합니다.
     *
     * 이후 스텝이 실패하고 saga를 롤백해야 할 때 호출됩니다.
     * 보상은 execute()에서 수행된 변경사항을 취소해야 합니다.
     *
     * @param context 공유 데이터가 포함된 saga 컨텍스트
     * @param result execute() 호출의 결과 (가능한 경우)
     */
    suspend fun compensate(
        context: T,
        result: R?,
    )

    /**
     * 이 스텝이 실패 시 재시도되어야 하는지 여부.
     * 기본값은 false - 재시도를 활성화하려면 오버라이드하세요.
     */
    val retryable: Boolean get() = false

    /**
     * 최대 재시도 횟수.
     * retryable이 true인 경우에만 사용됩니다.
     */
    val maxRetries: Int get() = 3

    /**
     * 재시도 시도 간 기본 지연 시간(밀리초).
     * 지수 백오프 계산의 기준으로 사용됩니다.
     */
    val retryDelayMs: Long get() = 1000

    /**
     * 재시도 시도 간 최대 지연 시간(밀리초).
     * 과도한 대기 시간을 방지하기 위해 지수 백오프를 제한합니다.
     */
    val maxRetryDelayMs: Long get() = 30000

    /**
     * 이 스텝 실행의 타임아웃(밀리초).
     * 0은 타임아웃 없음을 의미합니다(기본값).
     */
    val timeoutMs: Long get() = 0
}

/**
 * 람다를 사용한 간단한 saga 스텝 구현.
 *
 * 사용법:
 * ```kotlin
 * val step = SimpleSagaStep<OrderContext, OrderId>(
 *     name = "createOrder",
 *     executeAction = { ctx -> orderService.createOrder(ctx.items) },
 *     compensateAction = { ctx, orderId -> orderId?.let { orderService.cancelOrder(it) } }
 * )
 * ```
 */
class SimpleSagaStep<T : SagaContext, R>(
    override val name: String,
    private val executeAction: suspend (T) -> R,
    private val compensateAction: suspend (T, R?) -> Unit,
    override val retryable: Boolean = false,
    override val maxRetries: Int = 3,
    override val retryDelayMs: Long = 1000,
    override val maxRetryDelayMs: Long = 30000,
    override val timeoutMs: Long = 0,
) : SagaStep<T, R> {
    override suspend fun execute(context: T): R = executeAction(context)

    override suspend fun compensate(
        context: T,
        result: R?,
    ) = compensateAction(context, result)
}

/**
 * 결과를 생성하지 않는 Saga 스텝.
 */
abstract class VoidSagaStep<T : SagaContext> : SagaStep<T, Unit> {
    override suspend fun compensate(
        context: T,
        result: Unit?,
    ) {
        compensate(context)
    }

    /**
     * 결과 없이 보상합니다.
     */
    abstract suspend fun compensate(context: T)
}
