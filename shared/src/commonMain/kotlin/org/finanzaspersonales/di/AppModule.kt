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
import org.finanzaspersonales.features.accounting.data.repository.AccountingDeviceProviderImpl
import org.finanzaspersonales.features.accounting.data.repository.CategoryRepositoryImpl
import org.finanzaspersonales.features.accounting.data.repository.PaymentMethodRepositoryImpl
import org.finanzaspersonales.features.accounting.domain.repository.AccountingDeviceProvider
import org.finanzaspersonales.features.accounting.domain.repository.CategoryRepository
import org.finanzaspersonales.features.accounting.domain.repository.PaymentMethodRepository
import org.finanzaspersonales.features.accounting.domain.usecase.CreateCategoryUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.CreatePaymentMethodUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdateCategoryStatusUseCase
import org.finanzaspersonales.features.accounting.domain.usecase.UpdatePaymentMethodStatusUseCase
import org.finanzaspersonales.features.accounting.ui.category.CategoryViewModel
import org.finanzaspersonales.features.accounting.ui.paymentmethod.PaymentMethodViewModel
import org.finanzaspersonales.features.cycle.data.repository.CycleRepositoryImpl
import org.finanzaspersonales.features.cycle.data.repository.CycleSettingsRepositoryImpl
import org.finanzaspersonales.features.cycle.data.repository.CycleSnapshotProviderImpl
import org.finanzaspersonales.features.cycle.domain.repository.CycleRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSettingsRepository
import org.finanzaspersonales.features.cycle.domain.repository.CycleSnapshotProvider
import org.finanzaspersonales.features.cycle.domain.service.CycleContinuityService
import org.finanzaspersonales.features.cycle.domain.usecase.AdjustCycleDatesUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.ChangeCutoffDayUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.CloseCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.DeleteLastCycleUseCase
import org.finanzaspersonales.features.cycle.domain.usecase.EnsureCyclesUseCase
import org.finanzaspersonales.features.cycle.ui.CycleViewModel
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

    // Cycle context
    single<CycleRepository> { CycleRepositoryImpl(get(), get()) }
    single<CycleSettingsRepository> { CycleSettingsRepositoryImpl(get()) }
    single<CycleSnapshotProvider> { CycleSnapshotProviderImpl(get()) }
    single { CycleContinuityService(get(), get(), get(), get(), get()) }
    single { EnsureCyclesUseCase(get(), get(), get(), get(), get(), get(), get()) }
    single { AdjustCycleDatesUseCase(get(), get()) }
    single { CloseCycleUseCase(get(), get(), get(), get(), get(), get(), get()) }
    single { DeleteLastCycleUseCase(get(), get(), get(), get(), get(), get()) }
    single { ChangeCutoffDayUseCase(get(), get(), get(), get(), get(), get(), get(), get()) }

    // Accounting catalogs context
    single<CategoryRepository> { CategoryRepositoryImpl(get(), get()) }
    single<PaymentMethodRepository> { PaymentMethodRepositoryImpl(get(), get()) }
    single<AccountingDeviceProvider> { AccountingDeviceProviderImpl(get()) }
    single { CreateCategoryUseCase(get(), get(), get(), get(), get(), get()) }
    single { UpdateCategoryStatusUseCase(get(), get(), get(), get(), get(), get()) }
    single { CreatePaymentMethodUseCase(get(), get(), get(), get(), get(), get()) }
    single { UpdatePaymentMethodStatusUseCase(get(), get(), get(), get(), get(), get()) }

    // ViewModels
    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { DiagnosticsViewModel(get()) }
    viewModel { CycleViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { CategoryViewModel(get(), get(), get()) }
    viewModel { PaymentMethodViewModel(get(), get(), get()) }
}
