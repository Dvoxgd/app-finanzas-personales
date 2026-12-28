package org.finanzaspersonales.features.cycle.ui

import androidx.compose.runtime.Immutable
import org.finanzaspersonales.core.model.CycleFrequency

@Immutable
data class CycleItemUiModel(
    val id: String,
    val name: String,
    val dateRangeText: String,
    val stateLabel: String,
    val isClosed: Boolean,
    val isManualOverride: Boolean,
    val canAdjustEnd: Boolean,
    val canDelete: Boolean,
)

@Immutable
data class CycleUiState(
    val cycles: List<CycleItemUiModel> = emptyList(),
    val frequency: CycleFrequency = CycleFrequency.MONTHLY,
    val day1Text: String = "24",
    val day2Text: String = "24",
    val continuityOk: Boolean = true,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false,
)

sealed interface CycleIntent {
    data class ExtendEndByOneDay(val cycleId: String) : CycleIntent
    data class ShortenEndByOneDay(val cycleId: String) : CycleIntent
    data class CloseCycleClicked(val cycleId: String) : CycleIntent
    data class DeleteLastCycleClicked(val cycleId: String) : CycleIntent
    data class FrequencySelected(val frequency: CycleFrequency) : CycleIntent
    data class Day1Changed(val text: String) : CycleIntent
    data class Day2Changed(val text: String) : CycleIntent
    data object ApplyCutoffClicked : CycleIntent
    data object DismissBanner : CycleIntent
}
