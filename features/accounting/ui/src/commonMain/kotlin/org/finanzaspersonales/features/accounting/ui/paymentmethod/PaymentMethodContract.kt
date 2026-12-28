package org.finanzaspersonales.features.accounting.ui.paymentmethod

import androidx.compose.runtime.Immutable
import org.finanzaspersonales.core.model.PaymentMethodType

@Immutable
data class PaymentMethodItemUiModel(
    val id: String,
    val name: String,
    val typeLabel: String,
    val isActive: Boolean,
)

@Immutable
data class PaymentMethodUiState(
    val items: List<PaymentMethodItemUiModel> = emptyList(),
    val newName: String = "",
    val selectedType: PaymentMethodType = PaymentMethodType.DEBIT,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false,
)

sealed interface PaymentMethodIntent {
    data class NameChanged(val text: String) : PaymentMethodIntent
    data class TypeSelected(val type: PaymentMethodType) : PaymentMethodIntent
    data object CreateClicked : PaymentMethodIntent
    data class ToggleActiveClicked(val id: String, val currentlyActive: Boolean) : PaymentMethodIntent
    data class DeleteClicked(val id: String) : PaymentMethodIntent
}
