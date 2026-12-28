package org.finanzaspersonales.features.cycle.domain.service

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.features.cycle.domain.model.CycleDateBounds

/**
 * Calculador puro de fechas de corte para ciclos MONTHLY y SEMIMONTHLY.
 */
object CutoffCalculator {

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Month): Int = when (month) {
        Month.JANUARY, Month.MARCH, Month.MAY, Month.JULY,
        Month.AUGUST, Month.OCTOBER, Month.DECEMBER -> 31
        Month.APRIL, Month.JUNE, Month.SEPTEMBER, Month.NOVEMBER -> 30
        Month.FEBRUARY -> if (isLeapYear(year)) 29 else 28
        else -> error("Unsupported month: $month")
    }

    fun clampedDate(year: Int, month: Month, day: Int): LocalDate {
        val maxDay = daysInMonth(year, month)
        return LocalDate(year, month, minOf(day, maxDay))
    }

    /**
     * Calcula los límites del ciclo que contiene a [date] bajo la configuración [config].
     */
    fun cycleContaining(date: LocalDate, config: CutoffConfig): CycleDateBounds {
        return when (config.frequency) {
            CycleFrequency.MONTHLY -> monthlyCycleContaining(date, config.day1)
            CycleFrequency.SEMIMONTHLY -> semimonthlyCycleContaining(date, config.day1, requireNotNull(config.day2))
        }
    }

    /**
     * Calcula los límites del siguiente ciclo contiguo que inicia en [afterEndDate] + 1 día.
     */
    fun nextCycleBounds(afterEndDate: LocalDate, config: CutoffConfig): CycleDateBounds {
        val nextStart = afterEndDate.plus(1, DateTimeUnit.DAY)
        val nextCutoffStart = nextCutoffStrictlyAfter(nextStart, config)
        return CycleDateBounds(
            startDate = nextStart,
            endDate = nextCutoffStart.minus(1, DateTimeUnit.DAY),
        )
    }

    fun formatCycleName(bounds: CycleDateBounds): String {
        val monthShort = bounds.startDate.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        return "$monthShort ${bounds.startDate.year} (${bounds.startDate.dayOfMonth}–${bounds.endDate.dayOfMonth})"
    }

    private fun monthlyCycleContaining(date: LocalDate, cutoffDay: Int): CycleDateBounds {
        val thisMonthCutoff = clampedDate(date.year, date.month, cutoffDay)
        return if (date >= thisMonthCutoff) {
            val nextMonthDate = LocalDate(date.year, date.month, 1).plus(1, DateTimeUnit.MONTH)
            val nextCutoff = clampedDate(nextMonthDate.year, nextMonthDate.month, cutoffDay)
            CycleDateBounds(thisMonthCutoff, nextCutoff.minus(1, DateTimeUnit.DAY))
        } else {
            val prevMonthDate = LocalDate(date.year, date.month, 1).minus(1, DateTimeUnit.MONTH)
            val prevCutoff = clampedDate(prevMonthDate.year, prevMonthDate.month, cutoffDay)
            CycleDateBounds(prevCutoff, thisMonthCutoff.minus(1, DateTimeUnit.DAY))
        }
    }

    private fun semimonthlyCycleContaining(date: LocalDate, day1: Int, day2: Int): CycleDateBounds {
        val c1 = clampedDate(date.year, date.month, day1)
        val c2 = clampedDate(date.year, date.month, day2)
        return when {
            date >= c2 -> {
                val nextMonth = LocalDate(date.year, date.month, 1).plus(1, DateTimeUnit.MONTH)
                val nextC1 = clampedDate(nextMonth.year, nextMonth.month, day1)
                CycleDateBounds(c2, nextC1.minus(1, DateTimeUnit.DAY))
            }
            date >= c1 -> {
                CycleDateBounds(c1, c2.minus(1, DateTimeUnit.DAY))
            }
            else -> {
                val prevMonth = LocalDate(date.year, date.month, 1).minus(1, DateTimeUnit.MONTH)
                val prevC2 = clampedDate(prevMonth.year, prevMonth.month, day2)
                CycleDateBounds(prevC2, c1.minus(1, DateTimeUnit.DAY))
            }
        }
    }

    private fun nextCutoffStrictlyAfter(start: LocalDate, config: CutoffConfig): LocalDate {
        return when (config.frequency) {
            CycleFrequency.MONTHLY -> {
                val sameMonth = clampedDate(start.year, start.month, config.day1)
                if (sameMonth > start) {
                    sameMonth
                } else {
                    val nextMonth = LocalDate(start.year, start.month, 1).plus(1, DateTimeUnit.MONTH)
                    clampedDate(nextMonth.year, nextMonth.month, config.day1)
                }
            }
            CycleFrequency.SEMIMONTHLY -> {
                val day1 = config.day1
                val day2 = requireNotNull(config.day2)
                val c1 = clampedDate(start.year, start.month, day1)
                val c2 = clampedDate(start.year, start.month, day2)
                when {
                    c1 > start -> c1
                    c2 > start -> c2
                    else -> {
                        val nextMonth = LocalDate(start.year, start.month, 1).plus(1, DateTimeUnit.MONTH)
                        clampedDate(nextMonth.year, nextMonth.month, day1)
                    }
                }
            }
        }
    }
}
