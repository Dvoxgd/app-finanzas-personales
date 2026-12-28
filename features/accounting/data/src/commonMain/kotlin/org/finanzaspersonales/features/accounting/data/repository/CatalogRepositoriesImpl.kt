package org.finanzaspersonales.features.accounting.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.database.generated.Categories
import org.finanzaspersonales.core.database.generated.Payment_methods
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

fun Categories.toDomain(): Category = Category(
    id = CategoryId(id),
    parentId = parent_id?.let(::CategoryId),
    name = name,
    type = TransactionType.valueOf(type),
    icon = icon,
    colorHex = color_hex,
    status = EntityStatus.valueOf(status),
    version = version.toInt(),
    createdAt = Instant.parse(created_at),
    updatedAt = Instant.parse(updated_at),
)

fun Payment_methods.toDomain(): PaymentMethod = PaymentMethod(
    id = PaymentMethodId(id),
    name = name,
    type = PaymentMethodType.valueOf(type),
    status = EntityStatus.valueOf(status),
    version = version.toInt(),
    createdAt = Instant.parse(created_at),
    updatedAt = Instant.parse(updated_at),
)

class CategoryRepositoryImpl(
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
) : CategoryRepository {

    override fun observeNonDeleted(): Flow<List<Category>> =
        database.categoryQueries.selectNonDeletedCategories()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: CategoryId): Category? =
        database.categoryQueries.selectCategoryById(id.value).executeAsOneOrNull()?.toDomain()

    override suspend fun insert(category: Category) {
        database.appDatabaseQueries.insertCategory(
            id = category.id.value,
            parent_id = category.parentId?.value,
            name = category.name,
            type = category.type.name,
            icon = category.icon,
            color_hex = category.colorHex,
            created_at = category.createdAt.toString(),
            updated_at = category.updatedAt.toString(),
        )
    }

    override suspend fun updateStatus(
        id: CategoryId,
        status: EntityStatus,
        expectedVersion: Int,
        updatedAt: Instant,
    ) {
        database.categoryQueries.updateCategoryStatus(
            status = status.name,
            updated_at = updatedAt.toString(),
            id = id.value,
            version = expectedVersion.toLong(),
        )
    }

    override suspend fun softDeleteOpenCycleBudgets(categoryId: CategoryId, updatedAt: Instant) {
        database.categoryQueries.softDeleteOpenCycleBudgetsForCategoryAndChildren(
            updated_at = updatedAt.toString(),
            id = categoryId.value,
            parent_id = categoryId.value,
        )
    }
}

class PaymentMethodRepositoryImpl(
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
) : PaymentMethodRepository {

    override fun observeNonDeleted(): Flow<List<PaymentMethod>> =
        database.paymentMethodQueries.selectNonDeletedPaymentMethods()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: PaymentMethodId): PaymentMethod? =
        database.paymentMethodQueries.selectPaymentMethodById(id.value).executeAsOneOrNull()?.toDomain()

    override suspend fun insert(paymentMethod: PaymentMethod) {
        database.appDatabaseQueries.insertPaymentMethod(
            id = paymentMethod.id.value,
            name = paymentMethod.name,
            type = paymentMethod.type.name,
            created_at = paymentMethod.createdAt.toString(),
            updated_at = paymentMethod.updatedAt.toString(),
        )
    }

    override suspend fun updateStatus(
        id: PaymentMethodId,
        status: EntityStatus,
        expectedVersion: Int,
        updatedAt: Instant,
    ) {
        database.paymentMethodQueries.updatePaymentMethodStatus(
            status = status.name,
            updated_at = updatedAt.toString(),
            id = id.value,
            version = expectedVersion.toLong(),
        )
    }
}

class AccountingDeviceProviderImpl(
    private val database: AppDatabase,
) : AccountingDeviceProvider {
    override suspend fun getDeviceId(): String =
        database.appDatabaseQueries.selectAppSettings().executeAsOneOrNull()?.device_id ?: "local"
}
