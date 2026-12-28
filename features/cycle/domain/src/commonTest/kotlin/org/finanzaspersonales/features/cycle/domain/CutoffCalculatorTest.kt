package org.finanzaspersonales.features.cycle.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.features.cycle.domain.service.CutoffCalculator
import kotlin.test.Test
import kotlin.test.assertEquals

class CutoffCalculatorTest {

    @Test
    fun `monthly cutoff 31 clamps to Feb 28 in non-leap 2027 and Feb 29 in leap 2028`() {
        val config = CutoffConfig(CycleFrequency.MONTHLY, day1 = 31)

        val jan2027 = CutoffCalculator.cycleContaining(LocalDate(2027, 2, 10), config)
        assertEquals(LocalDate(2027, 1, 31), jan2027.startDate)
        assertEquals(LocalDate(2027, 2, 27), jan2027.endDate)

        val feb2027 = CutoffCalculator.nextCycleBounds(jan2027.endDate, config)
        assertEquals(LocalDate(2027, 2, 28), feb2027.startDate)
        assertEquals(LocalDate(2027, 3, 30), feb2027.endDate)

        val feb2028 = CutoffCalculator.cycleContaining(LocalDate(2028, 3, 15), config)
        assertEquals(LocalDate(2028, 2, 29), feb2028.startDate)
        assertEquals(LocalDate(2028, 3, 30), feb2028.endDate)
    }

    @Test
    fun `semimonthly 13 and 24 produces exact contiguous cycles across month boundary`() {
        val config = CutoffConfig(CycleFrequency.SEMIMONTHLY, day1 = 13, day2 = 24)

        val first = CutoffCalculator.cycleContaining(LocalDate(2026, 11, 18), config)
        assertEquals(LocalDate(2026, 11, 13), first.startDate)
        assertEquals(LocalDate(2026, 11, 23), first.endDate)

        val second = CutoffCalculator.nextCycleBounds(first.endDate, config)
        assertEquals(LocalDate(2026, 11, 24), second.startDate)
        assertEquals(LocalDate(2026, 12, 12), second.endDate)
    }

    @Test
    fun `property - all cutoff days 1 to 31 generate contiguous cycles without gaps or overlaps`() {
        for (day in 1..31) {
            val config = CutoffConfig(CycleFrequency.MONTHLY, day1 = day)
            var current = CutoffCalculator.cycleContaining(LocalDate(2027, 1, 15), config)
            repeat(24) {
                val next = CutoffCalculator.nextCycleBounds(current.endDate, config)
                assertEquals(current.endDate.plus(1, DateTimeUnit.DAY), next.startDate)
                current = next
            }
        }
    }
}
