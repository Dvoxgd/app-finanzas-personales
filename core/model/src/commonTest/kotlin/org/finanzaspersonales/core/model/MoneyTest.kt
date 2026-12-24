package org.finanzaspersonales.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoneyTest {

    @Test
    fun `checkedAdd and checkedSubtract with matching currency succeed`() {
        val a = Money(80_050L, CurrencyCode.PEN)
        val b = Money(19_950L, CurrencyCode.PEN)

        val sum = a.checkedAdd(b)
        assertEquals(MoneyResult.Ok(Money(100_000L, CurrencyCode.PEN)), sum)

        val diff = a.checkedSubtract(b)
        assertEquals(MoneyResult.Ok(Money(60_100L, CurrencyCode.PEN)), diff)
    }

    @Test
    fun `operations with different currencies return CurrencyMismatch`() {
        val pen = Money(1000L, CurrencyCode.PEN)
        val usd = Money(1000L, CurrencyCode.USD)

        assertEquals(MoneyResult.CurrencyMismatch, pen.checkedAdd(usd))
        assertEquals(MoneyResult.CurrencyMismatch, pen.checkedSubtract(usd))
    }

    @Test
    fun `overflow above MAX_MINOR returns Overflow`() {
        val nearMax = Money(Money.MAX_MINOR, CurrencyCode.PEN)
        val one = Money(1L, CurrencyCode.PEN)

        assertEquals(MoneyResult.Overflow, nearMax.checkedAdd(one))
        assertEquals(MoneyResult.Overflow, nearMax.checkedMultiply(2L))
        assertEquals(MoneyResult.Overflow, Money.of(Money.MAX_MINOR + 1L, CurrencyCode.PEN))
    }

    @Test
    fun `parse and format respect currency minorUnitExponent without floating point`() {
        val pen = Money.parse("800.50", CurrencyCode.PEN)
        assertEquals(Money(80_050L, CurrencyCode.PEN), pen)
        assertEquals("800.50", pen?.formatDecimal())
        assertEquals("S/. 800.50", pen?.formatWithSymbol())

        val jpy = Money.parse("1500", CurrencyCode.JPY)
        assertEquals(Money(1500L, CurrencyCode.JPY), jpy)
        assertEquals("1500", jpy?.formatDecimal())
        assertNull(Money.parse("1500.5", CurrencyCode.JPY))

        val kwd = Money.parse("12.345", CurrencyCode.KWD)
        assertEquals(Money(12_345L, CurrencyCode.KWD), kwd)
        assertEquals("12.345", kwd?.formatDecimal())
        assertNull(Money.parse("12.3456", CurrencyCode.KWD))
    }

    @Test
    fun `property - addition commutativity and subtraction inverse hold across range`() {
        val samples = listOf(0L, 1L, 99L, 100L, 80_050L, 1_000_000L, 50_000_000_000_000L)
        for (x in samples) {
            for (y in samples) {
                val mx = Money(x, CurrencyCode.PEN)
                val my = Money(y, CurrencyCode.PEN)
                val r1 = mx.checkedAdd(my)
                val r2 = my.checkedAdd(mx)
                assertEquals(r1, r2)
                if (r1 is MoneyResult.Ok) {
                    assertTrue(r1.value.minor <= Money.MAX_MINOR)
                    assertEquals(MoneyResult.Ok(mx), r1.value.checkedSubtract(my))
                }
            }
        }
    }
}
