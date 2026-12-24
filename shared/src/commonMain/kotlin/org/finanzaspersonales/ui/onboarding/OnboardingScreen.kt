package org.finanzaspersonales.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.finanzaspersonales.core.designsystem.AlertBanner
import org.finanzaspersonales.core.designsystem.AlertSeverity
import org.finanzaspersonales.core.model.CurrencyCode
import org.finanzaspersonales.core.model.CycleFrequency

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Configuración Inicial",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Define tu moneda principal y la frecuencia de tus ciclos financieros.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text(text = "Moneda de la instalación", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(CurrencyCode.PEN, CurrencyCode.USD, CurrencyCode.EUR).forEach { currency ->
                FilterChip(
                    selected = state.selectedCurrency == currency,
                    onClick = { onIntent(OnboardingIntent.CurrencySelected(currency)) },
                    label = { Text("${currency.isoCode} (${currency.symbol})") },
                )
            }
        }

        Text(text = "Frecuencia de ciclos", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.selectedFrequency == CycleFrequency.MONTHLY,
                onClick = { onIntent(OnboardingIntent.FrequencySelected(CycleFrequency.MONTHLY)) },
                label = { Text("Mensual") },
            )
            FilterChip(
                selected = state.selectedFrequency == CycleFrequency.SEMIMONTHLY,
                onClick = { onIntent(OnboardingIntent.FrequencySelected(CycleFrequency.SEMIMONTHLY)) },
                label = { Text("Quincenal") },
            )
        }

        OutlinedTextField(
            value = state.cutoffDay1Text,
            onValueChange = { onIntent(OnboardingIntent.CutoffDay1Changed(it)) },
            label = {
                Text(
                    if (state.selectedFrequency == CycleFrequency.MONTHLY) {
                        "Día de corte mensual (1..31)"
                    } else {
                        "Primer día de corte (1..27)"
                    },
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.selectedFrequency == CycleFrequency.SEMIMONTHLY) {
            OutlinedTextField(
                value = state.cutoffDay2Text,
                onValueChange = { onIntent(OnboardingIntent.CutoffDay2Changed(it)) },
                label = { Text("Segundo día de corte (mayor que el 1ro, hasta 31)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.validationError != null) {
            AlertBanner(
                message = state.validationError,
                severity = AlertSeverity.ERROR,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { onIntent(OnboardingIntent.SaveClicked) },
            enabled = state.isSaveEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSaving) "Guardando..." else "Guardar y continuar")
        }
    }
}
