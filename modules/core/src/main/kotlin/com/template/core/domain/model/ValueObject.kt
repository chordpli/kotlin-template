package com.template.core.domain.model

/**
 * Value Object를 위한 마커 인터페이스.
 *
 * Value Object는 속성의 상태로만 구분되는 불변 객체입니다.
 * 개념적 정체성이 없습니다.
 *
 * Value Object:
 * - 불변(Immutable)
 * - 정체성이 없음 (동등성은 모든 속성을 기반으로 판단)
 * - 자유롭게 공유 가능
 * - 생성 시 불변식을 검증해야 함
 */
interface ValueObject

/**
 * 단일 값 래퍼(타입화된 원시 타입)를 위한 기본 클래스.
 *
 * 사용법:
 * ```kotlin
 * @JvmInline
 * value class Email(override val value: String) : SingleValueObject<String> {
 *     init {
 *         require(value.contains("@")) { "잘못된 이메일 형식입니다" }
 *     }
 * }
 * ```
 */
interface SingleValueObject<T> : ValueObject {
    val value: T
}
