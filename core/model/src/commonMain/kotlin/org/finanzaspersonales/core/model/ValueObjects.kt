package org.finanzaspersonales.core.model

import kotlin.jvm.JvmInline

/**
 * Puntos base enteros (10000 = 100.00%).
 */
@JvmInline
value class BasisPoints(val value: Int) : Comparable<BasisPoints> {
    init {
        require(value >= 0) { "BasisPoints must be non-negative" }
    }

    override fun compareTo(other: BasisPoints): Int = value.compareTo(other.value)

    companion object {
        const val MAX_PERCENTAGE: Int = 10_000
        const val MIN_ALERT_THRESHOLD: Int = 100
        const val DEFAULT_ALERT_THRESHOLD: Int = 8_500
    }
}

/**
 * Rango de fechas inclusivo en formato ISO-8601 (`YYYY-MM-DD`).
 */
data class DateRange(
    val startIso: String,
    val endIso: String,
) {
    init {
        require(startIso <= endIso) { "DateRange start ($startIso) must be <= end ($endIso)" }
    }

    operator fun contains(dateIso: String): Boolean = dateIso in startIso..endIso

    fun overlaps(other: DateRange): Boolean =
        startIso <= other.endIso && endIso >= other.startIso
}

enum class EntityStatus { ACTIVE, INACTIVE, DELETED }

enum class CycleState { OPEN, CLOSED }

enum class TransactionType { INCOME, EXPENSE }

enum class BudgetTargetType { FIXED_AMOUNT, PERCENTAGE }

enum class PaymentMethodType { CASH, DEBIT, CREDIT, TRANSFER, OTHER }

enum class CycleFrequency { MONTHLY, SEMIMONTHLY }

/**
 * Configuración validada de frecuencia y días de corte de ciclos.
 */
data class CutoffConfig(
    val frequency: CycleFrequency,
    val day1: Int,
    val day2: Int? = null,
) {
    init {
        when (frequency) {
            CycleFrequency.MONTHLY -> {
                require(day1 in 1..31) { "Monthly cutoff day must be in 1..31" }
                require(day2 == null) { "Monthly frequency must not specify day2" }
            }
            CycleFrequency.SEMIMONTHLY -> {
                require(day1 in 1..27) { "Semimonthly day1 must be in 1..27" }
                require(day2 != null && day2 > day1 && day2 <= 31) {
                    "Semimonthly day2 must be in (day1 + 1)..31"
                }
            }
        }
    }
}

@JvmInline value class CycleId(val value: String)
@JvmInline value class CategoryId(val value: String)
@JvmInline value class PaymentMethodId(val value: String)
@JvmInline value class TransactionId(val value: String)
@JvmInline value class BudgetId(val value: String)
