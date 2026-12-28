package org.finanzaspersonales.features.accounting.ui.category

import androidx.compose.runtime.Immutable
import org.finanzaspersonales.core.model.TransactionType

@Immutable
data class CategoryItemUiModel(
    val id: String,
    val name: String,
    val typeLabel: String,
    val colorHex: String,
    val isSubcategory: Boolean,
    val isActive: Boolean,
    val canHaveChildren: Boolean,
)

@Immutable
data class CategoryUiState(
    val categories: List<CategoryItemUiModel> = emptyList(),
    val newName: String = "",
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val selectedParentId: String? = null,
    val selectedParentName: String? = null,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false,
)

sealed interface CategoryIntent {
    data class NameChanged(val text: String) : CategoryIntent
    data class TypeSelected(val type: TransactionType) : CategoryIntent
    data class ParentSelected(val parentId: String?, val parentName: String?) : CategoryIntent
    data object CreateClicked : CategoryIntent
    data class ToggleActiveClicked(val id: String, val currentlyActive: Boolean) : CategoryIntent
    data class DeleteClicked(val id: String) : CategoryIntent
}
