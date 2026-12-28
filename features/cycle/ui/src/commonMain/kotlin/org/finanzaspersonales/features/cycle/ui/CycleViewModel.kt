package org.finanzaspersonales.features.cycle.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSettingsRepository
import org.finanzaspersonales.features.cycle.domain.service.CycleContinuityService
import org.finanzaspersonales.features.cycle.domain.usecase.AdjustCycleDatesUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.ChangeCutoffDayUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.CloseCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.DeleteLastCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.EnsureCyclesUseCase

class CycleViewModel(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: CycleSettingsRepository,
    private val continuityService: CycleContinuityService,
    private val ensureCyclesUseCase: EnsureCyclesUseCase,
    private val adjustCycleDatesUseCase: AdjustCycleDatesUseCase,
    private val closeCycleUseCase: CloseCycleUseCase,
    private val deleteLastCycleUseCase: DeleteLastCycleUseCase,
    private val changeCutoffDayUseCase: ChangeCutoffDayUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CycleUiState())
    val uiState: StateFlow<CycleUiState> = _uiState.asStateFlow()

    private var cachedCycles: List<Cycle> = emptyList()

    init {
        viewModelScope.launch {
            ensureCyclesUseCase()
            val settings = settingsRepository.getCutoffSettings()
            if (settings != null) {
                _uiState.update {
                    it.copy(
                        frequency = settings.cutoffConfig.frequency,
                        day1Text = settings.cutoffConfig.day1.toString(),
                        day2Text = (settings.cutoffConfig.day2 ?: settings.cutoffConfig.day1).toString(),
                    )
                }
            }
            cycleRepository.observeActiveCycles().collect { list ->
                cachedCycles = list
                val violations = continuityService.verifyContinuity()
                _uiState.update { state ->
                    state.copy(
                        cycles = list.mapIndexed { idx, cycle ->
                            cycle.toUiModel(isLast = idx == list.lastIndex)
                        },
                        continuityOk = violations.isEmpty(),
                    )
                }
            }
        }
    }

    fun onIntent(intent: CycleIntent) {
        when (intent) {
            is CycleIntent.ExtendEndByOneDay -> shiftEndDate(intent.cycleId, +1)
            is CycleIntent.ShortenEndByOneDay -> shiftEndDate(intent.cycleId, -1)
            is CycleIntent.CloseCycleClicked -> closeCycle(intent.cycleId)
            is CycleIntent.DeleteLastCycleClicked -> deleteLast(intent.cycleId)
            is CycleIntent.FrequencySelected -> _uiState.update { it.copy(frequency = intent.frequency) }
            is CycleIntent.Day1Changed -> _uiState.update { it.copy(day1Text = intent.text.filter(Char::isDigit).take(2)) }
            is CycleIntent.Day2Changed -> _uiState.update { it.copy(day2Text = intent.text.filter(Char::isDigit).take(2)) }
            CycleIntent.ApplyCutoffClicked -> applyCutoff()
            CycleIntent.DismissBanner -> _uiState.update { it.copy(bannerMessage = null) }
        }
    }

    private fun shiftEndDate(cycleId: String, daysDelta: Int) {
        val target = cachedCycles.firstOrNull { it.id.value == cycleId } ?: return
        val newEnd = if (daysDelta >= 0) {
            target.endDate.plus(daysDelta, DateTimeUnit.DAY)
        } else {
            target.endDate.minus(-daysDelta, DateTimeUnit.DAY)
        }
        viewModelScope.launch {
            when (val res = adjustCycleDatesUseCase.adjustEndDate(CycleId(cycleId), newEnd)) {
                is AppResult.Success -> showBanner("Fechas actualizadas manteniendo continuidad.", isError = false)
                is AppResult.Failure -> showBanner(res.error.toString(), isError = true)
            }
        }
    }

    private fun closeCycle(cycleId: String) {
        viewModelScope.launch {
            when (val res = closeCycleUseCase(CycleId(cycleId), force = true)) {
                is AppResult.Success -> showBanner("Ciclo cerrado irreversiblemente.", isError = false)
                is AppResult.Failure -> showBanner(res.error.toString(), isError = true)
            }
        }
    }

    private fun deleteLast(cycleId: String) {
        viewModelScope.launch {
            when (val res = deleteLastCycleUseCase(CycleId(cycleId))) {
                is AppResult.Success -> showBanner("Último ciclo eliminado lógicamente.", isError = false)
                is AppResult.Failure -> showBanner(res.error.toString(), isError = true)
            }
        }
    }

    private fun applyCutoff() {
        val s = _uiState.value
        val d1 = s.day1Text.toIntOrNull()
        val d2 = s.day2Text.toIntOrNull()
        val config = try {
            when (s.frequency) {
                CycleFrequency.MONTHLY -> CutoffConfig(CycleFrequency.MONTHLY, d1 ?: -1)
                CycleFrequency.SEMIMONTHLY -> CutoffConfig(CycleFrequency.SEMIMONTHLY, d1 ?: -1, d2)
            }
        } catch (e: IllegalArgumentException) {
            showBanner(e.message ?: "Configuración de corte inválida", isError = true)
            return
        }
        viewModelScope.launch {
            when (val res = changeCutoffDayUseCase(config)) {
                is AppResult.Success -> showBanner("Regla de corte actualizada para ciclos futuros.", isError = false)
                is AppResult.Failure -> showBanner(res.error.toString(), isError = true)
            }
        }
    }

    private fun showBanner(message: String, isError: Boolean) {
        _uiState.update { it.copy(bannerMessage = message, isErrorBanner = isError) }
    }

    private fun Cycle.toUiModel(isLast: Boolean): CycleItemUiModel = CycleItemUiModel(
        id = id.value,
        name = name,
        dateRangeText = "$startDate → $endDate",
        stateLabel = if (state == CycleState.CLOSED) "CLOSED" else "OPEN",
        isClosed = state == CycleState.CLOSED,
        isManualOverride = isManualOverride,
        canAdjustEnd = state == CycleState.OPEN,
        canDelete = isLast && state == CycleState.OPEN,
    )
}
