package org.finanzaspersonales.core.model

/**
 * Redondeo bancario exacto (Half-Even) sobre enteros sin punto flotante.
 * Compara `r` contra `d - r` para evitar desbordamientos en `2 * r`.
 */
object RoundingHalfEven {
    fun divide(n: Long, d: Long): Long {
        require(d > 0L) { "Divisor must be strictly positive" }
        require(n >= 0L) { "Dividend must be non-negative" }
        val q = n / d
        val r = n % d
        val diff = d - r
        return when {
            r < diff -> q
            r > diff -> q + 1L
            else -> if (q % 2L == 0L) q else q + 1L
        }
    }
}
