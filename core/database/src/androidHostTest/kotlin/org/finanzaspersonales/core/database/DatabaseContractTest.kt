package org.finanzaspersonales.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.common.DomainError
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.model.CurrencyCode
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.core.model.CutoffConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DatabaseContractTest {

    private class FakeClockProvider(
        private val now: Instant = Instant.parse("2026-12-24T15:00:00Z"),
    ) : ClockProvider {
        override fun now(): Instant = now
    }

    private class FakeIdGenerator : IdGenerator {
        private var counter = 0
        override fun newId(): String {
            counter += 1
            return "01940000-0000-7000-8000-${counter.toString().padStart(12, '0')}"
        }
    }

    private val testDispatchers = object : CoroutineDispatchers {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private fun createInMemoryDb(): Pair<JdbcSqliteDriver, AppDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        return driver to AppDatabase(driver)
    }

    @Test
    fun `SeedDefaultsUseCase is idempotent and creates audit log entry`() = runTest {
        val (driver, db) = createInMemoryDb()
        val mapper = SqlErrorMapper()
        val txRunner = TransactionRunnerImpl(db, testDispatchers, mapper)
        val audit = AuditRecorderImpl(db)
        val seed = SeedDefaultsUseCase(db, txRunner, audit, FakeClockProvider(), FakeIdGenerator())

        val first = seed(CurrencyCode.PEN, CutoffConfig(CycleFrequency.SEMIMONTHLY, 13, 24), "dev-1")
        assertTrue(first is AppResult.Success)

        val second = seed(CurrencyCode.USD, CutoffConfig(CycleFrequency.MONTHLY, 1), "dev-1")
        assertTrue(second is AppResult.Success)

        val settings = db.appDatabaseQueries.selectAppSettings().executeAsOne()
        assertEquals("PEN", settings.default_currency_code)
        assertEquals("SEMIMONTHLY", settings.cycle_frequency)
        assertEquals(13L, settings.billing_cutoff_day)
        assertEquals(24L, settings.billing_cutoff_day_2)
        assertEquals(2L, db.appDatabaseQueries.countActivePaymentMethods().executeAsOne())
        assertEquals(5L, db.appDatabaseQueries.countActiveCategories().executeAsOne())
        assertEquals(1L, db.appDatabaseQueries.countAuditLogs().executeAsOne())

        val diag = LocalDiagnosticsReader(driver, db, testDispatchers, isEncrypted = false).read()
        assertEquals("ok", diag.integrityCheckResult)
        assertEquals("PEN", diag.currencyCode)
    }

    @Test
    fun `TransactionRunner rolls back on failure and supports nested blocks`() = runTest {
        val (_, db) = createInMemoryDb()
        val mapper = SqlErrorMapper()
        val txRunner = TransactionRunnerImpl(db, testDispatchers, mapper)

        val failureResult = txRunner.run {
            db.appDatabaseQueries.insertPaymentMethod("pm-1", "Yape", "OTHER", "2026-12-24T00:00:00Z", "2026-12-24T00:00:00Z")
            AppResult.Failure(DomainError.Validation("test", "force rollback"))
        }
        assertTrue(failureResult is AppResult.Failure)
        assertEquals(0L, db.appDatabaseQueries.countActivePaymentMethods().executeAsOne())

        val nestedResult = txRunner.run {
            txRunner.run {
                db.appDatabaseQueries.insertPaymentMethod("pm-2", "Plin", "OTHER", "2026-12-24T00:00:00Z", "2026-12-24T00:00:00Z")
            }
            AppResult.Success(Unit)
        }
        assertTrue(nestedResult is AppResult.Success)
        assertEquals(1L, db.appDatabaseQueries.countActivePaymentMethods().executeAsOne())
    }

    @Test
    fun `triggers enforce physical delete prohibition, audit immutability, version conflict, cycle closed, category depth and currency mismatch`() = runTest {
        val (driver, db) = createInMemoryDb()
        val mapper = SqlErrorMapper()
        val txRunner = TransactionRunnerImpl(db, testDispatchers, mapper)
        val audit = AuditRecorderImpl(db)
        SeedDefaultsUseCase(db, txRunner, audit, FakeClockProvider(), FakeIdGenerator())(
            CurrencyCode.PEN,
            CutoffConfig(CycleFrequency.MONTHLY, 24),
            "dev-1",
        )

        // 1. ERR_PHYSICAL_DELETE_FORBIDDEN
        val delErr = assertFailsWith<Exception> {
            driver.execute(null, "DELETE FROM payment_methods;", 0)
        }
        assertEquals(DomainError.PhysicalDeleteForbidden, mapper.map(delErr))

        // 2. ERR_AUDIT_IMMUTABLE
        val auditErr = assertFailsWith<Exception> {
            driver.execute(null, "UPDATE audit_log SET action = 'PURGE';", 0)
        }
        assertEquals(DomainError.AuditImmutable, mapper.map(auditErr))

        // 3. ERR_VERSION_CONFLICT
        val verErr = assertFailsWith<Exception> {
            driver.execute(null, "UPDATE payment_methods SET name = 'X', version = 1;", 0)
        }
        assertEquals(DomainError.ConcurrentModification, mapper.map(verErr))

        // 4. ERR_CATEGORY_DEPTH (> 2 levels)
        driver.execute(null, "INSERT INTO categories VALUES ('cat-p', NULL, 'Padre', 'EXPENSE', 'ic', '#112233', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)
        driver.execute(null, "INSERT INTO categories VALUES ('cat-c', 'cat-p', 'Hija', 'EXPENSE', 'ic', '#112233', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)
        val depthErr = assertFailsWith<Exception> {
            driver.execute(null, "INSERT INTO categories VALUES ('cat-gc', 'cat-c', 'Nieta', 'EXPENSE', 'ic', '#112233', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)
        }
        assertEquals(DomainError.CategoryDepthExceeded, mapper.map(depthErr))

        // 5. ERR_CATEGORY_TYPE_MISMATCH
        val typeErr = assertFailsWith<Exception> {
            driver.execute(null, "INSERT INTO categories VALUES ('cat-bad', 'cat-p', 'Mala', 'INCOME', 'ic', '#112233', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)
        }
        assertEquals(DomainError.CategoryTypeMismatch, mapper.map(typeErr))

        // 6. ERR_CYCLE_CLOSED + ERR_CURRENCY_MISMATCH
        driver.execute(null, "INSERT INTO cycles VALUES ('cyc-1', 'Dic', '2026-11-24', '2026-12-23', 0, 'OPEN', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)
        driver.execute(null, "INSERT INTO payment_methods VALUES ('pm-ok', 'Efectivo2', 'CASH', 'ACTIVE', 1, '2026-12-24T00:00:00Z', '2026-12-24T00:00:00Z');", 0)

        val currErr = assertFailsWith<Exception> {
            driver.execute(null, "INSERT INTO transactions VALUES ('tx-1', 'cyc-1', 'cat-p', 'pm-ok', 'EXPENSE', 1000, 'USD', '2026-12-01T12:00:00Z', 'America/Lima', '2026-12-01', NULL, NULL, 'ACTIVE', 1, '2026-12-01T12:00:00Z', '2026-12-01T12:00:00Z');", 0)
        }
        assertEquals(DomainError.CurrencyMismatch, mapper.map(currErr))

        // Close cycle and try inserting
        driver.execute(null, "UPDATE cycles SET state = 'CLOSED', version = 2 WHERE id = 'cyc-1';", 0)
        val closedErr = assertFailsWith<Exception> {
            driver.execute(null, "UPDATE cycles SET name = 'Edit', version = 3 WHERE id = 'cyc-1';", 0)
        }
        assertEquals(DomainError.CycleClosed, mapper.map(closedErr))
    }
}
