package org.finanzaspersonales.di

import app.cash.sqldelight.db.SqlDriver
import org.finanzaspersonales.core.common.AuditRecorder
import org.finanzaspersonales.core.common.ClockProvider
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.common.DefaultCoroutineDispatchers
import org.finanzaspersonales.core.common.IdGenerator
import org.finanzaspersonales.core.common.SystemClockProvider
import org.finanzaspersonales.core.common.SystemTimeZoneProvider
import org.finanzaspersonales.core.common.TimeZoneProvider
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.common.UuidV7Generator
import org.finanzaspersonales.core.database.AuditRecorderImpl
import org.finanzaspersonales.core.database.DatabaseDriverFactory
import org.finanzaspersonales.core.database.LocalDiagnosticsReader
import org.finanzaspersonales.core.database.SeedDefaultsUseCase
import org.finanzaspersonales.core.database.SqlErrorMapper
import org.finanzaspersonales.core.database.TransactionRunnerImpl
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.ui.diagnostics.DiagnosticsViewModel
import org.finanzaspersonales.ui.onboarding.OnboardingViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun initFinanzasKoin(driverFactory: DatabaseDriverFactory): KoinApplication = startKoin {
    modules(appModule(driverFactory))
}

fun appModule(driverFactory: DatabaseDriverFactory): Module = module {
    single<ClockProvider> { SystemClockProvider() }
    single<TimeZoneProvider> { SystemTimeZoneProvider() }
    single<CoroutineDispatchers> { DefaultCoroutineDispatchers() }
    single<IdGenerator> { UuidV7Generator(get()) }

    single<SqlDriver> { driverFactory.createDriver() }
    single<AppDatabase> { AppDatabase(get()) }
    single { SqlErrorMapper() }
    single<TransactionRunner> { TransactionRunnerImpl(get(), get(), get()) }
    single<AuditRecorder> { AuditRecorderImpl(get()) }
    single { SeedDefaultsUseCase(get(), get(), get(), get(), get()) }
    single { LocalDiagnosticsReader(get(), get(), get()) }

    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { DiagnosticsViewModel(get()) }
}
