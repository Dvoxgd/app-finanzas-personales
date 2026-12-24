package org.finanzaspersonales.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CycleFrequencyTest {

    @Test
    fun `monthly cutoff config accepts 1 to 31 without day2`() {
        val config = CutoffConfig(CycleFrequency.MONTHLY, day1 = 24)
        assertEquals(24, config.day1)
        assertFailsWith<IllegalArgumentException> {
            CutoffConfig(CycleFrequency.MONTHLY, day1 = 32)
        }
        assertFailsWith<IllegalArgumentException> {
            CutoffConfig(CycleFrequency.MONTHLY, day1 = 15, day2 = 30)
        }
    }

    @Test
    fun `semimonthly cutoff config accepts 13 and 24 and rejects invalid bounds`() {
        val config = CutoffConfig(CycleFrequency.SEMIMONTHLY, day1 = 13, day2 = 24)
        assertEquals(13, config.day1)
        assertEquals(24, config.day2)

        assertFailsWith<IllegalArgumentException> {
            CutoffConfig(CycleFrequency.SEMIMONTHLY, day1 = 28, day2 = 30)
        }
        assertFailsWith<IllegalArgumentException> {
            CutoffConfig(CycleFrequency.SEMIMONTHLY, day1 = 15, day2 = 15)
        }
        assertFailsWith<IllegalArgumentException> {
            CutoffConfig(CycleFrequency.SEMIMONTHLY, day1 = 20, day2 = 10)
        }
    }
}
