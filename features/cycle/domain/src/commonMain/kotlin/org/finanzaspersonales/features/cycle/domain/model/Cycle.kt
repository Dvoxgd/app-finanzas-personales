package org.finanzaspersonales.features.cycle.domain.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.core.model.EntityStatus

data class Cycle(
    val id: CycleId,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isManualOverride: Boolean,
    val state: CycleState,
    val status: EntityStatus,
    val version: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        require(startDate <= endDate) { "Cycle startDate ($startDate) must be <= endDate ($endDate)" }
    }
}

data class CycleDateBounds(
    val startDate: LocalDate,
    val endDate: LocalDate,
) {
    init {
        require(startDate <= endDate) { "CycleDateBounds startDate ($startDate) must be <= endDate ($endDate)" }
    }
}

data class ContinuityViolation(
    val previousCycleId: CycleId,
    val nextCycleId: CycleId,
    val expectedNextStart: LocalDate,
    val actualNextStart: LocalDate,
)

data class AppCutoffSettings(
    val cutoffConfig: CutoffConfig,
    val deviceId: String,
    val version: Int,
)

data class CycleSnapshot(
    val id: CycleId,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val state: CycleState,
)
