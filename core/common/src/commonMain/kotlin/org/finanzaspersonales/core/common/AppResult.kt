package org.finanzaspersonales.core.common

sealed interface AppResult<out T, out E> {
    data class Success<T>(val value: T) : AppResult<T, Nothing>
    data class Failure<E>(val error: E) : AppResult<Nothing, E>
}

sealed interface DomainError {
    data object ConcurrentModification : DomainError
    data object CycleClosed : DomainError
    data object CycleNotOpen : DomainError
    data object AdjacentCycleClosed : DomainError
    data class ContinuityViolation(val details: String) : DomainError
    data object CategoryDepthExceeded : DomainError
    data object CategoryTypeMismatch : DomainError
    data object CategoryTypeLocked : DomainError
    data object CategoryNotActive : DomainError
    data object PaymentMethodNotActive : DomainError
    data object CurrencyMismatch : DomainError
    data object CurrencyLocked : DomainError
    data object InvalidTransition : DomainError
    data object PhysicalDeleteForbidden : DomainError
    data object AuditImmutable : DomainError
    data object MoneyOverflow : DomainError
    data class Validation(val field: String, val reason: String) : DomainError
    data class Unexpected(val cause: Throwable) : DomainError
}

class DomainErrorException(val domainError: DomainError) : RuntimeException(domainError.toString())
