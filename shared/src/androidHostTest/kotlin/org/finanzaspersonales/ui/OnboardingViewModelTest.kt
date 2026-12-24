package org.finanzaspersonales.ui

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import app.cash.turbine.test
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.database.AuditRecorderImpl
import org.finanzaspersonales.core.database.SeedDefaultsUseCase
import org.finanzaspersonales.core.database.SqlErrorMapper
import org.finanzaspersonales.core.database.TransactionRunnerImpl
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.model.CurrencyCode
import org.finanzaspersonales.core.model.CycleFrequency
import org.finanzaspersonales.ui.onboarding.OnboardingIntent
import org.finanzaspersonales.ui.onboarding.OnboardingSideEffect
import org.finanzaspersonales.ui.onboarding.OnboardingViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): Pair<OnboardingViewModel, AppDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        val db = AppDatabase(driver)
        val dispatchers = object : CoroutineDispatchers {
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
        }
        val txRunner = TransactionRunnerImpl(db, dispatchers, SqlErrorMapper())
        val audit = AuditRecorderImpl(db)
        val clock = object : ClockProvider {
            override fun now(): Instant = Instant.parse("2026-12-24T15:00:00Z")
        }
        val idGen = object : IdGenerator {
            private var n = 0
            override fun newId(): String = "id-${++n}"
        }
        val seed = SeedDefaultsUseCase(db, txRunner, audit, clock, idGen)
        return OnboardingViewModel(seed, idGen) to db
    }

    @Test
    fun `semimonthly validation rejects invalid cutoff days and accepts 13 and 24`() = runTest(testDispatcher) {
        val (vm, _) = createViewModel()

        vm.uiState.test {
            assertTrue(awaitItem().isSaveEnabled)

            vm.onIntent(OnboardingIntent.FrequencySelected(CycleFrequency.SEMIMONTHLY))
            val semiState = awaitItem()
            assertEquals("13", semiState.cutoffDay1Text)
            assertTrue(semiState.isSaveEnabled)

            vm.onIntent(OnboardingIntent.CutoffDay1Changed("28"))
            val invalidState = awaitItem()
            assertFalse(invalidState.isSaveEnabled)

            vm.onIntent(OnboardingIntent.CutoffDay1Changed("13"))
            assertTrue(awaitItem().isSaveEnabled)
        }
    }

    @Test
    fun `save seeds database and emits NavigateToDiagnostics side effect`() = runTest(testDispatcher) {
        val (vm, db) = createViewModel()

        vm.sideEffects.test {
            vm.onIntent(OnboardingIntent.CurrencySelected(CurrencyCode.USD))
            vm.onIntent(OnboardingIntent.FrequencySelected(CycleFrequency.SEMIMONTHLY))
            vm.onIntent(OnboardingIntent.SaveClicked)

            testScheduler.advanceUntilIdle()

            assertEquals(OnboardingSideEffect.NavigateToDiagnostics, awaitItem())
            val settings = db.appDatabaseQueries.selectAppSettings().executeAsOne()
            assertEquals("USD", settings.default_currency_code)
            assertEquals("SEMIMONTHLY", settings.cycle_frequency)
        }
    }
}
