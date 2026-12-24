package org.finanzaspersonales.core.model

sealed interface MoneyResult {
    data class Ok(val value: Money) : MoneyResult
    data object CurrencyMismatch : MoneyResult
    data object Overflow : MoneyResult
}

/**
 * Value Object monetario inmutable en unidades menores (Long), sin punto flotante.
 */
data class Money(
    val minor: Long,
    val currency: CurrencyCode,
) : Comparable<Money> {

    init {
        require(minor >= 0L) { "Money minor amount must be non-negative" }
        require(minor <= MAX_MINOR) { "Money minor amount exceeds MAX_MINOR" }
    }

    fun checkedAdd(other: Money): MoneyResult {
        if (currency != other.currency) return MoneyResult.CurrencyMismatch
        val sum = minor + other.minor
        if (sum < 0L || sum > MAX_MINOR) return MoneyResult.Overflow
        return MoneyResult.Ok(Money(sum, currency))
    }

    fun checkedSubtract(other: Money): MoneyResult {
        if (currency != other.currency) return MoneyResult.CurrencyMismatch
        val diff = minor - other.minor
        if (diff < 0L) return MoneyResult.Overflow
        return MoneyResult.Ok(Money(diff, currency))
    }

    fun checkedMultiply(factor: Long): MoneyResult {
        if (factor < 0L) return MoneyResult.Overflow
        if (factor == 0L || minor == 0L) return MoneyResult.Ok(Money(0L, currency))
        if (minor > MAX_MINOR / factor) return MoneyResult.Overflow
        return MoneyResult.Ok(Money(minor * factor, currency))
    }

    override fun compareTo(other: Money): Int {
        require(currency == other.currency) { "Cannot compare different currencies: $currency vs ${other.currency}" }
        return minor.compareTo(other.minor)
    }

    fun formatDecimal(): String {
        val exp = currency.minorUnitExponent
        if (exp == 0) return minor.toString()
        val divisor = pow10(exp)
        val integerPart = minor / divisor
        val fractionPart = (minor % divisor).toString().padStart(exp, '0')
        return "$integerPart.$fractionPart"
    }

    fun formatWithSymbol(): String = "${currency.symbol} ${formatDecimal()}"

    companion object {
        const val MAX_MINOR: Long = 100_000_000_000_000L

        fun zero(currency: CurrencyCode): Money = Money(0L, currency)

        fun of(minor: Long, currency: CurrencyCode): MoneyResult {
            if (minor < 0L || minor > MAX_MINOR) return MoneyResult.Overflow
            return MoneyResult.Ok(Money(minor, currency))
        }

        /**
         * Parsea texto decimal a [Money] usando exclusivamente aritmética de cadenas y enteros.
         */
        fun parse(text: String, currency: CurrencyCode): Money? {
            val cleaned = text.trim()
            if (cleaned.isEmpty()) return null
            if (cleaned.startsWith("-")) return null
            val parts = cleaned.split('.')
            if (parts.size > 2) return null

            val exp = currency.minorUnitExponent
            val intStr = parts[0].ifEmpty { "0" }
            if (!intStr.all { it.isDigit() }) return null

            val fracStr = if (parts.size == 2) parts[1] else ""
            if (!fracStr.all { it.isDigit() }) return null
            if (exp == 0 && fracStr.isNotEmpty()) return null
            if (fracStr.length > exp) return null

            val intVal = intStr.toLongOrNull() ?: return null
            val paddedFrac = fracStr.padEnd(exp, '0')
            val fracVal = if (paddedFrac.isEmpty()) 0L else (paddedFrac.toLongOrNull() ?: return null)

            val scale = pow10(exp)
            if (intVal > MAX_MINOR / scale) return null
            val total = intVal * scale + fracVal
            if (total < 0L || total > MAX_MINOR) return null
            return Money(total, currency)
        }

        private fun pow10(exp: Int): Long = when (exp) {
            0 -> 1L
            1 -> 10L
            2 -> 100L
            3 -> 1000L
            else -> error("Unsupported exponent: $exp")
        }
    }
}
