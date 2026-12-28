package org.finanzaspersonales.features.accounting.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import org.finanzaspersonales.core.common.AppResult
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
import org.finanzaspersonales.features.accounting.domain.usecase.CreateCategoryUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.CreatePaymentMethodUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdateCategoryStatusUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdatePaymentMethodStatusUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogUseCasesTest {

    private class FakeCategoryRepo : CategoryRepository {
        val items = linkedMapOf<CategoryId, Category>()
        var openBudgetsDeletedFor: CategoryId? = null
        override fun observeNonDeleted(): Flow<List<Category>> = MutableStateFlow(items.values.toList())
        override suspend fun findById(id: CategoryId): Category? = items[id]
        override suspend fun insert(category: Category) { items[category.id] = category }
        override suspend fun updateStatus(id: CategoryId, status: EntityStatus, expectedVersion: Int, updatedAt: Instant) {
            val c = items.getValue(id)
            items[id] = c.copy(status = status, version = c.version + 1, updatedAt = updatedAt)
            if (status == EntityStatus.DELETED) {
                items.values.filter { it.parentId == id }.forEach { child ->
                    items[child.id] = child.copy(status = EntityStatus.DELETED, version = child.version + 1)
                }
            }
        }
        override suspend fun softDeleteOpenCycleBudgets(categoryId: CategoryId, updatedAt: Instant) {
            openBudgetsDeletedFor = categoryId
        }
    }

    private class FakePaymentMethodRepo : PaymentMethodRepository {
        val items = linkedMapOf<PaymentMethodId, PaymentMethod>()
        override fun observeNonDeleted(): Flow<List<PaymentMethod>> = MutableStateFlow(items.values.toList())
        override suspend fun findById(id: PaymentMethodId): PaymentMethod? = items[id]
        override suspend fun insert(paymentMethod: PaymentMethod) { items[paymentMethod.id] = paymentMethod }
        override suspend fun updateStatus(id: PaymentMethodId, status: EntityStatus, expectedVersion: Int, updatedAt: Instant) {
            val p = items.getValue(id)
            items[id] = p.copy(status = status, version = p.version + 1, updatedAt = updatedAt)
        }
    }

    private val txRunner = object : TransactionRunner {
        override suspend fun <T> run(block: suspend () -> T): T = block()
    }
    private val audit = object : AuditRecorder {
        override suspend fun record(entry: AuditEntry) = Unit
    }
    private val clock = object : ClockProvider {
        override fun now(): Instant = Instant.parse("2026-12-28T18:00:00Z")
    }
    private val idGen = object : IdGenerator {
        private var n = 0
        override fun newId(): String = "cat-${++n}"
    }
    private val deviceProvider = object : AccountingDeviceProvider {
        override suspend fun getDeviceId(): String = "dev-1"
    }

    @Test
    fun `category enforces max 2 levels, matching parent type and cascade delete`() = runTest {
        val repo = FakeCategoryRepo()
        val create = CreateCategoryUseCase(repo, deviceProvider, txRunner, audit, clock, idGen)
        val updateStatus = UpdateCategoryStatusUseCase(repo, deviceProvider, txRunner, audit, clock, idGen)

        val parentRes = create("Hogar", TransactionType.EXPENSE)
        assertTrue(parentRes is AppResult.Success)
        val parentId = parentRes.value

        val wrongType = create("Salario", TransactionType.INCOME, parentId = parentId)
        assertEquals(AppResult.Failure(DomainError.CategoryTypeMismatch), wrongType)

        val childRes = create("Luz", TransactionType.EXPENSE, parentId = parentId)
        assertTrue(childRes is AppResult.Success)
        val childId = childRes.value

        val thirdLevel = create("Foco", TransactionType.EXPENSE, parentId = childId)
        assertEquals(AppResult.Failure(DomainError.CategoryDepthExceeded), thirdLevel)

        val deleteRes = updateStatus(parentId, EntityStatus.DELETED)
        assertTrue(deleteRes is AppResult.Success)
        assertEquals(EntityStatus.DELETED, repo.findById(childId)!!.status)
        assertEquals(parentId, repo.openBudgetsDeletedFor)
        assertEquals(AppResult.Failure(DomainError.InvalidTransition), updateStatus(parentId, EntityStatus.ACTIVE))
    }

    @Test
    fun `payment method DELETED status is terminal`() = runTest {
        val repo = FakePaymentMethodRepo()
        val create = CreatePaymentMethodUseCase(repo, deviceProvider, txRunner, audit, clock, idGen)
        val updateStatus = UpdatePaymentMethodStatusUseCase(repo, deviceProvider, txRunner, audit, clock, idGen)

        val pmId = (create("BCP Débito", PaymentMethodType.DEBIT) as AppResult.Success).value
        assertEquals(AppResult.Success(Unit), updateStatus(pmId, EntityStatus.INACTIVE))
        assertEquals(AppResult.Success(Unit), updateStatus(pmId, EntityStatus.DELETED))
        assertEquals(AppResult.Failure(DomainError.InvalidTransition), updateStatus(pmId, EntityStatus.ACTIVE))
    }
}
