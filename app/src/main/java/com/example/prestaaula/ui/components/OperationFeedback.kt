package com.example.prestaaula.ui.components

// Mensaje reutilizable para avisar si una operacion salio bien o tuvo algun problema
// El texto llega preparado desde el ViewModel y aqui solamente se muestra

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OperationFeedback(
    mensajeError: String?,
    mensajeExito: String?,
    onDismiss: () -> Unit
) {
    val mensaje = mensajeError ?: mensajeExito ?: return
    val hayError = mensajeError != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (hayError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = mensaje,
                color = if (hayError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    }
}
