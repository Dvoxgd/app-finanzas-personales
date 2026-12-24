package org.finanzaspersonales.ui.diagnostics

import androidx.compose.runtime.Immutable

@Immutable
data class DiagnosticsUiState(
    val isLoading: Boolean = true,
    val integrityCheck: String = "-",
    val userVersion: String = "-",
    val encryptionMode: String = "-",
    val currencyCode: String = "-",
    val cycleFrequency: String = "-",
    val categoriesCount: String = "0",
    val paymentMethodsCount: String = "0",
    val auditLogsCount: String = "0",
    val errorMessage: String? = null,
)

sealed interface DiagnosticsIntent {
    data object RefreshClicked : DiagnosticsIntent
}
