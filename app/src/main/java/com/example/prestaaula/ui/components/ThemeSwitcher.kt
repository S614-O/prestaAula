package com.example.prestaaula.ui.components

// Este componente deja cambiar la apariencia de la app
// Las tres opciones se muestran igual y se marca la que esta seleccionada

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.prestaaula.ui.theme.PrestaAulaElevation
import com.example.prestaaula.ui.theme.ThemeMode

@Composable
fun ThemeSwitcher(
    currentMode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Elige como quieres ver PrestaAula",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeOption(
                modifier = Modifier.weight(1f),
                mode = ThemeMode.LIGHT,
                title = "Claro",
                symbol = "☀",
                selected = currentMode == ThemeMode.LIGHT,
                onClick = onModeChange
            )
            ThemeOption(
                modifier = Modifier.weight(1f),
                mode = ThemeMode.DARK,
                title = "Oscuro",
                symbol = "☾",
                selected = currentMode == ThemeMode.DARK,
                onClick = onModeChange
            )
            ThemeOption(
                modifier = Modifier.weight(1f),
                mode = ThemeMode.SYSTEM,
                title = "Sistema",
                symbol = "◐",
                selected = currentMode == ThemeMode.SYSTEM,
                onClick = onModeChange
            )
        }
    }
}

@Composable
private fun ThemeOption(
    modifier: Modifier,
    mode: ThemeMode,
    title: String,
    symbol: String,
    selected: Boolean,
    onClick: (ThemeMode) -> Unit
) {
    // Si esta seleccionada usa el container principal para que se note
    Card(
        onClick = { onClick(mode) },
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (selected) PrestaAulaElevation.Level2 else PrestaAulaElevation.Level0
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(symbol, style = MaterialTheme.typography.headlineSmall)
            Text(title, style = MaterialTheme.typography.labelMedium)
            if (selected) {
                Text(
                    "✓",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(" ", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
