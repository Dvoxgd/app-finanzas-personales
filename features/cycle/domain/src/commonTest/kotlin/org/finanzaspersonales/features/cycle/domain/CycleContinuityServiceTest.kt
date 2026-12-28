package org.finanzaspersonales.features.cycle.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.TimeZoneProvider
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.features.cycle.domain.model.AppCutoffSettings
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSettingsRepository
import org.finanzaspersonales.features.cycle.domain.service.CycleContinuityService
import org.finanzaspersonales.features.cycle.domain.usecase.CloseCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.DeleteLastCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.EnsureCyclesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CycleContinuityServiceTest {

    private class FakeCycleRepo : CycleRepository {
        val items = linkedMapOf<CycleId, Cycle>()
        private val flow = MutableStateFlow<List<Cycle>>(emptyList())

        override fun observeActiveCycles(): Flow<List<Cycle>> = flow
        override suspend fun getActiveCyclesOrdered(): List<Cycle> =
            items.values.filter { it.status == EntityStatus.ACTIVE }.sortedBy { it.startDate }

        override suspend fun findById(id: CycleId): Cycle? =
            items[id]?.takeIf { it.status == EntityStatus.ACTIVE }

        override suspend fun insert(cycle: Cycle) {
            items[cycle.id] = cycle
            flow.value = getActiveCyclesOrdered()
        }

        override suspend fun updateDates(
            id: CycleId,
            startDate: LocalDate,
            endDate: LocalDate,
            isManualOverride: Boolean,
            expectedVersion: Int,
            updatedAt: Instant,
        ) {
            val c = items.getValue(id)
            items[id] = c.copy(
                startDate = startDate,
                endDate = endDate,
                isManualOverride = isManualOverride,
                version = c.version + 1,
                updatedAt = updatedAt,
            )
            flow.value = getActiveCyclesOrdered()
        }

        override suspend fun close(id: CycleId, expectedVersion: Int, updatedAt: Instant) {
            val c = items.getValue(id)
            items[id] = c.copy(state = CycleState.CLOSED, version = c.version + 1, updatedAt = updatedAt)
            flow.value = getActiveCyclesOrdered()
        }

        override suspend fun softDelete(id: CycleId, expectedVersion: Int, updatedAt: Instant) {
            val c = items.getValue(id)
            items[id] = c.copy(status = EntityStatus.DELETED, version = c.version + 1, updatedAt = updatedAt)
            flow.value = getActiveCyclesOrdered()
        }

        override suspend fun hasActiveRecords(id: CycleId): Boolean = false
    }

    private val txRunner = object : TransactionRunner {
        override suspend fun <T> run(block: suspend () -> T): T = block()
    }
    private val audit = object : AuditRecorder {
        val entries = mutableListOf<AuditEntry>()
        override suspend fun record(entry: AuditEntry) { entries.add(entry) }
    }
    private val clock = object : ClockProvider {
        override fun now(): Instant = Instant.parse("2026-11-18T12:00:00Z")
    }
    private val tz = object : TimeZoneProvider {
        override fun current(): TimeZone = TimeZone.of("America/Lima")
    }
    private val idGen = object : IdGenerator {
        private var n = 0
        override fun newId(): String = "cyc-${++n}"
    }
    private val settingsRepo = object : CycleSettingsRepository {
        var settings = AppCutoffSettings(CutoffConfig(CycleFrequency.SEMIMONTHLY, 13, 24), "dev-1", 1)
        override suspend fun getCutoffSettings(): AppCutoffSettings = settings
        override suspend fun updateCutoffSettings(config: CutoffConfig, expectedVersion: Int, updatedAt: Instant) {
            settings = settings.copy(cutoffConfig = config, version = settings.version + 1)
        }
    }

    @Test
    fun `adjustEndDate updates adjacent OPEN cycle atomically and rejects when adjacent is CLOSED`() = runTest {
        val repo = FakeCycleRepo()
        val continuity = CycleContinuityService(repo, txRunner, audit, clock, idGen)
        val ensure = EnsureCyclesUseCase(repo, settingsRepo, txRunner, audit, clock, tz, idGen)
        val close = CloseCycleUseCase(repo, settingsRepo, txRunner, audit, clock, tz, idGen)

        ensure()
        val cycles = repo.getActiveCyclesOrdered()
        assertEquals(2, cycles.size)
        val c1 = cycles[0]
        val c2 = cycles[1]

        val res = continuity.adjustEndDate(c1.id, LocalDate(2026, 11, 22), "dev-1")
        assertTrue(res is AppResult.Success)
        assertTrue(continuity.verifyContinuity().isEmpty())
        assertEquals(LocalDate(2026, 11, 23), repo.findById(c2.id)!!.startDate)

        close(c2.id, force = true)
        val err = continuity.adjustEndDate(c1.id, LocalDate(2026, 11, 21), "dev-1")
        assertEquals(AppResult.Failure(DomainError.AdjacentCycleClosed), err)
    }

    @Test
    fun `deleteLastCycle rejects intermediate cycle and allows deleting last OPEN empty cycle`() = runTest {
        val repo = FakeCycleRepo()
        val ensure = EnsureCyclesUseCase(repo, settingsRepo, txRunner, audit, clock, tz, idGen)
        val deleteLast = DeleteLastCycleUseCase(repo, settingsRepo, txRunner, audit, clock, idGen)

        ensure()
        val cycles = repo.getActiveCyclesOrdered()
        assertEquals(AppResult.Failure(DomainError.InvalidTransition), deleteLast(cycles[0].id))
        assertEquals(AppResult.Success(Unit), deleteLast(cycles[1].id))
    }
}
