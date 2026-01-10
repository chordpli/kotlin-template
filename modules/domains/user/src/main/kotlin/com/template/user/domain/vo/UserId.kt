package com.template.user.domain.vo

import com.template.common.id.TsidGenerator
import com.template.common.id.toTsidString
import com.template.core.domain.model.SingleValueObject

/**
 * TSID(Time-Sorted ID)를 사용하는 사용자 식별자 값 객체.
 *
 * TSID의 특징:
 * - 타입 안전성: 서로 다른 엔티티 타입 간의 ID 혼동을 방지
 * - 시간순 정렬: ID가 생성 시간순으로 대략 정렬됨
 * - 컴팩트: 64비트 Long (문자열 형태로 13자)
 * - DB 친화적: UUID보다 우수한 인덱스 성능
 */
@JvmInline
value class UserId(
    override val value: Long,
) : SingleValueObject<Long> {
    init {
        require(value > 0) { "UserId must be positive" }
    }

    companion object {
        /**
         * TSID를 사용하여 새로운 UserId를 생성합니다.
         */
        fun generate(): UserId = UserId(TsidGenerator.generate())

        /**
         * Long 값으로부터 UserId를 생성합니다.
         */
        fun from(value: Long): UserId = UserId(value)

        /**
         * TSID 문자열 표현으로부터 UserId를 생성합니다.
         */
        fun fromString(value: String): UserId = UserId(TsidGenerator.fromString(value))
    }

    /**
     * TSID 문자열 표현을 반환합니다 (13자).
     */
    fun toTsidString(): String = value.toTsidString()

    override fun toString(): String = value.toString()
}
