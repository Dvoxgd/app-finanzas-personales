package org.finanzaspersonales.features.cycle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.finanzaspersonales.core.designsystem.AlertBanner
import org.finanzaspersonales.core.designsystem.AlertSeverity
import org.finanzaspersonales.core.model.CycleFrequency

@Composable
fun CycleScreen(
    state: CycleUiState,
    onIntent: (CycleIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(text = "Ciclos Financieros", style = MaterialTheme.typography.headlineSmall)
        }

        if (!state.continuityOk) {
            item {
                AlertBanner(
                    message = "Advertencia: se detectó una discontinuidad entre ciclos.",
                    severity = AlertSeverity.ERROR,
                )
            }
        }

        if (state.bannerMessage != null) {
            item {
                AlertBanner(
                    message = state.bannerMessage,
                    severity = if (state.isErrorBanner) AlertSeverity.ERROR else AlertSeverity.INFO,
                )
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "Regla de Corte (solo ciclos futuros)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.frequency == CycleFrequency.MONTHLY,
                            onClick = { onIntent(CycleIntent.FrequencySelected(CycleFrequency.MONTHLY)) },
                            label = { Text("Mensual") },
                        )
                        FilterChip(
                            selected = state.frequency == CycleFrequency.SEMIMONTHLY,
                            onClick = { onIntent(CycleIntent.FrequencySelected(CycleFrequency.SEMIMONTHLY)) },
                            label = { Text("Quincenal") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.day1Text,
                            onValueChange = { onIntent(CycleIntent.Day1Changed(it)) },
                            label = { Text("Día 1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.frequency == CycleFrequency.SEMIMONTHLY) {
                            OutlinedTextField(
                                value = state.day2Text,
                                onValueChange = { onIntent(CycleIntent.Day2Changed(it)) },
                                label = { Text("Día 2") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Button(
                        onClick = { onIntent(CycleIntent.ApplyCutoffClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Actualizar regla de corte")
                    }
                }
            }
        }

        items(state.cycles, key = { it.id }) { cycle ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = cycle.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (cycle.isManualOverride) "${cycle.stateLabel} (Manual)" else cycle.stateLabel,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(text = cycle.dateRangeText, style = MaterialTheme.typography.bodyMedium)

                    if (cycle.canAdjustEnd) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onIntent(CycleIntent.ShortenEndByOneDay(cycle.id)) }) {
                                Text("-1 día fin")
                            }
                            OutlinedButton(onClick = { onIntent(CycleIntent.ExtendEndByOneDay(cycle.id)) }) {
                                Text("+1 día fin")
                            }
                            OutlinedButton(onClick = { onIntent(CycleIntent.CloseCycleClicked(cycle.id)) }) {
                                Text("Cerrar")
                            }
                        }
                    }
                    if (cycle.canDelete) {
                        OutlinedButton(onClick = { onIntent(CycleIntent.DeleteLastCycleClicked(cycle.id)) }) {
                            Text("Eliminar último ciclo")
                        }
                    }
                }
            }
        }
    }
}
