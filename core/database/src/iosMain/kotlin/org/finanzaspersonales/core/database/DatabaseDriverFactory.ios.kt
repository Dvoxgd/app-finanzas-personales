package org.finanzaspersonales.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.finanzaspersonales.core.database.generated.AppDatabase

actual class DatabaseDriverFactory {
    actual fun createDriver(dbName: String, passphraseHex: String?): SqlDriver {
        val driver = NativeSqliteDriver(
            schema = AppDatabase.Schema,
            name = dbName,
        )
        applyRequiredPragmas(driver, passphraseHex)
        return driver
    }
}
