package com.template.common.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * 정밀한 금액 계산을 위한 Money 값 객체.
 *
 * proposal.md 기본 규칙(2.2 데이터 타입 표준)을 따릅니다:
 * - 정밀도를 위해 BigDecimal 사용 (부동소수점 오류 방지)
 * - KRW를 기본값으로 하는 통화 지원
 * - 불변(immutable) 및 스레드 안전(thread-safe)
 *
 * 주요 설계 결정:
 * - private 생성자로 팩토리 메서드 사용 강제
 * - 모든 산술 연산은 새로운 Money 인스턴스 반환
 * - 통화 불일치 시 예외 발생 (암묵적 변환 없음)
 * - 통화 소수점 자릿수에 따른 적절한 반올림
 *
 * 사용 예시:
 * ```kotlin
 * val price = Money.of(10000)                    // 10,000 KRW
 * val usdPrice = Money.of(99.99, Currency.USD)   // $99.99
 *
 * val total = price + Money.of(5000)             // 15,000 KRW
 * val discounted = price * 0.9                   // 9,000 KRW
 *
 * println(price.format())                        // "10,000원"
 * ```
 *
 * @see Currency 지원되는 통화 목록
 */
data class Money private constructor(
    val amount: BigDecimal,
    val currency: Currency,
) : Comparable<Money> {
    init {
        require(amount.scale() <= currency.decimalPlaces) {
            "Amount scale (${amount.scale()}) exceeds currency decimal places (${currency.decimalPlaces})"
        }
    }

    // ========== 산술 연산 ==========

    /**
     * 두 Money 값을 더합니다.
     * @throws IllegalArgumentException 통화가 일치하지 않는 경우
     */
    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(amount.add(other.amount), currency)
    }

    /**
     * 두 Money 값을 뺍니다.
     * @throws IllegalArgumentException 통화가 일치하지 않는 경우
     */
    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(amount.subtract(other.amount), currency)
    }

    /**
     * Money에 계수를 곱합니다.
     */
    operator fun times(multiplier: Number): Money {
        val result = amount.multiply(BigDecimal(multiplier.toString()))
        return Money(result.setScale(currency.decimalPlaces, ROUNDING_MODE), currency)
    }

    /**
     * Money를 제수로 나눕니다.
     * @throws ArithmeticException 제수가 0인 경우
     */
    operator fun div(divisor: Number): Money {
        require(divisor.toDouble() != 0.0) { "Cannot divide by zero" }
        val result = amount.divide(BigDecimal(divisor.toString()), currency.decimalPlaces, ROUNDING_MODE)
        return Money(result, currency)
    }

    /**
     * 금액의 부호를 반전합니다.
     */
    operator fun unaryMinus(): Money = Money(amount.negate(), currency)

    // ========== 비교 연산 ==========

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return amount.compareTo(other.amount)
    }

    fun isZero(): Boolean = amount.compareTo(BigDecimal.ZERO) == 0

    fun isPositive(): Boolean = amount > BigDecimal.ZERO

    fun isNegative(): Boolean = amount < BigDecimal.ZERO

    fun isGreaterThan(other: Money): Boolean = this > other

    fun isLessThan(other: Money): Boolean = this < other

    fun isGreaterThanOrEqual(other: Money): Boolean = this >= other

    fun isLessThanOrEqual(other: Money): Boolean = this <= other

    // ========== 유틸리티 메서드 ==========

    /**
     * 절대값을 반환합니다.
     */
    fun abs(): Money = Money(amount.abs(), currency)

    /**
     * this와 other 중 최소값을 반환합니다.
     */
    fun min(other: Money): Money {
        requireSameCurrency(other)
        return if (this <= other) this else other
    }

    /**
     * this와 other 중 최대값을 반환합니다.
     */
    fun max(other: Money): Money {
        requireSameCurrency(other)
        return if (this >= other) this else other
    }

    /**
     * 주어진 환율로 다른 통화로 변환합니다.
     * @param targetCurrency 대상 통화
     * @param exchangeRate 환율 (현재 통화 1단위 = exchangeRate 단위의 대상 통화)
     */
    fun convertTo(
        targetCurrency: Currency,
        exchangeRate: BigDecimal,
    ): Money {
        val converted =
            amount
                .multiply(exchangeRate)
                .setScale(targetCurrency.decimalPlaces, ROUNDING_MODE)
        return Money(converted, targetCurrency)
    }

    // ========== 포맷팅 ==========

    /**
     * 로케일 인식 숫자 포맷팅으로 금액을 포맷합니다.
     * @param locale 숫자 포맷팅을 위한 로케일 (기본값: KRW는 KOREA, 그 외는 US)
     * @param includeSymbol 통화 기호 포함 여부
     */
    fun format(
        locale: Locale = if (currency == Currency.KRW) Locale.KOREA else Locale.US,
        includeSymbol: Boolean = true,
    ): String {
        val decimals = currency.decimalPlaces
        val formatter =
            NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = decimals
                maximumFractionDigits = decimals
            }
        val formattedAmount = formatter.format(amount)
        return if (includeSymbol) {
            when (currency) {
                Currency.KRW, Currency.JPY -> "$formattedAmount${currency.symbol}"
                else -> "${currency.symbol}$formattedAmount"
            }
        } else {
            formattedAmount
        }
    }

    /**
     * 금액을 Long으로 반환합니다 (KRW처럼 소수점이 없는 통화용).
     * @throws ArithmeticException 금액에 소수부가 있는 경우
     */
    fun toLong(): Long = amount.longValueExact()

    /**
     * 금액을 Long으로 반환하며, 필요시 반올림합니다.
     */
    fun toLongRounded(): Long = amount.setScale(0, ROUNDING_MODE).toLong()

    override fun toString(): String = "${currency.code} $amount"

    // ========== Private 헬퍼 ==========

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) {
            "Currency mismatch: ${currency.code} vs ${other.currency.code}. " +
                "Use convertTo() for currency conversion."
        }
    }

    companion object {
        /** 기본 반올림 모드: HALF_UP (표준 은행 반올림) */
        private val ROUNDING_MODE = RoundingMode.HALF_UP

        /** 기본 통화의 0 금액 */
        val ZERO: Money = Money(BigDecimal.ZERO, Currency.DEFAULT)

        // ========== 팩토리 메서드 ==========

        /**
         * Long 값으로 Money를 생성합니다 (소수점이 없는 통화용).
         * @param amount 최소 단위 금액 (예: 10,000 KRW의 경우 10000)
         * @param currency 통화 (기본값: KRW)
         */
        fun of(
            amount: Long,
            currency: Currency = Currency.DEFAULT,
        ): Money = Money(BigDecimal.valueOf(amount).setScale(currency.decimalPlaces), currency)

        /**
         * Int 값으로 Money를 생성합니다.
         */
        fun of(
            amount: Int,
            currency: Currency = Currency.DEFAULT,
        ): Money = of(amount.toLong(), currency)

        /**
         * Double 값으로 Money를 생성합니다.
         * @param amount 금액 (예: $99.99의 경우 99.99)
         * @param currency 통화 (기본값: KRW)
         */
        fun of(
            amount: Double,
            currency: Currency = Currency.DEFAULT,
        ): Money = Money(BigDecimal.valueOf(amount).setScale(currency.decimalPlaces, ROUNDING_MODE), currency)

        /**
         * String 값으로 Money를 생성합니다 (가장 정밀함).
         * @param amount 문자열 금액 (예: "99.99")
         * @param currency 통화 (기본값: KRW)
         */
        fun of(
            amount: String,
            currency: Currency = Currency.DEFAULT,
        ): Money = Money(BigDecimal(amount).setScale(currency.decimalPlaces, ROUNDING_MODE), currency)

        /**
         * BigDecimal 값으로 Money를 생성합니다.
         */
        fun of(
            amount: BigDecimal,
            currency: Currency = Currency.DEFAULT,
        ): Money = Money(amount.setScale(currency.decimalPlaces, ROUNDING_MODE), currency)

        /**
         * 대한민국 원화로 Money를 생성합니다.
         */
        fun krw(amount: Long): Money = of(amount, Currency.KRW)

        /**
         * 미국 달러로 Money를 생성합니다.
         */
        fun usd(amount: Double): Money = of(amount, Currency.USD)

        /**
         * 유로로 Money를 생성합니다.
         */
        fun eur(amount: Double): Money = of(amount, Currency.EUR)

        /**
         * Money 컬렉션의 합계를 계산합니다.
         * @throws IllegalArgumentException 컬렉션이 비어있거나 통화가 일치하지 않는 경우
         */
        fun sum(monies: Collection<Money>): Money {
            require(monies.isNotEmpty()) { "Cannot sum empty collection" }
            return monies.reduce { acc, money -> acc + money }
        }

        /**
         * 지정된 통화의 0 금액 Money를 생성합니다.
         */
        fun zero(currency: Currency = Currency.DEFAULT): Money =
            Money(BigDecimal.ZERO.setScale(currency.decimalPlaces), currency)
    }
}
