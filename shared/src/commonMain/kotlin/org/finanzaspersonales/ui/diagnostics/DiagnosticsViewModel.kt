package org.finanzaspersonales.ui.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.finanzaspersonales.core.database.LocalDiagnosticsReader

class DiagnosticsViewModel(
    private val diagnosticsReader: LocalDiagnosticsReader,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun onIntent(intent: DiagnosticsIntent) {
        when (intent) {
            DiagnosticsIntent.RefreshClicked -> refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val snapshot = diagnosticsReader.read()
                _uiState.update {
                    DiagnosticsUiState(
                        isLoading = false,
                        integrityCheck = snapshot.integrityCheckResult,
                        userVersion = snapshot.userVersion.toString(),
                        encryptionMode = snapshot.encryptionMode,
                        currencyCode = snapshot.currencyCode ?: "Sin configurar",
                        cycleFrequency = snapshot.cycleFrequency ?: "Sin configurar",
                        categoriesCount = snapshot.activeCategoriesCount.toString(),
                        paymentMethodsCount = snapshot.activePaymentMethodsCount.toString(),
                        auditLogsCount = snapshot.auditLogsCount.toString(),
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = t.message ?: "Error al leer diagnóstico local",
                    )
                }
            }
        }
    }
}
