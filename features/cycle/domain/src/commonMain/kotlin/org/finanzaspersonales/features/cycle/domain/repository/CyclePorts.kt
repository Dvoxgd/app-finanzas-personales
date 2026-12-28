package org.finanzaspersonales.features.cycle.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.features.cycle.domain.model.AppCutoffSettings
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.model.CycleSnapshot

interface CycleRepository {
    fun observeActiveCycles(): Flow<List<Cycle>>
    suspend fun getActiveCyclesOrdered(): List<Cycle>
    suspend fun findById(id: CycleId): Cycle?
    suspend fun insert(cycle: Cycle)
    suspend fun updateDates(
        id: CycleId,
        startDate: LocalDate,
        endDate: LocalDate,
        isManualOverride: Boolean,
        expectedVersion: Int,
        updatedAt: Instant,
    )
    suspend fun close(id: CycleId, expectedVersion: Int, updatedAt: Instant)
    suspend fun softDelete(id: CycleId, expectedVersion: Int, updatedAt: Instant)
    suspend fun hasActiveRecords(id: CycleId): Boolean
}

interface CycleSettingsRepository {
    suspend fun getCutoffSettings(): AppCutoffSettings?
    suspend fun updateCutoffSettings(
        config: CutoffConfig,
        expectedVersion: Int,
        updatedAt: Instant,
    )
}

interface CycleSnapshotProvider {
    fun observeSnapshots(): Flow<List<CycleSnapshot>>
    suspend fun getSnapshots(): List<CycleSnapshot>
}
