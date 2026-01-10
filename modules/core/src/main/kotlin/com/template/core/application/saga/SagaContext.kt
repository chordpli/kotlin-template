package com.template.core.application.saga

import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Saga 컨텍스트의 기본 인터페이스.
 *
 * 컨텍스트는 saga의 모든 스텝 간에 공유되며,
 * 스텝들이 후속 스텝에 데이터를 전달할 수 있게 합니다.
 *
 * 구현체는 스텝들이 나중 스텝에서 사용할 결과를 저장할 수 있도록
 * 가변(mutable)이어야 합니다.
 */
interface SagaContext {
    /**
     * 이 saga 실행의 고유 식별자.
     */
    val sagaId: String

    /**
     * saga가 시작된 시각.
     */
    val startedAt: Instant

    /**
     * 스텝 간에 전달될 수 있는 추가 메타데이터.
     */
    val metadata: MutableMap<String, Any>

    /**
     * 컨텍스트에 값을 저장합니다.
     */
    fun <T : Any> put(
        key: String,
        value: T,
    )

    /**
     * 컨텍스트에서 값을 조회합니다.
     */
    fun <T : Any> get(
        key: String,
        type: Class<T>,
    ): T?

    /**
     * 컨텍스트에서 값을 조회하고, 찾지 못하면 예외를 던집니다.
     */
    fun <T : Any> require(
        key: String,
        type: Class<T>,
    ): T
}

/**
 * SagaContext의 기본 구현체.
 *
 * ConcurrentHashMap을 사용한 스레드 안전 구현.
 */
open class DefaultSagaContext(
    override val sagaId: String = UUID.randomUUID().toString(),
    override val startedAt: Instant = Instant.now(),
    override val metadata: MutableMap<String, Any> = ConcurrentHashMap(),
) : SagaContext {
    private val data = ConcurrentHashMap<String, Any>()

    override fun <T : Any> put(
        key: String,
        value: T,
    ) {
        data[key] = value
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(
        key: String,
        type: Class<T>,
    ): T? = data[key]?.let { type.cast(it) }

    override fun <T : Any> require(
        key: String,
        type: Class<T>,
    ): T =
        get(key, type)
            ?: throw IllegalStateException("Required value '$key' not found in saga context")
}

/**
 * 타입 지정 조회를 위한 확장 함수.
 */
inline fun <reified T : Any> SagaContext.get(key: String): T? = get(key, T::class.java)

/**
 * 필수 값의 타입 지정 조회를 위한 확장 함수.
 */
inline fun <reified T : Any> SagaContext.require(key: String): T = require(key, T::class.java)
