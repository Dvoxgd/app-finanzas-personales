package org.finanzaspersonales.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundingHalfEvenTest {

    @Test
    fun `exact half-way ties round to nearest even integer`() {
        assertEquals(0L, RoundingHalfEven.divide(1L, 2L)) // 0.5 -> 0
        assertEquals(2L, RoundingHalfEven.divide(3L, 2L)) // 1.5 -> 2
        assertEquals(2L, RoundingHalfEven.divide(5L, 2L)) // 2.5 -> 2
        assertEquals(4L, RoundingHalfEven.divide(7L, 2L)) // 3.5 -> 4
        assertEquals(2L, RoundingHalfEven.divide(25L, 10L)) // 2.5 -> 2
        assertEquals(4L, RoundingHalfEven.divide(35L, 10L)) // 3.5 -> 4
    }

    @Test
    fun `property - divide is monotonic and handles large values without overflow`() {
        val divisor = 10_000L
        var previous = 0L
        for (n in 0L..500L) {
            val current = RoundingHalfEven.divide(n * 100L, divisor)
            assertTrue(current >= previous, "Monotonicity violated at n=$n")
            previous = current
        }

        val largeN = Money.MAX_MINOR * 10_000L
        assertEquals(Money.MAX_MINOR, RoundingHalfEven.divide(largeN, 10_000L))
    }
}
