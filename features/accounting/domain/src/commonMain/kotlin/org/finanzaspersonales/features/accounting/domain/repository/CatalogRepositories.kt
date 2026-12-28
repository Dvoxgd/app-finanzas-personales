package org.finanzaspersonales.features.accounting.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Instant
import org.finanzaspersonales.core.model.CategoryId
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.core.model.PaymentMethodId
import org.finanzaspersonales.features.accounting.domain.model.Category
import org.finanzaspersonales.features.accounting.domain.model.PaymentMethod

interface CategoryRepository {
    fun observeNonDeleted(): Flow<List<Category>>
    suspend fun findById(id: CategoryId): Category?
    suspend fun insert(category: Category)
    suspend fun updateStatus(id: CategoryId, status: EntityStatus, expectedVersion: Int, updatedAt: Instant)
    suspend fun softDeleteOpenCycleBudgets(categoryId: CategoryId, updatedAt: Instant)
}

interface PaymentMethodRepository {
    fun observeNonDeleted(): Flow<List<PaymentMethod>>
    suspend fun findById(id: PaymentMethodId): PaymentMethod?
    suspend fun insert(paymentMethod: PaymentMethod)
    suspend fun updateStatus(id: PaymentMethodId, status: EntityStatus, expectedVersion: Int, updatedAt: Instant)
}

interface AccountingDeviceProvider {
    suspend fun getDeviceId(): String
}
