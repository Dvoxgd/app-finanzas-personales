package org.finanzaspersonales.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.database.SeedDefaultsUseCase
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.core.model.CutoffConfig

class OnboardingViewModel(
    private val seedDefaultsUseCase: SeedDefaultsUseCase,
    private val idGenerator: IdGenerator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _sideEffects = Channel<OnboardingSideEffect>(Channel.BUFFERED)
    val sideEffects: Flow<OnboardingSideEffect> = _sideEffects.receiveAsFlow()

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.CurrencySelected -> {
                _uiState.update { it.copy(selectedCurrency = intent.currency) }
            }
            is OnboardingIntent.FrequencySelected -> {
                _uiState.update { current ->
                    val updated = current.copy(
                        selectedFrequency = intent.frequency,
                        cutoffDay1Text = if (intent.frequency == CycleFrequency.SEMIMONTHLY && current.cutoffDay1Text == "24") "13" else current.cutoffDay1Text,
                    )
                    revalidate(updated)
                }
            }
            is OnboardingIntent.CutoffDay1Changed -> {
                val filtered = intent.text.filter { it.isDigit() }.take(2)
                _uiState.update { revalidate(it.copy(cutoffDay1Text = filtered)) }
            }
            is OnboardingIntent.CutoffDay2Changed -> {
                val filtered = intent.text.filter { it.isDigit() }.take(2)
                _uiState.update { revalidate(it.copy(cutoffDay2Text = filtered)) }
            }
            is OnboardingIntent.SaveClicked -> handleSave()
        }
    }

    private fun revalidate(state: OnboardingUiState): OnboardingUiState {
        val error = validate(state)
        return state.copy(
            validationError = error,
            isSaveEnabled = error == null && !state.isSaving,
        )
    }

    private fun validate(state: OnboardingUiState): String? {
        val d1 = state.cutoffDay1Text.toIntOrNull() ?: return "Ingresa un día de corte válido."
        return when (state.selectedFrequency) {
            CycleFrequency.MONTHLY -> {
                if (d1 !in 1..31) "El día de corte mensual debe estar entre 1 y 31." else null
            }
            CycleFrequency.SEMIMONTHLY -> {
                val d2 = state.cutoffDay2Text.toIntOrNull() ?: return "Ingresa el segundo día de corte."
                when {
                    d1 !in 1..27 -> "El primer día quincenal debe estar entre 1 y 27."
                    d2 <= d1 || d2 > 31 -> "El segundo día debe ser mayor que $d1 y hasta 31."
                    else -> null
                }
            }
        }
    }

    private fun handleSave() {
        val current = _uiState.value
        val error = validate(current)
        if (error != null) {
            _uiState.update { it.copy(validationError = error, isSaveEnabled = false) }
            return
        }

        val d1 = current.cutoffDay1Text.toInt()
        val config = when (current.selectedFrequency) {
            CycleFrequency.MONTHLY -> CutoffConfig(CycleFrequency.MONTHLY, d1)
            CycleFrequency.SEMIMONTHLY -> CutoffConfig(
                CycleFrequency.SEMIMONTHLY,
                d1,
                current.cutoffDay2Text.toInt(),
            )
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, isSaveEnabled = false) }
            when (val result = seedDefaultsUseCase(current.selectedCurrency, config, idGenerator.newId())) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _sideEffects.send(OnboardingSideEffect.NavigateToDiagnostics)
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSaving = false, isSaveEnabled = true) }
                    _sideEffects.send(OnboardingSideEffect.ShowError(result.error.toString()))
                }
            }
        }
    }
}
