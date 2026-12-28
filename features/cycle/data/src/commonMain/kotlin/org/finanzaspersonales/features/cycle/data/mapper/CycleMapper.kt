package org.finanzaspersonales.features.cycle.data.mapper

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.finanzaspersonales.core.database.generated.App_settings
import org.finanzaspersonales.core.database.generated.Cycles
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.features.cycle.domain.model.AppCutoffSettings
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.model.CycleSnapshot

fun Cycles.toDomain(): Cycle = Cycle(
    id = CycleId(id),
    name = name,
    startDate = LocalDate.parse(start_date),
    endDate = LocalDate.parse(end_date),
    isManualOverride = is_manual_override == 1L,
    state = CycleState.valueOf(state),
    status = EntityStatus.valueOf(status),
    version = version.toInt(),
    createdAt = Instant.parse(created_at),
    updatedAt = Instant.parse(updated_at),
)

fun Cycle.toSnapshot(): CycleSnapshot = CycleSnapshot(
    id = id,
    name = name,
    startDate = startDate,
    endDate = endDate,
    state = state,
)

fun App_settings.toCutoffSettings(): AppCutoffSettings {
    val freq = CycleFrequency.valueOf(cycle_frequency)
    return AppCutoffSettings(
        cutoffConfig = CutoffConfig(
            frequency = freq,
            day1 = billing_cutoff_day.toInt(),
            day2 = billing_cutoff_day_2?.toInt(),
        ),
        deviceId = device_id,
        version = version.toInt(),
    )
}
