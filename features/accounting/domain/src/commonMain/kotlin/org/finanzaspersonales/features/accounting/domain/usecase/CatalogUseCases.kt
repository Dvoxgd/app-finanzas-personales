package org.finanzaspersonales.features.accounting.domain.usecase

import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.AuditAction
import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.model.CategoryId
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.core.model.PaymentMethodId
import org.finanzaspersonales.core.model.PaymentMethodType
import org.finanzaspersonales.core.model.TransactionType
import org.finanzaspersonales.features.accounting.domain.model.Category
import org.finanzaspersonales.features.accounting.domain.model.PaymentMethod
import org.finanzaspersonales.features.accounting.domain.repository.AccountingDeviceProvider
import org.finanzaspersonales.features.accounting.domain.repository.CategoryRepository
import org.finanzaspersonales.features.accounting.domain.repository.PaymentMethodRepository

class CreateCategoryUseCase(
    private val categoryRepository: CategoryRepository,
    private val deviceProvider: AccountingDeviceProvider,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        name: String,
        type: TransactionType,
        parentId: CategoryId? = null,
        icon: String = "category",
        colorHex: String = "#1E88E5",
    ): AppResult<CategoryId, DomainError> = transactionRunner.run {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return@run AppResult.Failure(DomainError.Validation("name", "El nombre es obligatorio"))
        }
        if (!Category.HEX_REGEX.matches(colorHex)) {
            return@run AppResult.Failure(DomainError.Validation("colorHex", "Color hexadecimal inválido"))
        }

        if (parentId != null) {
            val parent = categoryRepository.findById(parentId)
                ?: return@run AppResult.Failure(DomainError.Validation("parentId", "Categoría padre no encontrada"))
            if (parent.status == EntityStatus.DELETED) {
                return@run AppResult.Failure(DomainError.CategoryNotActive)
            }
            if (parent.parentId != null) {
                return@run AppResult.Failure(DomainError.CategoryDepthExceeded)
            }
            if (parent.type != type) {
                return@run AppResult.Failure(DomainError.CategoryTypeMismatch)
            }
        }

        val now = clockProvider.now()
        val id = CategoryId(idGenerator.newId())
        val category = Category(
            id = id,
            parentId = parentId,
            name = trimmedName,
            type = type,
            icon = icon,
            colorHex = colorHex,
            status = EntityStatus.ACTIVE,
            version = 1,
            createdAt = now,
            updatedAt = now,
        )
        categoryRepository.insert(category)

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CATEGORY",
                entityId = id.value,
                action = AuditAction.CREATE,
                oldValueJson = null,
                newValueJson = """{"name":"$trimmedName","type":"${type.name}","parentId":"${parentId?.value}"}""",
                deviceId = deviceProvider.getDeviceId(),
                occurredAt = now,
            ),
        )
        AppResult.Success(id)
    }
}

class UpdateCategoryStatusUseCase(
    private val categoryRepository: CategoryRepository,
    private val deviceProvider: AccountingDeviceProvider,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        categoryId: CategoryId,
        targetStatus: EntityStatus,
    ): AppResult<Unit, DomainError> = transactionRunner.run {
        val current = categoryRepository.findById(categoryId)
            ?: return@run AppResult.Failure(DomainError.Validation("categoryId", "Categoría no encontrada"))
        if (current.status == EntityStatus.DELETED) {
            return@run AppResult.Failure(DomainError.InvalidTransition)
        }
        if (current.status == targetStatus) {
            return@run AppResult.Success(Unit)
        }

        val now = clockProvider.now()
        categoryRepository.updateStatus(current.id, targetStatus, current.version, now)
        if (targetStatus == EntityStatus.DELETED) {
            // El trigger SQLite hace cascada a subcategorías; aquí limpiamos presupuestos en ciclos OPEN
            categoryRepository.softDeleteOpenCycleBudgets(current.id, now)
        }

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "CATEGORY",
                entityId = current.id.value,
                action = AuditAction.STATUS_CHANGE,
                oldValueJson = """{"status":"${current.status.name}"}""",
                newValueJson = """{"status":"${targetStatus.name}"}""",
                deviceId = deviceProvider.getDeviceId(),
                occurredAt = now,
            ),
        )
        AppResult.Success(Unit)
    }
}

class CreatePaymentMethodUseCase(
    private val paymentMethodRepository: PaymentMethodRepository,
    private val deviceProvider: AccountingDeviceProvider,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        name: String,
        type: PaymentMethodType,
    ): AppResult<PaymentMethodId, DomainError> = transactionRunner.run {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return@run AppResult.Failure(DomainError.Validation("name", "El nombre es obligatorio"))
        }

        val now = clockProvider.now()
        val id = PaymentMethodId(idGenerator.newId())
        val pm = PaymentMethod(
            id = id,
            name = trimmed,
            type = type,
            status = EntityStatus.ACTIVE,
            version = 1,
            createdAt = now,
            updatedAt = now,
        )
        paymentMethodRepository.insert(pm)

        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "PAYMENT_METHOD",
                entityId = id.value,
                action = AuditAction.CREATE,
                oldValueJson = null,
                newValueJson = """{"name":"$trimmed","type":"${type.name}"}""",
                deviceId = deviceProvider.getDeviceId(),
                occurredAt = now,
            ),
        )
        AppResult.Success(id)
    }
}

class UpdatePaymentMethodStatusUseCase(
    private val paymentMethodRepository: PaymentMethodRepository,
    private val deviceProvider: AccountingDeviceProvider,
    private val transactionRunner: TransactionRunner,
    private val auditRecorder: AuditRecorder,
    private val clockProvider: ClockProvider,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(
        paymentMethodId: PaymentMethodId,
        targetStatus: EntityStatus,
    ): AppResult<Unit, DomainError> = transactionRunner.run {
        val current = paymentMethodRepository.findById(paymentMethodId)
            ?: return@run AppResult.Failure(DomainError.Validation("paymentMethodId", "Medio de pago no encontrado"))
        if (current.status == EntityStatus.DELETED) {
            return@run AppResult.Failure(DomainError.InvalidTransition)
        }
        if (current.status == targetStatus) {
            return@run AppResult.Success(Unit)
        }

        val now = clockProvider.now()
        paymentMethodRepository.updateStatus(current.id, targetStatus, current.version, now)
        auditRecorder.record(
            AuditEntry(
                id = idGenerator.newId(),
                entityType = "PAYMENT_METHOD",
                entityId = current.id.value,
                action = AuditAction.STATUS_CHANGE,
                oldValueJson = """{"status":"${current.status.name}"}""",
                newValueJson = """{"status":"${targetStatus.name}"}""",
                deviceId = deviceProvider.getDeviceId(),
                occurredAt = now,
            ),
        )
        AppResult.Success(Unit)
    }
}
