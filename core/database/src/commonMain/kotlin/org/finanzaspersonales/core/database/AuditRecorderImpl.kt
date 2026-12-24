package org.finanzaspersonales.core.database

import org.finanzaspersonales.core.common.AuditEntry
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.database.generated.AppDatabase

class AuditRecorderImpl(
    private val database: AppDatabase,
) : AuditRecorder {
    override suspend fun record(entry: AuditEntry) {
        val timestamp = entry.occurredAt.toString()
        database.appDatabaseQueries.insertAuditLog(
            id = entry.id,
            entity_type = entry.entityType,
            entity_id = entry.entityId,
            action = entry.action.name,
            old_value = entry.oldValueJson,
            new_value = entry.newValueJson,
            device_id = entry.deviceId,
            occurred_at = timestamp,
            created_at = timestamp,
            updated_at = timestamp,
        )
    }
}
