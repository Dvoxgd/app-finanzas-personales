package org.finanzaspersonales.core.database

import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.DomainErrorException

class SqlErrorMapper {

    private val errorCodeRegex = Regex("ERR_[A-Z_]+")

    fun map(throwable: Throwable): DomainError {
        if (throwable is DomainErrorException) return throwable.domainError

        val message = throwable.message.orEmpty()
        val match = errorCodeRegex.find(message)?.value

        return when (match) {
            "ERR_VERSION_CONFLICT" -> DomainError.ConcurrentModification
            "ERR_CYCLE_CLOSED" -> DomainError.CycleClosed
            "ERR_CYCLE_NOT_OPEN" -> DomainError.CycleNotOpen
            "ERR_CYCLE_OVERLAP" -> DomainError.ContinuityViolation("Cycle dates overlap")
            "ERR_CYCLE_HAS_ACTIVE_RECORDS" -> DomainError.InvalidTransition
            "ERR_CATEGORY_DEPTH" -> DomainError.CategoryDepthExceeded
            "ERR_CATEGORY_TYPE_MISMATCH", "ERR_TYPE_MISMATCH" -> DomainError.CategoryTypeMismatch
            "ERR_CATEGORY_TYPE_LOCKED" -> DomainError.CategoryTypeLocked
            "ERR_CATEGORY_NOT_ACTIVE", "ERR_BUDGET_CATEGORY_INVALID" -> DomainError.CategoryNotActive
            "ERR_PAYMENT_METHOD_NOT_ACTIVE" -> DomainError.PaymentMethodNotActive
            "ERR_CURRENCY_MISMATCH" -> DomainError.CurrencyMismatch
            "ERR_CURRENCY_LOCKED" -> DomainError.CurrencyLocked
            "ERR_PHYSICAL_DELETE_FORBIDDEN" -> DomainError.PhysicalDeleteForbidden
            "ERR_AUDIT_IMMUTABLE" -> DomainError.AuditImmutable
            "ERR_INVALID_TRANSITION" -> DomainError.InvalidTransition
            else -> DomainError.Unexpected(throwable)
        }
    }
}
