package org.finanzaspersonales.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.withContext
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.database.generated.AppDatabase

data class LocalDiagnosticsSnapshot(
    val integrityCheckResult: String,
    val userVersion: Long,
    val encryptionMode: String,
    val currencyCode: String?,
    val cycleFrequency: String?,
    val activeCategoriesCount: Long,
    val activePaymentMethodsCount: Long,
    val auditLogsCount: Long,
)

class LocalDiagnosticsReader(
    private val driver: SqlDriver,
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
    private val isEncrypted: Boolean = false,
) {
    suspend fun read(): LocalDiagnosticsSnapshot = withContext(dispatchers.io) {
        val integrity = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA integrity_check;",
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getString(0) ?: "unknown" else "unknown"
                QueryResult.Value(value)
            },
            parameters = 0,
        ).value

        val userVersion = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(value)
            },
            parameters = 0,
        ).value

        val queries = database.appDatabaseQueries
        val settings = queries.selectAppSettings().executeAsOneOrNull()

        LocalDiagnosticsSnapshot(
            integrityCheckResult = integrity,
            userVersion = userVersion,
            encryptionMode = if (isEncrypted) "SQLCipher AES-256" else "SQLite Local (Dev)",
            currencyCode = settings?.default_currency_code,
            cycleFrequency = settings?.cycle_frequency,
            activeCategoriesCount = queries.countActiveCategories().executeAsOne(),
            activePaymentMethodsCount = queries.countActivePaymentMethods().executeAsOne(),
            auditLogsCount = queries.countAuditLogs().executeAsOne(),
        )
    }
}
