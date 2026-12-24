package org.finanzaspersonales.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class AlertSeverity {
    INFO,
    WARNING,
    ERROR,
}

@Composable
fun AlertBanner(
    message: String,
    severity: AlertSeverity,
    modifier: Modifier = Modifier,
) {
    val (bgColor, textColor, iconLabel) = when (severity) {
        AlertSeverity.INFO -> Triple(Color(0xFFE3F2FD), Color(0xFF0D47A1), "[i]")
        AlertSeverity.WARNING -> Triple(Color(0xFFFFF8E1), Color(0xFFE65100), "[!]")
        AlertSeverity.ERROR -> Triple(Color(0xFFFFEBEE), Color(0xFFB71C1C), "[X]")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${severity.name}: $message" },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = iconLabel, color = textColor, style = MaterialTheme.typography.titleSmall)
            Text(text = message, color = textColor, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
