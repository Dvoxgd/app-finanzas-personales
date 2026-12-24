package org.finanzaspersonales.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

interface ClockProvider {
    fun now(): Instant
}

interface TimeZoneProvider {
    fun current(): TimeZone
}

interface IdGenerator {
    fun newId(): String
}

interface CoroutineDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

enum class AuditAction {
    CREATE,
    UPDATE,
    STATUS_CHANGE,
    CLOSE,
    ADJUST,
    RESTORE,
    PURGE,
}

data class AuditEntry(
    val id: String,
    val entityType: String,
    val entityId: String,
    val action: AuditAction,
    val oldValueJson: String?,
    val newValueJson: String?,
    val deviceId: String,
    val occurredAt: Instant,
)

interface AuditRecorder {
    suspend fun record(entry: AuditEntry)
}
