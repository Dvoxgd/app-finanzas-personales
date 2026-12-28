package org.finanzaspersonales.features.accounting.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.model.CategoryId
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.core.model.TransactionType
import org.finanzaspersonales.features.accounting.domain.model.Category
import org.finanzaspersonales.features.accounting.domain.repository.CategoryRepository
import org.finanzaspersonales.features.accounting.domain.usecase.CreateCategoryUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdateCategoryStatusUseCase

class CategoryViewModel(
    private val categoryRepository: CategoryRepository,
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val updateCategoryStatusUseCase: UpdateCategoryStatusUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryUiState())
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            categoryRepository.observeNonDeleted().collect { list ->
                _uiState.update { state ->
                    state.copy(categories = list.map { it.toUiModel() })
                }
            }
        }
    }

    fun onIntent(intent: CategoryIntent) {
        when (intent) {
            is CategoryIntent.NameChanged -> _uiState.update { it.copy(newName = intent.text) }
            is CategoryIntent.TypeSelected -> _uiState.update {
                it.copy(selectedType = intent.type, selectedParentId = null, selectedParentName = null)
            }
            is CategoryIntent.ParentSelected -> _uiState.update {
                it.copy(selectedParentId = intent.parentId, selectedParentName = intent.parentName)
            }
            CategoryIntent.CreateClicked -> createCategory()
            is CategoryIntent.ToggleActiveClicked -> toggleStatus(intent.id, intent.currentlyActive)
            is CategoryIntent.DeleteClicked -> deleteCategory(intent.id)
        }
    }

    private fun createCategory() {
        val s = _uiState.value
        viewModelScope.launch {
            val res = createCategoryUseCase(
                name = s.newName,
                type = s.selectedType,
                parentId = s.selectedParentId?.let(::CategoryId),
                colorHex = if (s.selectedType == TransactionType.INCOME) "#2E7D32" else "#EF6C00",
            )
            when (res) {
                is AppResult.Success -> _uiState.update {
                    it.copy(newName = "", selectedParentId = null, selectedParentName = null, bannerMessage = "Categoría creada.", isErrorBanner = false)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun toggleStatus(id: String, currentlyActive: Boolean) {
        viewModelScope.launch {
            val target = if (currentlyActive) EntityStatus.INACTIVE else EntityStatus.ACTIVE
            when (val res = updateCategoryStatusUseCase(CategoryId(id), target)) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun deleteCategory(id: String) {
        viewModelScope.launch {
            when (val res = updateCategoryStatusUseCase(CategoryId(id), EntityStatus.DELETED)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(bannerMessage = "Categoría eliminada lógicamente.", isErrorBanner = false)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun Category.toUiModel(): CategoryItemUiModel = CategoryItemUiModel(
        id = id.value,
        name = name,
        typeLabel = if (type == TransactionType.INCOME) "INGRESO" else "GASTO",
        colorHex = colorHex,
        isSubcategory = parentId != null,
        isActive = status == EntityStatus.ACTIVE,
        canHaveChildren = parentId == null && status == EntityStatus.ACTIVE,
    )
}
