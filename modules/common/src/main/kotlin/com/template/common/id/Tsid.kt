package com.template.common.id

import io.hypersistence.tsid.TSID

/**
 * TSID (Time-Sorted ID) 생성기 및 유틸리티.
 *
 * TSID가 제공하는 기능:
 * - 시간 정렬: ID가 생성 시간 순으로 대략적으로 정렬됨
 * - 고유성: 분산 시스템에서 고유성이 보장됨
 * - 컴팩트: 64비트 Long (문자열 형태로 13자)
 * - DB 친화적: UUID보다 더 나은 인덱스 성능
 *
 * 형식: 42비트 타임스탬프 + 22비트 랜덤
 */
object TsidGenerator {
    private val factory: TSID.Factory =
        TSID.Factory
            .builder()
            .withNodeBits(10) // 최대 1024개의 노드 지원
            .build()

    /**
     * 새로운 TSID를 Long으로 생성합니다.
     */
    fun generate(): Long = factory.generate().toLong()

    /**
     * 새로운 TSID를 생성합니다.
     */
    fun generateTsid(): TSID = factory.generate()

    /**
     * Long을 TSID 문자열 표현으로 변환합니다.
     */
    fun toString(id: Long): String = TSID.from(id).toString()

    /**
     * TSID 문자열을 Long으로 파싱합니다.
     */
    fun fromString(tsidString: String): Long = TSID.from(tsidString).toLong()

    /**
     * TSID에서 타임스탬프(에포크 밀리초)를 추출합니다.
     */
    fun getTimestamp(id: Long): Long = TSID.from(id).instant.toEpochMilli()
}

/**
 * Long을 TSID 문자열로 변환하는 확장 함수.
 */
fun Long.toTsidString(): String = TsidGenerator.toString(this)

/**
 * TSID 문자열을 Long으로 파싱하는 확장 함수.
 */
fun String.parseTsid(): Long = TsidGenerator.fromString(this)
