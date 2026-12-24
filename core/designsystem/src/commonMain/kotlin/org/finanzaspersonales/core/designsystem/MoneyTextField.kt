package org.finanzaspersonales.core.designsystem

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

/**
 * Campo de texto monetario que filtra la entrada para garantizar parseo decimal exacto sin Double/Float.
 */
@Composable
fun MoneyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    currencySymbol: String,
    minorUnitExponent: Int,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = sanitizeMoneyInput(raw, minorUnitExponent)
            if (sanitized != null) {
                onValueChange(sanitized)
            }
        },
        label = { Text(label) },
        prefix = { Text("$currencySymbol ") },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (minorUnitExponent == 0) KeyboardType.Number else KeyboardType.Decimal,
        ),
        modifier = modifier,
    )
}

internal fun sanitizeMoneyInput(raw: String, minorUnitExponent: Int): String? {
    if (raw.isEmpty()) return ""
    if (minorUnitExponent == 0) {
        return if (raw.all { it.isDigit() }) raw else null
    }
    var dotCount = 0
    val parts = raw.split('.')
    if (parts.size > 2) return null
    for (ch in raw) {
        if (ch == '.') {
            dotCount++
        } else if (!ch.isDigit()) {
            return null
        }
    }
    if (dotCount > 1) return null
    if (parts.size == 2 && parts[1].length > minorUnitExponent) return null
    return raw
}
