package org.finanzaspersonales.features.accounting.ui.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import org.finanzaspersonales.core.model.TransactionType

@Composable
fun CategoryScreen(
    state: CategoryUiState,
    onIntent: (CategoryIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(text = "Categorías y Subcategorías", style = MaterialTheme.typography.headlineSmall)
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
                    Text(text = "Nueva Categoría", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.selectedType == TransactionType.EXPENSE,
                            onClick = { onIntent(CategoryIntent.TypeSelected(TransactionType.EXPENSE)) },
                            label = { Text("Gasto") },
                        )
                        FilterChip(
                            selected = state.selectedType == TransactionType.INCOME,
                            onClick = { onIntent(CategoryIntent.TypeSelected(TransactionType.INCOME)) },
                            label = { Text("Ingreso") },
                        )
                    }
                    OutlinedTextField(
                        value = state.newName,
                        onValueChange = { onIntent(CategoryIntent.NameChanged(it)) },
                        label = {
                            Text(
                                if (state.selectedParentName != null) {
                                    "Subcategoría de: ${state.selectedParentName}"
                                } else {
                                    "Nombre de categoría"
                                },
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.selectedParentId != null) {
                        OutlinedButton(
                            onClick = { onIntent(CategoryIntent.ParentSelected(null, null)) },
                        ) {
                            Text("Quitar padre (hacer categoría raíz)")
                        }
                    }
                    Button(
                        onClick = { onIntent(CategoryIntent.CreateClicked) },
                        enabled = state.newName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Crear categoría")
                    }
                }
            }
        }

        items(state.categories, key = { it.id }) { cat ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (cat.isSubcategory) 20.dp else 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (cat.isSubcategory) "↳ ${cat.name}" else cat.name,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${cat.typeLabel} · ${if (cat.isActive) "ACTIVE" else "INACTIVE"}",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cat.canHaveChildren) {
                            OutlinedButton(
                                onClick = {
                                    val targetType = if (cat.typeLabel == "INGRESO") TransactionType.INCOME else TransactionType.EXPENSE
                                    onIntent(CategoryIntent.TypeSelected(targetType))
                                    onIntent(CategoryIntent.ParentSelected(cat.id, cat.name))
                                },
                            ) {
                                Text("+ Subcategoría")
                            }
                        }
                        OutlinedButton(onClick = { onIntent(CategoryIntent.ToggleActiveClicked(cat.id, cat.isActive)) }) {
                            Text(if (cat.isActive) "Inactivar" else "Activar")
                        }
                        OutlinedButton(onClick = { onIntent(CategoryIntent.DeleteClicked(cat.id)) }) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
    }
}
