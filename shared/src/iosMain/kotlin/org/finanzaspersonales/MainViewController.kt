package org.finanzaspersonales

import androidx.compose.ui.window.ComposeUIViewController
import org.finanzaspersonales.core.database.DatabaseDriverFactory

fun MainViewController() = ComposeUIViewController {
    App(driverFactory = DatabaseDriverFactory())
}
