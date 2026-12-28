package org.finanzaspersonales.features.cycle.domain.usecase

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.AuditAction
import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.TimeZoneProvider
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.model.CutoffConfig
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.features.cycle.domain.model.Cycle
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSettingsRepository
import org.finanzaspersonales.features.cycle.domain.service.CutoffCalculator
import org.finanzaspersonales.features.cycle.domain.service.CycleContinuityService

/**
 * Garantiza de forma idempotente que existan el ciclo que contiene hoy y el ciclo siguiente.
 */
class EnsureCyclesUseCase(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: CycleSettingsRepository,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(): AppResult<List<Cycle>, DomainError> = transactionRunner.run {
        val settings = settingsRepository.getCutoffSettings()
            ?: return@run AppResult.Success(emptyList())

        val now = clockProvider.now()
        val today = now.toLocalDateTime(timeZoneProvider.current()).date
        val existing = cycleRepository.getActiveCyclesOrdered().toMutableList()

        if (existing.isEmpty()) {
            val currentBounds = CutoffCalculator.cycleContaining(today, settings.cutoffConfig)
            val firstCycle = Cycle(
                id = CycleId(idGenerator.newId()),
                name = CutoffCalculator.formatCycleName(currentBounds),
                startDate = currentBounds.startDate,
                endDate = currentBounds.endDate,
                isManualOverride = false,
                state = CycleState.OPEN,
                status = EntityStatus.ACTIVE,
                version = 1,
                createdAt = now,
                updatedAt = now,
            )
            cycleRepository.insert(firstCycle)
            auditRecorder.record(
                AuditEntry(
                    id = idGenerator.newId(),
                    entityType = "CYCLE",
                    entityId = firstCycle.id.value,
                    action = AuditAction.CREATE,
                    oldValueJson = null,
                    newValueJson = """{"startDate":"${firstCycle.startDate}","endDate":"${firstCycle.endDate}"}""",
                    deviceId = settings.deviceId,
                    occurredAt = now,
                ),
            )
            existing.add(firstCycle)
        }

        // Asegurar cobertura hasta el ciclo siguiente al que contiene hoy
        val currentCycle = existing.firstOrNull { today in it.startDate..it.endDate } ?: existing.last()
        val hasNextAfterCurrent = existing.any { it.startDate > currentCycle.endDate }
        if (!hasNextAfterCurrent) {
            var lastEnd = existing.last().endDate
            // Si el último ciclo quedó en el pasado respecto a hoy, generar hasta cubrir hoy y uno más
            while (lastEnd < today || existing.none { it.startDate > currentCycle.endDate && today <= currentCycle.endDate }) {
                val nextBounds = CutoffCalculator.nextCycleBounds(lastEnd, settings.cutoffConfig)
                val nextCycle = Cycle(
                    id = CycleId(idGenerator.newId()),
                    name = CutoffCalculator.formatCycleName(nextBounds),
                    startDate = nextBounds.startDate,
                    endDate = nextBounds.endDate,
                    isManualOverride = false,
                    state = CycleState.OPEN,
                    status = EntityStatus.ACTIVE,
                    version = 1,
                    createdAt = now,
                    updatedAt = now,
                )
                cycleRepository.insert(nextCycle)
                auditRecorder.record(
                    AuditEntry(
                        id = idGenerator.newId(),
                        entityType = "CYCLE",
                        entityId = nextCycle.id.value,
                        action = AuditAction.CREATE,
                        oldValueJson = null,
                        newValueJson = """{"startDate":"${nextCycle.startDate}","endDate":"${nextCycle.endDate}"}""",
                        deviceId = settings.deviceId,
                        occurredAt = now,
                    ),
                )
                existing.add(nextCycle)
                lastEnd = nextCycle.endDate
                if (lastEnd > today && existing.any { it.startDate > today }) break
            }
        }

        AppResult.Success(existing)
    }
}

class AdjustCycleDatesUseCase(
    private val continuityService: CycleContinuityService,
    private val settingsRepository: CycleSettingsRepository,
) {
    suspend fun adjustEndDate(cycleId: CycleId, newEndDate: LocalDate): AppResult<Unit, DomainError> {
        val deviceId = settingsRepository.getCutoffSettings()?.deviceId ?: "local"
        return continuityService.adjustEndDate(cycleId, newEndDate, deviceId, markAsManualOverride = true)
    }

    suspend fun adjustStartDate(cycleId: CycleId, newStartDate: LocalDate): AppResult<Unit, DomainError> {
        val deviceId = settingsRepository.getCutoffSettings()?.deviceId ?: "local"
        return continuityService.adjustStartDate(cycleId, newStartDate, deviceId, markAsManualOverride = true)
    }
}

class CloseCycleUseCase(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: CycleSettingsRepository,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(cycleId: CycleId, force: Boolean = false): AppResult<Unit, DomainError> = transactionRunner.run {
        val cycle = cycleRepository.findById(cycleId)
            ?: return@run AppResult.Failure(DomainError.Validation("cycleId", "Cycle not found"))
        if (cycle.state == CycleState.CLOSED) {
            return@run AppResult.Failure(DomainError.CycleClosed)
        }

        val now = clockProvider.now()
        val today = now.toLocalDateTime(timeZoneProvider.current()).date
        if (!force && today <= cycle.endDate) {
            return@run AppResult.Failure(DomainError.Validation("cycleId", "Cycle has not ended yet; confirmation required"))
        }

        cycleRepository.close(cycle.id, cycle.version, now)
        val deviceId = settingsRepository.getCutoffSettings()?.deviceId ?: "local"
        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CYCLE",
                entityId = cycle.id.value,
                action = AuditAction.CLOSE,
                oldValueJson = """{"state":"OPEN"}""",
                newValueJson = """{"state":"CLOSED"}""",
                deviceId = deviceId,
                occurredAt = now,
            ),
        )
        AppResult.Success(Unit)
    }
}

class DeleteLastCycleUseCase(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: CycleSettingsRepository,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(cycleId: CycleId): AppResult<Unit, DomainError> = transactionRunner.run {
        val cycles = cycleRepository.getActiveCyclesOrdered()
        val last = cycles.lastOrNull()
            ?: return@run AppResult.Failure(DomainError.Validation("cycleId", "No active cycles"))
        if (last.id != cycleId) {
            return@run AppResult.Failure(DomainError.InvalidTransition)
        }
        if (last.state == CycleState.CLOSED) {
            return@run AppResult.Failure(DomainError.CycleClosed)
        }
        if (cycleRepository.hasActiveRecords(last.id)) {
            return@run AppResult.Failure(DomainError.InvalidTransition)
        }

        val now = clockProvider.now()
        cycleRepository.softDelete(last.id, last.version, now)
        val deviceId = settingsRepository.getCutoffSettings()?.deviceId ?: "local"
        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CYCLE",
                entityId = last.id.value,
                action = AuditAction.STATUS_CHANGE,
                oldValueJson = """{"status":"ACTIVE"}""",
                newValueJson = """{"status":"DELETED"}""",
                deviceId = deviceId,
                occurredAt = now,
            ),
        )
        AppResult.Success(Unit)
    }
}

class ChangeCutoffDayUseCase(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: CycleSettingsRepository,
    private val continuityService: CycleContinuityService,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(newConfig: CutoffConfig): AppResult<Unit, DomainError> = transactionRunner.run {
        val settings = settingsRepository.getCutoffSettings()
            ?: return@run AppResult.Failure(DomainError.Validation("settings", "Settings not initialized"))

        val now = clockProvider.now()
        val today = now.toLocalDateTime(timeZoneProvider.current()).date

        settingsRepository.updateCutoffSettings(newConfig, settings.version, now)

        // Solo reajusta ciclos futuros (startDate > today), OPEN y sin override manual
        val cycles = cycleRepository.getActiveCyclesOrdered()
        for (i in cycles.indices) {
            val cycle = cycles[i]
            if (cycle.startDate > today && cycle.state == CycleState.OPEN && !cycle.isManualOverride) {
                val prevEnd = if (i > 0) cycles[i - 1].endDate else null
                if (prevEnd != null) {
                    val recalculated = CutoffCalculator.nextCycleBounds(prevEnd, newConfig)
                    if (recalculated.endDate != cycle.endDate) {
                        val adjustResult = continuityService.adjustEndDate(
                            cycleId = cycle.id,
                            newEndDate = recalculated.endDate,
                            deviceId = settings.deviceId,
                            markAsManualOverride = false,
                        )
                        if (adjustResult is AppResult.Failure) {
                            return@run adjustResult
                        }
                    }
                }
            }
        }

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "APP_SETTINGS",
                entityId = "APP_SETTINGS",
                action = AuditAction.UPDATE,
                oldValueJson = """{"frequency":"${settings.cutoffConfig.frequency}","day1":${settings.cutoffConfig.day1},"day2":${settings.cutoffConfig.day2}}""",
                newValueJson = """{"frequency":"${newConfig.frequency}","day1":${newConfig.day1},"day2":${newConfig.day2}}""",
                deviceId = settings.deviceId,
                occurredAt = now,
            ),
        )

        AppResult.Success(Unit)
    }
}
