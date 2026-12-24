package org.finanzaspersonales.core.model

/**
 * Códigos de moneda ISO-4217 soportados con su exponente decimal oficial y símbolo.
 */
enum class CurrencyCode(
    val isoCode: String,
    val minorUnitExponent: Int,
    val symbol: String,
) {
    PEN("PEN", 2, "S/."),
    USD("USD", 2, "$"),
    EUR("EUR", 2, "€"),
    JPY("JPY", 0, "¥"),
    KWD("KWD", 3, "KD");

    companion object {
        fun fromIsoCode(code: String): CurrencyCode? =
            entries.firstOrNull { it.isoCode == code.uppercase() }
    }
}
