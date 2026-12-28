package org.finanzaspersonales.features.accounting.ui.paymentmethod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.core.model.PaymentMethodId
import org.finanzaspersonales.features.accounting.domain.model.PaymentMethod
import org.finanzaspersonales.features.accounting.domain.repository.PaymentMethodRepository
import org.finanzaspersonales.features.accounting.domain.usecase.CreatePaymentMethodUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdatePaymentMethodStatusUseCase

class PaymentMethodViewModel(
    private val repository: PaymentMethodRepository,
    private val createUseCase: CreatePaymentMethodUseCase,
    private val updateStatusUseCase: UpdatePaymentMethodStatusUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentMethodUiState())
    val uiState: StateFlow<PaymentMethodUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeNonDeleted().collect { list ->
                _uiState.update { it.copy(items = list.map { pm -> pm.toUiModel() }) }
            }
        }
    }

    fun onIntent(intent: PaymentMethodIntent) {
        when (intent) {
            is PaymentMethodIntent.NameChanged -> _uiState.update { it.copy(newName = intent.text) }
            is PaymentMethodIntent.TypeSelected -> _uiState.update { it.copy(selectedType = intent.type) }
            PaymentMethodIntent.CreateClicked -> create()
            is PaymentMethodIntent.ToggleActiveClicked -> toggle(intent.id, intent.currentlyActive)
            is PaymentMethodIntent.DeleteClicked -> delete(intent.id)
        }
    }

    private fun create() {
        val s = _uiState.value
        viewModelScope.launch {
            when (val res = createUseCase(s.newName, s.selectedType)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(newName = "", bannerMessage = "Medio de pago creado.", isErrorBanner = false)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun toggle(id: String, currentlyActive: Boolean) {
        viewModelScope.launch {
            val target = if (currentlyActive) EntityStatus.INACTIVE else EntityStatus.ACTIVE
            when (val res = updateStatusUseCase(PaymentMethodId(id), target)) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun delete(id: String) {
        viewModelScope.launch {
            when (val res = updateStatusUseCase(PaymentMethodId(id), EntityStatus.DELETED)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(bannerMessage = "Medio de pago eliminado lógicamente.", isErrorBanner = false)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(bannerMessage = res.error.toString(), isErrorBanner = true)
                }
            }
        }
    }

    private fun PaymentMethod.toUiModel(): PaymentMethodItemUiModel = PaymentMethodItemUiModel(
        id = id.value,
        name = name,
        typeLabel = type.name,
        isActive = status == EntityStatus.ACTIVE,
    )
}
