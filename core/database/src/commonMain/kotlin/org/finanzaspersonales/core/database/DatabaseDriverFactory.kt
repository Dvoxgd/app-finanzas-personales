package org.finanzaspersonales.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

expect class DatabaseDriverFactory {
    fun createDriver(dbName: String = "finanzas.db", passphraseHex: String? = null): SqlDriver
}

/**
 * Aplica los PRAGMAs obligatorios al abrir la conexión, siempre fuera de transacción.
 * Usa executeQuery porque en Android SQLite los PRAGMA que devuelven valor (WAL, busy_timeout, etc.)
 * requieren rawQuery/query en lugar de executeUpdateDelete.
 */
fun applyRequiredPragmas(driver: SqlDriver, passphraseHex: String? = null) {
    if (!passphraseHex.isNullOrBlank()) {
        driver.executePragma("PRAGMA key = \"x'$passphraseHex'\";")
    }
    driver.executePragma("PRAGMA foreign_keys = ON;")
    driver.executePragma("PRAGMA journal_mode = WAL;")
    driver.executePragma("PRAGMA synchronous = NORMAL;")
    driver.executePragma("PRAGMA secure_delete = ON;")
    driver.executePragma("PRAGMA busy_timeout = 5000;")
}

private fun SqlDriver.executePragma(sql: String) {
    executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            cursor.next()
            QueryResult.Value(Unit)
        },
        parameters = 0,
    )
}
