package com.example.prestaaula.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.prestaaula.red.EquipoDto
import com.example.prestaaula.red.EquiposPracticaViewModel
import com.example.prestaaula.red.EstadoRemoto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoRemotoScreen(
    viewModel: EquiposPracticaViewModel,
    onEquipoClick: (Int) -> Unit,
    onBack: () -> Unit
) {
    val estado by viewModel.lista.collectAsStateWithLifecycle()
    var texto by rememberSaveable { mutableStateOf("") }
    var soloDisponibles by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        if (viewModel.lista.value == EstadoRemoto.Inicio) viewModel.cargarLista()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catálogo remoto de práctica") },
                navigationIcon = {
                    OutlinedButton(onClick = onBack) { Text("Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Equipos de demostración consultados desde EduForal. No forman parte del inventario local.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Buscar equipo") },
                singleLine = true
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = soloDisponibles,
                    onCheckedChange = { soloDisponibles = it }
                )
                Text("Solo disponibles")
            }
            Button(
                onClick = { viewModel.buscar(texto, soloDisponibles) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar")
            }

            when (val resultado = estado) {
                EstadoRemoto.Inicio -> Text("Preparando consulta...")
                EstadoRemoto.Cargando -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    Text("Cargando equipos...")
                }
                EstadoRemoto.Vacio -> Text("Sin resultados")
                is EstadoRemoto.Error -> {
                    Text(resultado.mensaje, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.buscar(texto, soloDisponibles) }) {
                        Text("Reintentar")
                    }
                }
                is EstadoRemoto.Datos<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val equipos = resultado.valor as List<EquipoDto>
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(equipos, key = { it.id }) { equipo ->
                            EquipoRemotoCard(
                                equipo = equipo,
                                onClick = { onEquipoClick(equipo.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipoRemotoCard(equipo: EquipoDto, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(equipo.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                if (equipo.disponible) "Disponible" else "No disponible",
                color = if (equipo.disponible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text("Ubicación: ${equipo.ubicacion ?: "Ubicación sin informar"}")
            Text("Ver detalle  ›", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipoRemotoDetalleScreen(
    equipoId: Int,
    viewModel: EquiposPracticaViewModel,
    onBack: () -> Unit
) {
    val estado by viewModel.detalle.collectAsStateWithLifecycle()

    LaunchedEffect(equipoId) {
        viewModel.abrirDetalle(equipoId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del equipo") },
                navigationIcon = {
                    OutlinedButton(onClick = onBack) { Text("Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val resultado = estado) {
                EstadoRemoto.Inicio -> Text("Preparando consulta...")
                EstadoRemoto.Cargando -> CircularProgressIndicator()
                EstadoRemoto.Vacio -> Text("Sin resultados")
                is EstadoRemoto.Error -> {
                    Text(resultado.mensaje, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.abrirDetalle(equipoId) }) {
                        Text("Reintentar")
                    }
                }
                is EstadoRemoto.Datos<*> -> {
                    val equipo = resultado.valor as EquipoDto
                    Text(equipo.nombre, style = MaterialTheme.typography.headlineSmall)
                    Text("ID: ${equipo.id}")
                    Text(if (equipo.disponible) "Disponible" else "No disponible")
                    Text("Ubicación: ${equipo.ubicacion ?: "Ubicación sin informar"}")
                }
            }
        }
    }
}
