package org.finanzaspersonales.features.cycle.domain.service

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.AuditAction
import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.model.CycleId
import org.finanzaspersonales.core.model.CycleState
import org.finanzaspersonales.features.cycle.domain.model.ContinuityViolation
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository

/**
 * Único punto autorizado para modificar fechas de ciclos garantizando continuidad sin huecos ni solapes.
 */
class CycleContinuityService(
    private val cycleRepository: CycleRepository,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {

    suspend fun verifyContinuity(): List<ContinuityViolation> {
        val cycles = cycleRepository.getActiveCyclesOrdered()
        if (cycles.size < 2) return emptyList()

        val violations = mutableListOf<ContinuityViolation>()
        for (i in 0 until cycles.lastIndex) {
            val current = cycles[i]
            val next = cycles[i + 1]
            val expectedStart = current.endDate.plus(1, DateTimeUnit.DAY)
            if (next.startDate != expectedStart) {
                violations.add(
                    ContinuityViolation(
                        previousCycleId = current.id,
                        nextCycleId = next.id,
                        expectedNextStart = expectedStart,
                        actualNextStart = next.startDate,
                    ),
                )
            }
        }
        return violations
    }

    suspend fun adjustEndDate(
        cycleId: CycleId,
        newEndDate: LocalDate,
        deviceId: String,
        markAsManualOverride: Boolean = true,
    ): AppResult<Unit, DomainError> = transactionRunner.run {
        val cycles = cycleRepository.getActiveCyclesOrdered()
        val index = cycles.indexOfFirst { it.id == cycleId }
        if (index == -1) {
            return@run AppResult.Failure(DomainError.Validation("cycleId", "Cycle not found"))
        }

        val current = cycles[index]
        if (current.state == CycleState.CLOSED) {
            return@run AppResult.Failure(DomainError.CycleClosed)
        }
        if (newEndDate < current.startDate) {
            return@run AppResult.Failure(DomainError.Validation("endDate", "endDate must be >= startDate"))
        }

        val now = clockProvider.now()
        val next = cycles.getOrNull(index + 1)

        if (next != null) {
            if (next.state == CycleState.CLOSED) {
                return@run AppResult.Failure(DomainError.AdjacentCycleClosed)
            }
            val nextNewStart = newEndDate.plus(1, DateTimeUnit.DAY)
            if (nextNewStart > next.endDate) {
                return@run AppResult.Failure(DomainError.Validation("endDate", "Adjacent cycle cannot become empty"))
            }

            // Orden de UPDATE para no violar trg_cycles_no_overlap_update:
            // Al acortar el fin: primero current, luego next. Al extender: primero next, luego current.
            if (newEndDate <= current.endDate) {
                cycleRepository.updateDates(current.id, current.startDate, newEndDate, markAsManualOverride, current.version, now)
                cycleRepository.updateDates(next.id, nextNewStart, next.endDate, markAsManualOverride, next.version, now)
            } else {
                cycleRepository.updateDates(next.id, nextNewStart, next.endDate, markAsManualOverride, next.version, now)
                cycleRepository.updateDates(current.id, current.startDate, newEndDate, markAsManualOverride, current.version, now)
            }
        } else {
            cycleRepository.updateDates(current.id, current.startDate, newEndDate, markAsManualOverride, current.version, now)
        }

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CYCLE",
                entityId = current.id.value,
                action = AuditAction.UPDATE,
                oldValueJson = """{"endDate":"${current.endDate}"}""",
                newValueJson = """{"endDate":"$newEndDate"}""",
                deviceId = deviceId,
                occurredAt = now,
            ),
        )

        AppResult.Success(Unit)
    }

    suspend fun adjustStartDate(
        cycleId: CycleId,
        newStartDate: LocalDate,
        deviceId: String,
        markAsManualOverride: Boolean = true,
    ): AppResult<Unit, DomainError> = transactionRunner.run {
        val cycles = cycleRepository.getActiveCyclesOrdered()
        val index = cycles.indexOfFirst { it.id == cycleId }
        if (index == -1) {
            return@run AppResult.Failure(DomainError.Validation("cycleId", "Cycle not found"))
        }

        val current = cycles[index]
        if (current.state == CycleState.CLOSED) {
            return@run AppResult.Failure(DomainError.CycleClosed)
        }
        if (newStartDate > current.endDate) {
            return@run AppResult.Failure(DomainError.Validation("startDate", "startDate must be <= endDate"))
        }

        val now = clockProvider.now()
        val previous = if (index > 0) cycles[index - 1] else null

        if (previous != null) {
            if (previous.state == CycleState.CLOSED) {
                return@run AppResult.Failure(DomainError.AdjacentCycleClosed)
            }
            val prevNewEnd = newStartDate.minus(1, DateTimeUnit.DAY)
            if (prevNewEnd < previous.startDate) {
                return@run AppResult.Failure(DomainError.Validation("startDate", "Previous cycle cannot become empty"))
            }

            if (newStartDate >= current.startDate) {
                cycleRepository.updateDates(current.id, newStartDate, current.endDate, markAsManualOverride, current.version, now)
                cycleRepository.updateDates(previous.id, previous.startDate, prevNewEnd, markAsManualOverride, previous.version, now)
            } else {
                cycleRepository.updateDates(previous.id, previous.startDate, prevNewEnd, markAsManualOverride, previous.version, now)
                cycleRepository.updateDates(current.id, newStartDate, current.endDate, markAsManualOverride, current.version, now)
            }
        } else {
            cycleRepository.updateDates(current.id, newStartDate, current.endDate, markAsManualOverride, current.version, now)
        }

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CYCLE",
                entityId = current.id.value,
                action = AuditAction.UPDATE,
                oldValueJson = """{"startDate":"${current.startDate}"}""",
                newValueJson = """{"startDate":"$newStartDate"}""",
                deviceId = deviceId,
                occurredAt = now,
            ),
        )

        AppResult.Success(Unit)
    }
}
