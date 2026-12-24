package org.finanzaspersonales.ui.onboarding

import androidx.compose.runtime.Immutable
import org.finanzaspersonales.core.model.CurrencyCode
import org.finanzaspersonales.core.model.CycleFrequency

@Immutable
data class OnboardingUiState(
    val selectedCurrency: CurrencyCode = CurrencyCode.PEN,
    val selectedFrequency: CycleFrequency = CycleFrequency.MONTHLY,
    val cutoffDay1Text: String = "24",
    val cutoffDay2Text: String = "24",
    val validationError: String? = null,
    val isSaveEnabled: Boolean = true,
    val isSaving: Boolean = false,
)

sealed interface OnboardingIntent {
    data class CurrencySelected(val currency: CurrencyCode) : OnboardingIntent
    data class FrequencySelected(val frequency: CycleFrequency) : OnboardingIntent
    data class CutoffDay1Changed(val text: String) : OnboardingIntent
    data class CutoffDay2Changed(val text: String) : OnboardingIntent
    data object SaveClicked : OnboardingIntent
}

sealed interface OnboardingSideEffect {
    data object NavigateToDiagnostics : OnboardingSideEffect
    data class ShowError(val message: String) : OnboardingSideEffect
}
