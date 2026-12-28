package org.finanzaspersonales.features.cycle.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.features.cycle.data.mapper.toCutoffSettings
import org.finanzaspersonales.features.cycle.data.mapper.toDomain
import org.finanzaspersonales.features.cycle.data.mapper.toSnapshot
import org.finanzaspersonales.features.cycle.domain.model.AppCutoffSettings
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.model.CycleSnapshot
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSettingsRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSnapshotProvider

class CycleRepositoryImpl(
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
) : CycleRepository {

    private val queries get() = database.cycleQueries

    override fun observeActiveCycles(): Flow<List<Cycle>> =
        queries.selectActiveCyclesOrdered()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getActiveCyclesOrdered(): List<Cycle> =
        queries.selectActiveCyclesOrdered().executeAsList().map { it.toDomain() }

    override suspend fun findById(id: CycleId): Cycle? =
        queries.selectCycleById(id.value).executeAsOneOrNull()?.toDomain()

    override suspend fun insert(cycle: Cycle) {
        queries.insertCycle(
            id = cycle.id.value,
            name = cycle.name,
            start_date = cycle.startDate.toString(),
            end_date = cycle.endDate.toString(),
            is_manual_override = if (cycle.isManualOverride) 1L else 0L,
            state = cycle.state.name,
            created_at = cycle.createdAt.toString(),
            updated_at = cycle.updatedAt.toString(),
        )
    }

    override suspend fun updateDates(
        id: CycleId,
        startDate: LocalDate,
        endDate: LocalDate,
        isManualOverride: Boolean,
        expectedVersion: Int,
        updatedAt: Instant,
    ) {
        queries.updateCycleDates(
            start_date = startDate.toString(),
            end_date = endDate.toString(),
            is_manual_override = if (isManualOverride) 1L else 0L,
            updated_at = updatedAt.toString(),
            id = id.value,
            version = expectedVersion.toLong(),
        )
    }

    override suspend fun close(id: CycleId, expectedVersion: Int, updatedAt: Instant) {
        queries.closeCycle(
            updated_at = updatedAt.toString(),
            id = id.value,
            version = expectedVersion.toLong(),
        )
    }

    override suspend fun softDelete(id: CycleId, expectedVersion: Int, updatedAt: Instant) {
        queries.softDeleteCycle(
            updated_at = updatedAt.toString(),
            id = id.value,
            version = expectedVersion.toLong(),
        )
    }

    override suspend fun hasActiveRecords(id: CycleId): Boolean {
        val txCount = queries.countActiveTransactionsForCycle(id.value).executeAsOne()
        val budgetCount = queries.countNonDeletedBudgetsForCycle(id.value).executeAsOne()
        return txCount > 0L || budgetCount > 0L
    }
}

class CycleSettingsRepositoryImpl(
    private val database: AppDatabase,
) : CycleSettingsRepository {

    override suspend fun getCutoffSettings(): AppCutoffSettings? =
        database.appDatabaseQueries.selectAppSettings().executeAsOneOrNull()?.toCutoffSettings()

    override suspend fun updateCutoffSettings(
        config: CutoffConfig,
        expectedVersion: Int,
        updatedAt: Instant,
    ) {
        database.cycleQueries.updateAppSettingsCutoff(
            cycle_frequency = config.frequency.name,
            billing_cutoff_day = config.day1.toLong(),
            billing_cutoff_day_2 = config.day2?.toLong(),
            updated_at = updatedAt.toString(),
            version = expectedVersion.toLong(),
        )
    }
}

class CycleSnapshotProviderImpl(
    private val cycleRepository: CycleRepository,
) : CycleSnapshotProvider {
    override fun observeSnapshots(): Flow<List<CycleSnapshot>> =
        cycleRepository.observeActiveCycles().map { list -> list.map { it.toSnapshot() } }

    override suspend fun getSnapshots(): List<CycleSnapshot> =
        cycleRepository.getActiveCyclesOrdered().map { it.toSnapshot() }
}
