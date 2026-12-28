package org.finanzaspersonales.features.accounting.domain.model

import kotlinx.datetime.Instant
import org.finanzaspersonales.core.model.CategoryId
import org.finanzaspersonales.core.model.EntityStatus
import org.finanzaspersonales.core.model.PaymentMethodId
import org.finanzaspersonales.core.model.PaymentMethodType
import org.finanzaspersonales.core.model.TransactionType

data class Category(
    val id: CategoryId,
    val parentId: CategoryId?,
    val name: String,
    val type: TransactionType,
    val icon: String,
    val colorHex: String,
    val status: EntityStatus,
    val version: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "Category name must not be blank" }
        require(id != parentId) { "Category cannot be its own parent" }
        require(HEX_REGEX.matches(colorHex)) { "Invalid hex color: $colorHex" }
    }

    companion object {
        val HEX_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
    }
}

data class PaymentMethod(
    val id: PaymentMethodId,
    val name: String,
    val type: PaymentMethodType,
    val status: EntityStatus,
    val version: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    init {
        require(name.isNotBlank()) { "PaymentMethod name must not be blank" }
    }
}
