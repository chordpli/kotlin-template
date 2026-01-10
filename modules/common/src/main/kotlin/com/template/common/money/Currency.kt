package com.template.common.money

/**
 * ISO 4217 표준을 따르는 지원 통화.
 *
 * 각 통화는 다음을 정의합니다:
 * - code: ISO 4217 통화 코드
 * - symbol: 표시 기호
 * - decimalPlaces: 소수점 자릿수 (KRW/JPY는 0, USD/EUR는 2)
 *
 * 사용 예시:
 * ```kotlin
 * val krw = Currency.KRW
 * val usd = Currency.USD
 * println(krw.format(10000)) // "10,000원"
 * ```
 */
enum class Currency(
    val code: String,
    val symbol: String,
    val decimalPlaces: Int,
) {
    /** 대한민국 원 - 소수점 없음 */
    KRW("KRW", "원", 0),

    /** 미국 달러 - 소수점 2자리 */
    USD("USD", "$", 2),

    /** 유로 - 소수점 2자리 */
    EUR("EUR", "€", 2),

    /** 일본 엔 - 소수점 없음 */
    JPY("JPY", "¥", 0),
    ;

    companion object {
        /** 시스템 기본 통화 */
        val DEFAULT: Currency = KRW

        /**
         * ISO 4217 코드로 통화를 검색합니다.
         * @throws IllegalArgumentException 지원되지 않는 코드인 경우
         */
        fun fromCode(code: String): Currency =
            entries.find { it.code.equals(code, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unsupported currency code: $code")

        /**
         * ISO 4217 코드로 통화를 검색하며, 찾지 못하면 null을 반환합니다.
         */
        fun fromCodeOrNull(code: String): Currency? = entries.find { it.code.equals(code, ignoreCase = true) }
    }
}
