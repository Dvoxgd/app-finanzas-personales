package org.finanzaspersonales.core.common

import org.finanzaspersonales.core.model.Money
import org.finanzaspersonales.core.model.MoneyResult

fun MoneyResult.toAppResult(): AppResult<Money, DomainError> = when (this) {
    is MoneyResult.Ok -> AppResult.Success(value)
    MoneyResult.CurrencyMismatch -> AppResult.Failure(DomainError.CurrencyMismatch)
    MoneyResult.Overflow -> AppResult.Failure(DomainError.MoneyOverflow)
}
