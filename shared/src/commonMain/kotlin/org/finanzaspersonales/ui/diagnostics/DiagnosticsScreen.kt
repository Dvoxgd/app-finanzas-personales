package org.finanzaspersonales.ui.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.finanzaspersonales.core.designsystem.AlertBanner
import org.finanzaspersonales.core.designsystem.AlertSeverity

@Composable
fun DiagnosticsScreen(
    state: DiagnosticsUiState,
    onIntent: (DiagnosticsIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Diagnóstico Local",
            style = MaterialTheme.typography.headlineMedium,
        )

        if (state.errorMessage != null) {
            AlertBanner(message = state.errorMessage, severity = AlertSeverity.ERROR)
        } else if (state.integrityCheck == "ok") {
            AlertBanner(
                message = "Base de datos íntegra y operativa sin conexión.",
                severity = AlertSeverity.INFO,
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiagnosticRow("PRAGMA integrity_check", state.integrityCheck)
                DiagnosticRow("Versión de esquema", state.userVersion)
                DiagnosticRow("Modo de cifrado", state.encryptionMode)
                DiagnosticRow("Moneda instalada", state.currencyCode)
                DiagnosticRow("Frecuencia de ciclos", state.cycleFrequency)
                DiagnosticRow("Categorías activas", state.categoriesCount)
                DiagnosticRow("Medios de pago activos", state.paymentMethodsCount)
                DiagnosticRow("Registros de auditoría", state.auditLogsCount)
            }
        }

        Button(
            onClick = { onIntent(DiagnosticsIntent.RefreshClicked) },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isLoading) "Verificando..." else "Ejecutar diagnóstico")
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, style = MaterialTheme.typography.titleSmall)
    }
}
