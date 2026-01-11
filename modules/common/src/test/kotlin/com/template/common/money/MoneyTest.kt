package com.template.common.money

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal

@DisplayName("Money Value Object")
class MoneyTest {
    @Nested
    @DisplayName("Factory Methods")
    inner class FactoryMethods {
        @Test
        fun `should create KRW money from Long`() {
            val money = Money.of(10000)

            assertEquals(BigDecimal("10000"), money.amount)
            assertEquals(Currency.KRW, money.currency)
        }

        @Test
        fun `should create USD money from Double`() {
            val money = Money.of(99.99, Currency.USD)

            assertEquals(BigDecimal("99.99"), money.amount)
            assertEquals(Currency.USD, money.currency)
        }

        @Test
        fun `should create money from String for precision`() {
            val money = Money.of("123.45", Currency.USD)

            assertEquals(BigDecimal("123.45"), money.amount)
        }

        @Test
        fun `should create zero money`() {
            val zero = Money.zero()

            assertTrue(zero.isZero())
            assertEquals(Currency.KRW, zero.currency)
        }

        @Test
        fun `should create money using currency-specific factories`() {
            val krw = Money.krw(10000)
            val usd = Money.usd(99.99)
            val eur = Money.eur(49.99)

            assertEquals(Currency.KRW, krw.currency)
            assertEquals(Currency.USD, usd.currency)
            assertEquals(Currency.EUR, eur.currency)
        }

        @Test
        fun `should round to currency decimal places`() {
            val money = Money.of(99.999, Currency.USD)

            assertEquals(BigDecimal("100.00"), money.amount)
        }
    }

    @Nested
    @DisplayName("Arithmetic Operations")
    inner class ArithmeticOperations {
        @Test
        fun `should add two money values of same currency`() {
            val a = Money.krw(10000)
            val b = Money.krw(5000)

            val result = a + b

            assertEquals(Money.krw(15000), result)
        }

        @Test
        fun `should subtract two money values of same currency`() {
            val a = Money.krw(10000)
            val b = Money.krw(3000)

            val result = a - b

            assertEquals(Money.krw(7000), result)
        }

        @Test
        fun `should throw exception when adding different currencies`() {
            val krw = Money.krw(10000)
            val usd = Money.usd(100.0)

            assertThrows(IllegalArgumentException::class.java) {
                krw + usd
            }
        }

        @Test
        fun `should multiply money by factor`() {
            val money = Money.krw(10000)

            val result = money * 1.5

            assertEquals(Money.krw(15000), result)
        }

        @Test
        fun `should divide money by divisor`() {
            val money = Money.krw(10000)

            val result = money / 4

            assertEquals(Money.krw(2500), result)
        }

        @Test
        fun `should throw exception when dividing by zero`() {
            val money = Money.krw(10000)

            assertThrows(IllegalArgumentException::class.java) {
                money / 0
            }
        }

        @Test
        fun `should negate money value`() {
            val money = Money.krw(10000)

            val result = -money

            assertEquals(Money.krw(-10000), result)
        }

        @Test
        fun `should calculate percentage discount correctly`() {
            val original = Money.krw(10000)
            val discountRate = 0.1 // 10% discount

            val discounted = original * (1 - discountRate)

            assertEquals(Money.krw(9000), discounted)
        }
    }

    @Nested
    @DisplayName("Comparison Operations")
    inner class ComparisonOperations {
        @Test
        fun `should compare money values correctly`() {
            val a = Money.krw(10000)
            val b = Money.krw(5000)
            val c = Money.krw(10000)

            assertTrue(a > b)
            assertTrue(b < a)
            assertTrue(a >= c)
            assertTrue(a <= c)
            assertEquals(0, a.compareTo(c))
        }

        @Test
        fun `should throw exception when comparing different currencies`() {
            val krw = Money.krw(10000)
            val usd = Money.usd(100.0)

            assertThrows(IllegalArgumentException::class.java) {
                krw.compareTo(usd)
            }
        }

        @Test
        fun `should check if money is zero, positive, or negative`() {
            val zero = Money.zero()
            val positive = Money.krw(100)
            val negative = Money.krw(-100)

            assertTrue(zero.isZero())
            assertFalse(positive.isZero())

            assertTrue(positive.isPositive())
            assertFalse(negative.isPositive())

            assertTrue(negative.isNegative())
            assertFalse(positive.isNegative())
        }
    }

    @Nested
    @DisplayName("Utility Methods")
    inner class UtilityMethods {
        @Test
        fun `should return absolute value`() {
            val negative = Money.krw(-10000)

            val result = negative.abs()

            assertEquals(Money.krw(10000), result)
        }

        @Test
        fun `should return min and max`() {
            val a = Money.krw(10000)
            val b = Money.krw(5000)

            assertEquals(b, a.min(b))
            assertEquals(a, a.max(b))
        }

        @Test
        fun `should sum collection of money values`() {
            val values =
                listOf(
                    Money.krw(1000),
                    Money.krw(2000),
                    Money.krw(3000),
                )

            val total = Money.sum(values)

            assertEquals(Money.krw(6000), total)
        }

        @Test
        fun `should throw exception when summing empty collection`() {
            assertThrows(IllegalArgumentException::class.java) {
                Money.sum(emptyList())
            }
        }

        @Test
        fun `should convert to long for KRW`() {
            val money = Money.krw(10000)

            assertEquals(10000L, money.toLong())
        }
    }

    @Nested
    @DisplayName("Currency Conversion")
    inner class CurrencyConversion {
        @Test
        fun `should convert between currencies`() {
            val krw = Money.krw(1000)
            val exchangeRate = BigDecimal("0.00075") // 1 KRW = 0.00075 USD

            val usd = krw.convertTo(Currency.USD, exchangeRate)

            assertEquals(Currency.USD, usd.currency)
            assertEquals(BigDecimal("0.75"), usd.amount)
        }
    }

    @Nested
    @DisplayName("Formatting")
    inner class Formatting {
        @Test
        fun `should format KRW correctly`() {
            val money = Money.krw(10000)

            val formatted = money.format()

            assertTrue(formatted.contains("10,000") || formatted.contains("10000"))
            assertTrue(formatted.endsWith("원"))
        }

        @Test
        fun `should format USD correctly`() {
            val money = Money.usd(99.99)

            val formatted = money.format()

            assertTrue(formatted.startsWith("$"))
            assertTrue(formatted.contains("99.99"))
        }

        @Test
        fun `should format without symbol`() {
            val money = Money.krw(10000)

            val formatted = money.format(includeSymbol = false)

            assertFalse(formatted.contains("원"))
        }

        @Test
        fun `should return correct string representation`() {
            val money = Money.krw(10000)

            assertEquals("KRW 10000", money.toString())
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    inner class EdgeCases {
        @Test
        fun `should handle very large amounts`() {
            val large = Money.krw(Long.MAX_VALUE / 2)

            assertTrue(large.isPositive())
        }

        @Test
        fun `should handle very small USD amounts`() {
            val small = Money.of("0.01", Currency.USD)

            assertEquals(BigDecimal("0.01"), small.amount)
        }

        @Test
        fun `should handle negative amounts`() {
            val refund = Money.krw(-5000)

            assertTrue(refund.isNegative())
            assertEquals(-5000L, refund.toLong())
        }
    }
}
