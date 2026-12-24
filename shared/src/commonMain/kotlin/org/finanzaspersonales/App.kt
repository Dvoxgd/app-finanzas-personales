package org.finanzaspersonales

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.finanzaspersonales.core.database.DatabaseDriverFactory
import org.finanzaspersonales.core.database.generated.AppDatabase
import org.finanzaspersonales.core.designsystem.FinanzasTheme
import org.finanzaspersonales.di.appModule
import org.finanzaspersonales.ui.diagnostics.DiagnosticsScreen
import org.finanzaspersonales.ui.diagnostics.DiagnosticsViewModel
import org.finanzaspersonales.ui.onboarding.OnboardingScreen
import org.finanzaspersonales.ui.onboarding.OnboardingSideEffect
import org.finanzaspersonales.ui.onboarding.OnboardingViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private enum class Sprint1Destination {
    ONBOARDING,
    DIAGNOSTICS,
}

@Composable
fun App(driverFactory: DatabaseDriverFactory) {
    KoinApplication(application = {
        modules(appModule(driverFactory))
    }) {
        FinanzasTheme {
            val database: AppDatabase = koinInject()
            val hasSettings = remember(database) {
                database.appDatabaseQueries.selectAppSettings().executeAsOneOrNull() != null
            }
            var destination by remember(hasSettings) {
                mutableStateOf(
                    if (hasSettings) Sprint1Destination.DIAGNOSTICS else Sprint1Destination.ONBOARDING,
                )
            }

            when (destination) {
                Sprint1Destination.ONBOARDING -> {
                    val viewModel: OnboardingViewModel = koinViewModel()
                    val state by viewModel.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(viewModel) {
                        viewModel.sideEffects.collect { effect ->
                            when (effect) {
                                OnboardingSideEffect.NavigateToDiagnostics -> {
                                    destination = Sprint1Destination.DIAGNOSTICS
                                }
                                is OnboardingSideEffect.ShowError -> Unit
                            }
                        }
                    }

                    OnboardingScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                    )
                }

                Sprint1Destination.DIAGNOSTICS -> {
                    val viewModel: DiagnosticsViewModel = koinViewModel()
                    val state by viewModel.uiState.collectAsStateWithLifecycle()

                    DiagnosticsScreen(
                        state = state,
                        onIntent = viewModel::onIntent,
                    )
                }
            }
        }
    }
}
