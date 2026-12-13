package com.example.prestaaula.ui.screens

// Vista del docente: consulta los equipos y puede filtrar por texto, categoría y estado.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.EstadoEquipo
import com.example.prestaaula.ui.components.EquipoCard
import com.example.prestaaula.ui.components.OperationFeedback
import com.example.prestaaula.ui.components.PrestaAulaBottomBar
import com.example.prestaaula.ui.components.PrestaAulaTopBar

@Composable
fun InventarioScreen(
    equipos: List<Equipo>,
    cargando: Boolean,
    sincronizandoInventario: Boolean,
    mensajeInventario: String?,
    onSincronizarInventario: () -> Unit,
    mensajeError: String?,
    onDismissMessage: () -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onReservar: (String) -> Unit,
    onProfileClick: () -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var categoriaSeleccionada by rememberSaveable { mutableStateOf("Todas") }
    var estadoSeleccionado by rememberSaveable { mutableStateOf("Todos") }
    var menuCategoriaAbierto by rememberSaveable { mutableStateOf(false) }
    var menuEstadoAbierto by rememberSaveable { mutableStateOf(false) }

    val categorias = listOf("Todas") + equipos.map { it.categoria }.distinct().sorted()
    val estados = listOf("Todos", "Disponible", "Prestado", "En mantención")
    val equiposFiltrados = equipos.filter { equipo ->
        val texto = busqueda.trim()
        val coincideTexto = texto.isBlank() ||
            equipo.nombre.contains(texto, ignoreCase = true) ||
            equipo.codigo.orEmpty().contains(texto, ignoreCase = true) ||
            equipo.categoria.contains(texto, ignoreCase = true) ||
            equipo.ubicacion.orEmpty().contains(texto, ignoreCase = true) ||
            equipo.descripcion.contains(texto, ignoreCase = true)
        val coincideCategoria = categoriaSeleccionada == "Todas" || equipo.categoria == categoriaSeleccionada
        val coincideEstado = when (estadoSeleccionado) {
            "Disponible" -> equipo.estado == EstadoEquipo.DISPONIBLE
            "Prestado" -> equipo.estado == EstadoEquipo.PRESTADO
            "En mantención" -> equipo.estado == EstadoEquipo.MANTENCION
            else -> true
        }
        coincideTexto && coincideCategoria && coincideEstado
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PrestaAulaTopBar("Inventario", "Consulta y filtra los equipos del CRA", onBack, onProfileClick) },
        bottomBar = { PrestaAulaBottomBar(selectedRoute = "inventario", onNavigate = onNavigate) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mensajeError != null) {
                item { OperationFeedback(mensajeError, null, onDismissMessage) }
            }
            if (cargando) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (!mensajeInventario.isNullOrBlank()) {
                        Text(
                            mensajeInventario,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onSincronizarInventario,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !sincronizandoInventario
                    ) {
                        Text(if (sincronizandoInventario) "Actualizando inventario..." else "Actualizar inventario")
                    }
                    Text("Inventario de dispositivos", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Busca por nombre, código, categoría, ubicación o descripción. También puedes filtrar por categoría y estado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Buscar equipo") },
                        placeholder = { Text("Ej. CRA-008, proyector, biblioteca...") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Categoría", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(
                                onClick = { menuCategoriaAbierto = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(categoriaSeleccionada, maxLines = 1) }
                            DropdownMenu(
                                expanded = menuCategoriaAbierto,
                                onDismissRequest = { menuCategoriaAbierto = false }
                            ) {
                                categorias.forEach { categoria ->
                                    DropdownMenuItem(text = { Text(categoria) }, onClick = {
                                        categoriaSeleccionada = categoria
                                        menuCategoriaAbierto = false
                                    })
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Estado", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(
                                onClick = { menuEstadoAbierto = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(estadoSeleccionado, maxLines = 1) }
                            DropdownMenu(
                                expanded = menuEstadoAbierto,
                                onDismissRequest = { menuEstadoAbierto = false }
                            ) {
                                estados.forEach { estado ->
                                    DropdownMenuItem(text = { Text(estado) }, onClick = {
                                        estadoSeleccionado = estado
                                        menuEstadoAbierto = false
                                    })
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Mostrando ${equiposFiltrados.size} de ${equipos.size} equipos",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(onClick = {
                            busqueda = ""
                            categoriaSeleccionada = "Todas"
                            estadoSeleccionado = "Todos"
                        }) { Text("Limpiar filtros") }
                    }
                }
            }
            if (equiposFiltrados.isEmpty()) {
                item { EmptyInventoryCard(if (equipos.isEmpty()) "Todavía no hay equipos cargados." else "No hay equipos que coincidan con los filtros.") }
            } else {
                items(equiposFiltrados, key = { "equipo-${it.id}" }) { equipo ->
                    EquipoCard(equipo = equipo, onReservar = onReservar)
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EmptyInventoryCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                "El inventario se consulta desde los equipos guardados en este dispositivo. Si tienes conexión, actualiza los datos desde EduForal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
