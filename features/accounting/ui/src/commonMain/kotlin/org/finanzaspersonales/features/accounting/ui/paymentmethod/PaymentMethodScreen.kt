package org.finanzaspersonales.features.accounting.ui.paymentmethod

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.finanzaspersonales.core.designsystem.AlertBanner
import org.finanzaspersonales.core.designsystem.AlertSeverity
import org.finanzaspersonales.core.model.PaymentMethodType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentMethodScreen(
    state: PaymentMethodUiState,
    onIntent: (PaymentMethodIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(text = "Medios de Pago", style = MaterialTheme.typography.headlineSmall)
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
                    Text(text = "Nuevo Medio de Pago", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethodType.entries.forEach { type ->
                            FilterChip(
                                selected = state.selectedType == type,
                                onClick = { onIntent(PaymentMethodIntent.TypeSelected(type)) },
                                label = { Text(type.name) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = state.newName,
                        onValueChange = { onIntent(PaymentMethodIntent.NameChanged(it)) },
                        label = { Text("Nombre (ej. BCP Débito, Yape)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onIntent(PaymentMethodIntent.CreateClicked) },
                        enabled = state.newName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Crear medio de pago")
                    }
                }
            }
        }

        items(state.items, key = { it.id }) { pm ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = pm.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${pm.typeLabel} · ${if (pm.isActive) "ACTIVE" else "INACTIVE"}",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onIntent(PaymentMethodIntent.ToggleActiveClicked(pm.id, pm.isActive)) }) {
                            Text(if (pm.isActive) "Inactivar" else "Activar")
                        }
                        OutlinedButton(onClick = { onIntent(PaymentMethodIntent.DeleteClicked(pm.id)) }) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
    }
}
