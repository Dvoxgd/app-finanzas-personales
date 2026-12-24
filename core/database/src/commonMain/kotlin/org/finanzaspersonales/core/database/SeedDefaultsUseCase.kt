package org.finanzaspersonales.core.database

import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.AuditAction
import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.model.CurrencyCode
import org.finanzaspersonales.core.model.CutoffConfig

class SeedDefaultsUseCase(
    private val database: AppDatabase,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        currency: CurrencyCode,
        cutoffConfig: CutoffConfig,
        deviceId: String,
    ): AppResult<Unit, DomainError> = transactionRunner.run {
        val queries = database.appDatabaseQueries
        val existingSettings = queries.selectAppSettings().executeAsOneOrNull()
        if (existingSettings != null) {
            return@run AppResult.Success(Unit)
        }

        val now = clockProvider.now()
        val nowIso = now.toString()

        queries.insertAppSettings(
            cycle_frequency = cutoffConfig.frequency.name,
            billing_cutoff_day = cutoffConfig.day1.toLong(),
            billing_cutoff_day_2 = cutoffConfig.day2?.toLong(),
            default_currency_code = currency.isoCode,
            device_id = deviceId,
            created_at = nowIso,
            updated_at = nowIso,
        )

        if (queries.countActivePaymentMethods().executeAsOne() == 0L) {
            queries.insertPaymentMethod(idGenerator.newId(), "Efectivo", "CASH", nowIso, nowIso)
            queries.insertPaymentMethod(idGenerator.newId(), "Otro", "OTHER", nowIso, nowIso)
        }

        if (queries.countActiveCategories().executeAsOne() == 0L) {
            // Categorías de sistema para ajustes (D-13)
            queries.insertCategory(idGenerator.newId(), null, "Ajuste (Ingreso)", "INCOME", "tune", "#2E7D32", nowIso, nowIso)
            queries.insertCategory(idGenerator.newId(), null, "Ajuste (Gasto)", "EXPENSE", "tune", "#C62828", nowIso, nowIso)
            // Set básico inicial
            queries.insertCategory(idGenerator.newId(), null, "Salario / Ingresos", "INCOME", "payments", "#1565C0", nowIso, nowIso)
            queries.insertCategory(idGenerator.newId(), null, "Alimentación", "EXPENSE", "restaurant", "#EF6C00", nowIso, nowIso)
            queries.insertCategory(idGenerator.newId(), null, "Transporte", "EXPENSE", "directions_bus", "#6A1B9A", nowIso, nowIso)
        }

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "APP_SETTINGS",
                entityId = "APP_SETTINGS",
                action = AuditAction.CREATE,
                oldValueJson = null,
                newValueJson = """{"currency":"${currency.isoCode}","frequency":"${cutoffConfig.frequency.name}","day1":${cutoffConfig.day1},"day2":${cutoffConfig.day2}}""",
                deviceId = deviceId,
                occurredAt = now,
            ),
        )

        AppResult.Success(Unit)
    }
}
