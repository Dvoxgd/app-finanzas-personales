package org.finanzaspersonales

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.finanzaspersonales.core.database.DatabaseDriverFactory
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.designsystem.FinanzasTheme
import org.finanzaspersonales.di.appModule
import org.finanzaspersonales.features.accounting.ui.category.CategoryScreen
import org.finanzaspersonales.features.accounting.ui.category.CategoryViewModel
import org.finanzaspersonales.features.accounting.ui.paymentmethod.PaymentMethodScreen
import org.finanzaspersonales.features.accounting.ui.paymentmethod.PaymentMethodViewModel
import org.finanzaspersonales.features.cycle.ui.CycleScreen
import org.finanzaspersonales.features.cycle.ui.CycleViewModel
import org.finanzaspersonales.ui.diagnostics.DiagnosticsScreen
import org.finanzaspersonales.ui.diagnostics.DiagnosticsViewModel
import org.finanzaspersonales.ui.onboarding.OnboardingScreen
import org.finanzaspersonales.ui.onboarding.OnboardingSideEffect
import org.finanzaspersonales.ui.onboarding.OnboardingViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class MainTab(val label: String) {
    CYCLES("Ciclos"),
    CATEGORIES("Categorías"),
    PAYMENT_METHODS("Pagos"),
    DIAGNOSTICS("Sistema"),
}

@Composable
fun App(driverFactory: DatabaseDriverFactory) {
    KoinApplication(application = {
        modules(appModule(driverFactory))
    }) {
        FinanzasTheme {
            val database: AppDatabase = koinInject()
            var isOnboarded by remember(database) {
                mutableStateOf(
                    database.appDatabaseQueries.selectAppSettings().executeAsOneOrNull() != null,
                )
            }

            if (!isOnboarded) {
                val viewModel: OnboardingViewModel = koinViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffects.collect { effect ->
                        when (effect) {
                            OnboardingSideEffect.NavigateToDiagnostics -> {
                                isOnboarded = true
                            }
                            is OnboardingSideEffect.ShowError -> Unit
                        }
                    }
                }

                OnboardingScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                )
            } else {
                MainScaffold()
            }
        }
    }
}

@Composable
private fun MainScaffold() {
    var selectedTab by remember { mutableStateOf(MainTab.CYCLES) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Text(tab.label.take(1)) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                MainTab.CYCLES -> {
                    val vm: CycleViewModel = koinViewModel()
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    CycleScreen(state = state, onIntent = vm::onIntent)
                }
                MainTab.CATEGORIES -> {
                    val vm: CategoryViewModel = koinViewModel()
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    CategoryScreen(state = state, onIntent = vm::onIntent)
                }
                MainTab.PAYMENT_METHODS -> {
                    val vm: PaymentMethodViewModel = koinViewModel()
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    PaymentMethodScreen(state = state, onIntent = vm::onIntent)
                }
                MainTab.DIAGNOSTICS -> {
                    val vm: DiagnosticsViewModel = koinViewModel()
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    DiagnosticsScreen(state = state, onIntent = vm::onIntent)
                }
            }
        }
    }
}
