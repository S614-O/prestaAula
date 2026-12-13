package com.example.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.prestaaula.navigation.Routes
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.ui.components.InventarioDispositivosSection
import com.example.prestaaula.ui.components.OperationFeedback
import com.example.prestaaula.ui.components.PrestaAulaTopBar

// Administración se organiza en secciones para dejar los accesos principales arriba.
@Composable
fun AdministradorScreen(
    equipos: List<Equipo>,
    categorias: List<String>,
    sincronizandoInventario: Boolean,
    mensajeInventario: String?,
    mensajeError: String?,
    mensajeExito: String?,
    operacionEnCurso: Boolean,
    onSincronizarInventario: () -> Unit,
    onEliminarEquipo: (String) -> Unit,
    onAgregarCategoria: (String) -> Unit,
    onEliminarCategoria: (String) -> Unit,
    onLimpiarMensajes: () -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onProfileClick: () -> Unit
) {
    var seccionSeleccionada by rememberSaveable { mutableStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PrestaAulaTopBar("Administración", "Panel general", onBack, onProfileClick) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            if (mensajeError != null || mensajeExito != null) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OperationFeedback(
                        mensajeError = mensajeError,
                        mensajeExito = mensajeExito,
                        onDismiss = onLimpiarMensajes
                    )
                }
            }
            // Las pestañas quedan fijas para que los accesos no desaparezcan al desplazarse.
            TabRow(selectedTabIndex = seccionSeleccionada) {
                Tab(selected = seccionSeleccionada == 0, onClick = { seccionSeleccionada = 0 }, text = { Text("Inicio") })
                Tab(selected = seccionSeleccionada == 1, onClick = { seccionSeleccionada = 1 }, text = { Text("Equipos") })
                Tab(selected = seccionSeleccionada == 2, onClick = { seccionSeleccionada = 2 }, text = { Text("Categorías") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (seccionSeleccionada) {
                    0 -> {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Bienvenido a Administración", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Accede directamente a las tareas principales. El inventario y las categorías están organizados en sus propias secciones.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text("${equipos.size} dispositivos · ${categorias.size} categorías activas", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        item { AccesoAdmin("Inventario y reservas", "Consultar equipos y solicitudes de préstamo", Routes.INVENTARIO, onNavigate) }
                        item { AccesoAdmin("Gestión CRA", "Registrar equipos, confirmar retiros y registrar devoluciones", Routes.REGISTRAR_DEVOLUCION, onNavigate) }
                        item { AccesoAdmin("Reportes", "Revisar actividad, préstamos e incidencias", Routes.REPORTES, onNavigate) }
                    }
                    1 -> {
                        item {
                            InventarioDispositivosSection(
                                equipos = equipos,
                                sincronizando = sincronizandoInventario,
                                mensajeSincronizacion = mensajeInventario,
                                onSincronizar = onSincronizarInventario,
                                onEliminarEquipo = onEliminarEquipo
                            )
                        }
                    }
                    2 -> {
                        item {
                            GestionCategoriasCard(
                                categorias = categorias,
                                operacionEnCurso = operacionEnCurso,
                                onAgregar = onAgregarCategoria,
                                onEliminar = onEliminarCategoria
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GestionCategoriasCard(
    categorias: List<String>,
    operacionEnCurso: Boolean,
    onAgregar: (String) -> Unit,
    onEliminar: (String) -> Unit
) {
    var nuevaCategoria by rememberSaveable { mutableStateOf("") }
    var categoriaPendienteEliminar by rememberSaveable { mutableStateOf<String?>(null) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Categorías del CRA", style = MaterialTheme.typography.titleLarge)
            Text(
                "Administra las categorías que podrá seleccionar el Encargado CRA al registrar equipos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = nuevaCategoria,
                onValueChange = { nuevaCategoria = it.take(35) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nueva categoría") },
                placeholder = { Text("Ejemplo: Impresión") },
                singleLine = true,
                enabled = !operacionEnCurso
            )
            Button(
                onClick = {
                    onAgregar(nuevaCategoria)
                    nuevaCategoria = ""
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !operacionEnCurso && nuevaCategoria.trim().length >= 2
            ) { Text("Agregar categoría") }

            Text("Categorías activas (${categorias.size})", style = MaterialTheme.typography.titleMedium)
            if (categorias.isEmpty()) {
                Text("No hay categorías activas. Agrega una para que CRA pueda registrar equipos.", color = MaterialTheme.colorScheme.error)
            } else {
                categorias.forEach { categoria ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(categoria, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        IconButton(onClick = { categoriaPendienteEliminar = categoria }, enabled = !operacionEnCurso) {
                            Icon(Icons.Default.Delete, contentDescription = "Quitar categoría $categoria", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    categoriaPendienteEliminar?.let { categoria ->
        AlertDialog(
            onDismissRequest = { categoriaPendienteEliminar = null },
            title = { Text("Quitar categoría") },
            text = { Text("¿Quieres quitar '$categoria' de las opciones del Encargado CRA? Los equipos ya registrados mantendrán su categoría histórica.") },
            confirmButton = {
                TextButton(onClick = {
                    onEliminar(categoria)
                    categoriaPendienteEliminar = null
                }) { Text("Quitar") }
            },
            dismissButton = { TextButton(onClick = { categoriaPendienteEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AccesoAdmin(titulo: String, detalle: String, ruta: String, onNavigate: (String) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { onNavigate(ruta) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir") }
        }
    }
}
