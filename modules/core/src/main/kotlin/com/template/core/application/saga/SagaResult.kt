package com.template.core.application.saga

import java.time.Duration
import java.time.Instant

/**
 * Saga 실행 결과.
 *
 * @param T saga 컨텍스트 타입
 */
sealed class SagaResult<T : SagaContext> {
    /**
     * 실행 중 축적된 데이터가 포함된 saga 컨텍스트.
     */
    abstract val context: T

    /**
     * saga가 완료된 시각.
     */
    abstract val completedAt: Instant

    /**
     * saga 실행에 소요된 시간.
     */
    val duration: Duration
        get() = Duration.between(context.startedAt, completedAt)

    /**
     * saga가 성공적으로 완료됨.
     *
     * @param context 최종 saga 컨텍스트
     * @param completedAt saga가 완료된 시각
     * @param stepsExecuted 실행된 스텝 수
     */
    data class Success<T : SagaContext>(
        override val context: T,
        override val completedAt: Instant = Instant.now(),
        val stepsExecuted: Int,
    ) : SagaResult<T>()

    /**
     * saga가 실패하고 보상됨.
     *
     * @param context 실패 시점의 saga 컨텍스트
     * @param completedAt 보상이 완료된 시각
     * @param failedStep 실패한 스텝
     * @param error 실패를 유발한 에러
     * @param compensatedSteps 성공적으로 보상된 스텝들
     * @param compensationErrors 보상 중 발생한 에러들
     */
    data class Failed<T : SagaContext>(
        override val context: T,
        override val completedAt: Instant = Instant.now(),
        val failedStep: String,
        val error: Throwable,
        val compensatedSteps: List<String>,
        val compensationErrors: Map<String, Throwable> = emptyMap(),
    ) : SagaResult<T>() {
        /**
         * 모든 보상이 성공했는지 여부.
         */
        val fullyCompensated: Boolean
            get() = compensationErrors.isEmpty()
    }

    /**
     * saga가 보상 중 실패함.
     *
     * 시스템이 불일치 상태에 있을 수 있는 치명적인 상태입니다.
     *
     * @param context saga 컨텍스트
     * @param completedAt saga가 종료된 시각
     * @param originalError 보상을 시작하게 한 에러
     * @param compensationErrors 보상 중 발생한 에러들
     * @param partiallyCompensatedSteps 부분적으로 보상된 스텝들
     */
    data class CompensationFailed<T : SagaContext>(
        override val context: T,
        override val completedAt: Instant = Instant.now(),
        val originalError: Throwable,
        val compensationErrors: Map<String, Throwable>,
        val partiallyCompensatedSteps: List<String>,
    ) : SagaResult<T>()

    /**
     * saga가 성공했는지 확인합니다.
     */
    val isSuccess: Boolean
        get() = this is Success

    /**
     * saga가 실패했는지 확인합니다.
     */
    val isFailure: Boolean
        get() = this is Failed || this is CompensationFailed

    /**
     * saga가 실패한 경우 에러를 반환합니다.
     */
    val errorOrNull: Throwable?
        get() =
            when (this) {
                is Success -> null
                is Failed -> error
                is CompensationFailed -> originalError
            }

    /**
     * 성공 시 결과를 매핑합니다.
     */
    inline fun <R> fold(
        onSuccess: (Success<T>) -> R,
        onFailure: (SagaResult<T>) -> R,
    ): R =
        when (this) {
            is Success -> onSuccess(this)
            else -> onFailure(this)
        }
}
