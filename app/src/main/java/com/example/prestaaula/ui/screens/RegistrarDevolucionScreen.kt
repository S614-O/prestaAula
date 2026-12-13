package com.example.prestaaula.ui.screens

// Esta es la pantalla del encargado CRA para registrar equipos y recibir devoluciones
// Los textos y valores de los formularios vienen del ViewModel

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.prestaaula.model.Reserva
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.ui.components.InventarioDispositivosSection
import com.example.prestaaula.ui.components.OperationFeedback
import com.example.prestaaula.ui.components.PrestaAulaTopBar
import com.example.prestaaula.ui.viewmodel.DevolucionFormularioUiState
import com.example.prestaaula.ui.viewmodel.EquipoFormularioUiState

@Composable
fun RegistrarDevolucionScreen(
    reservasPorRetirar: List<Reserva>,
    reservas: List<Reserva>,
    inventario: List<Equipo>,
    sincronizandoInventario: Boolean,
    mensajeInventario: String?,
    onSincronizarInventario: () -> Unit,
    cargandoDatos: Boolean,
    formularioEquipo: EquipoFormularioUiState,
    formulariosDevolucion: Map<String, DevolucionFormularioUiState>,
    operacionEnCurso: Boolean,
    mensajeError: String?,
    mensajeExito: String?,
    onDismissMessage: () -> Unit,
    onIniciarFormularioEquipo: () -> Unit,
    onNombreEquipoChange: (String) -> Unit,
    onDescripcionEquipoChange: (String) -> Unit,
    onCategoriaEquipoChange: (String) -> Unit,
    onUbicacionEquipoChange: (String) -> Unit,
    onEstadoInicialEquipoChange: (String) -> Unit,
    onImagenUrlEquipoChange: (String) -> Unit,
    onEstadoDevolucionChange: (String, String) -> Unit,
    onObservacionesChange: (String, String) -> Unit,
    onBack: () -> Unit,
    onAgregarEquipo: (ByteArray?, (Boolean) -> Unit) -> Unit,
    onConfirmarRetiro: (String) -> Unit,
    onConfirmarDevolucion: (String) -> Unit,
    onProfileClick: () -> Unit
) {
    // Este valor solamente controla si el dialogo esta abierto
    var mostrarDialogoEquipo by remember { mutableStateOf(false) }
    var seccionCra by rememberSaveable { mutableStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PrestaAulaTopBar("Gestión CRA", "Panel de equipos y préstamos", onBack, onProfileClick) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            if (mensajeError != null || mensajeExito != null) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OperationFeedback(
                        mensajeError = mensajeError,
                        mensajeExito = mensajeExito,
                        onDismiss = onDismissMessage
                    )
                }
            }
            if (cargandoDatos || operacionEnCurso) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
            // Navegación fija: los equipos, retiros y devoluciones no comparten una lista larga.
            TabRow(selectedTabIndex = seccionCra) {
                Tab(
                    selected = seccionCra == 0,
                    onClick = { seccionCra = 0 },
                    text = { Text("Equipos (${inventario.size})") }
                )
                Tab(
                    selected = seccionCra == 1,
                    onClick = { seccionCra = 1 },
                    text = { Text("Retiros (${reservasPorRetirar.size})") }
                )
                Tab(
                    selected = seccionCra == 2,
                    onClick = { seccionCra = 2 },
                    text = { Text("Devoluciones (${reservas.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (seccionCra) {
                    0 -> {
                        item {
                            Text("Inventario del CRA", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Consulta los dispositivos sincronizados y los registrados por el colegio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onIniciarFormularioEquipo()
                                    mostrarDialogoEquipo = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !operacionEnCurso
                            ) { Text("+ Registrar equipo") }
                        }
                        item {
                            InventarioDispositivosSection(
                                equipos = inventario,
                                sincronizando = sincronizandoInventario,
                                mensajeSincronizacion = mensajeInventario,
                                onSincronizar = onSincronizarInventario
                            )
                        }
                    }
                    1 -> {
                        item {
                            Text("Retiros pendientes de confirmar", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Reservas aprobadas que todavía esperan la entrega del equipo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (reservasPorRetirar.isEmpty()) {
                            item { Text("No hay reservas esperando retiro.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        items(reservasPorRetirar, key = { "retiro-${it.id}" }) { reserva ->
                            RetiroPendienteCard(
                                reserva = reserva,
                                operacionEnCurso = operacionEnCurso,
                                onConfirmar = { onConfirmarRetiro(reserva.id) }
                            )
                        }
                    }
                    2 -> {
                        item {
                            Text("Devoluciones pendientes", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Equipos que ya fueron retirados y deben regresar al CRA.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (reservas.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(Modifier.padding(18.dp)) {
                                        Text("No hay devoluciones pendientes.", style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Las reservas aparecerán aquí después de que el CRA confirme el retiro.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        items(reservas, key = { "devolucion-${it.id}" }) { reserva ->
                            DevolucionCard(
                                reserva = reserva,
                                formulario = formulariosDevolucion[reserva.id] ?: DevolucionFormularioUiState(),
                                operacionEnCurso = operacionEnCurso,
                                onEstadoChange = { estado -> onEstadoDevolucionChange(reserva.id, estado) },
                                onObservacionesChange = { texto -> onObservacionesChange(reserva.id, texto) },
                                onConfirmar = { onConfirmarDevolucion(reserva.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoEquipo) {
        RegistrarEquipoDialog(
            formulario = formularioEquipo,
            guardando = operacionEnCurso,
            mensajeError = mensajeError,
            onDismiss = { mostrarDialogoEquipo = false },
            onNombreChange = onNombreEquipoChange,
            onDescripcionChange = onDescripcionEquipoChange,
            onCategoriaChange = onCategoriaEquipoChange,
            onUbicacionChange = onUbicacionEquipoChange,
            onEstadoInicialChange = onEstadoInicialEquipoChange,
            onImagenUrlChange = onImagenUrlEquipoChange,
            onGuardar = onAgregarEquipo,
            alGuardar = { guardado -> if (guardado) mostrarDialogoEquipo = false },
            onDismissMessage = onDismissMessage
        )
    }
}

@Composable
// El CRA confirma la entrega solo si la reserva sigue pendiente y el equipo esta disponible.
private fun RetiroPendienteCard(
    reserva: Reserva,
    operacionEnCurso: Boolean,
    onConfirmar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(reserva.equipoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${reserva.docente} · ${reserva.curso}", style = MaterialTheme.typography.bodyMedium)
            Text("${reserva.fecha} · ${reserva.horario}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onConfirmar,
                modifier = Modifier.fillMaxWidth(),
                enabled = !operacionEnCurso
            ) { Text("Confirmar retiro") }
        }
    }
}

@Composable
// Tarjeta que permite registrar que el equipo ya fue devuelto
private fun DevolucionCard(
    reserva: Reserva,
    formulario: DevolucionFormularioUiState,
    operacionEnCurso: Boolean,
    onEstadoChange: (String) -> Unit,
    onObservacionesChange: (String) -> Unit,
    onConfirmar: () -> Unit
) {
    val estados = listOf("Buen estado", "En mantenimiento", "Daño / Incidencia")
    var opcionesAbiertas by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(reserva.equipoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${reserva.docente} · ${reserva.curso}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "${reserva.fecha} · ${reserva.horario}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Estado al devolver", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = { opcionesAbiertas = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !operacionEnCurso
            ) {
                Text(formulario.estado)
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Estado seleccionado",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            DropdownMenu(expanded = opcionesAbiertas, onDismissRequest = { opcionesAbiertas = false }) {
                estados.forEach { opcion ->
                    DropdownMenuItem(text = { Text(opcion) }, onClick = {
                        onEstadoChange(opcion)
                        opcionesAbiertas = false
                    })
                }
            }
            OutlinedTextField(
                value = formulario.observaciones,
                onValueChange = onObservacionesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observaciones") },
                placeholder = { Text(if (formulario.estado == "Buen estado") "Observaciones (opcional)" else "Describe el problema") },
                enabled = !operacionEnCurso,
                isError = formulario.errorObservaciones != null,
                supportingText = {
                    Text(
                        formulario.errorObservaciones ?: if (formulario.estado == "Buen estado") {
                            "Campo opcional"
                        } else {
                            "Obligatorio: describe la incidencia o el motivo de mantención."
                        },
                        color = if (formulario.errorObservaciones != null) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (formulario.errorObservaciones != null) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Falta describir la incidencia",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
            Button(
                onClick = onConfirmar,
                modifier = Modifier.fillMaxWidth(),
                // Dejamos que el ViewModel revise si faltan observaciones
                enabled = !operacionEnCurso
            ) { Text("Confirmar devolución") }
        }
    }
}

@Composable
// Dialogo para escribir los datos del equipo que se va a agregar
private fun RegistrarEquipoDialog(
    formulario: EquipoFormularioUiState,
    guardando: Boolean,
    mensajeError: String?,
    onDismiss: () -> Unit,
    onNombreChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onUbicacionChange: (String) -> Unit,
    onEstadoInicialChange: (String) -> Unit,
    onImagenUrlChange: (String) -> Unit,
    onGuardar: (ByteArray?, (Boolean) -> Unit) -> Unit,
    alGuardar: (Boolean) -> Unit,
    onDismissMessage: () -> Unit
) {
    // Solo queda local el estado de abrir el menu de categorias
    var categoriaAbierta by remember { mutableStateOf(false) }
    var estadoAbierto by remember { mutableStateOf(false) }
    var fotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val camara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { foto -> fotoBitmap = foto }
    val fotoBytes = remember(fotoBitmap) {
        fotoBitmap?.let { bitmap ->
            ByteArrayOutputStream().use { salida ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, salida)
                salida.toByteArray()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar equipo") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Completa los datos de identificación que utiliza el inventario EduForal: código, nombre, categoría, ubicación, estado y descripción.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = formulario.codigo,
                    onValueChange = {},
                    label = { Text("Código CRA asignado automáticamente") },
                    placeholder = { Text("Ejemplo: CRA-025") },
                    supportingText = {
                        Text("Previsualización. El código definitivo se genera al guardar y no se puede editar.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    readOnly = true,
                    enabled = true,
                )
                OutlinedTextField(
                    value = formulario.nombre,
                    onValueChange = onNombreChange,
                    label = { Text("Nombre del equipo") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando,
                    isError = formulario.errorNombre != null,
                    supportingText = {
                        formulario.errorNombre?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    trailingIcon = {
                        if (formulario.errorNombre != null) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = "Revisar nombre", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                Text("Categoría", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { categoriaAbierta = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                ) { Text(formulario.categoria) }
                DropdownMenu(expanded = categoriaAbierta, onDismissRequest = { categoriaAbierta = false }) {
                    formulario.categoriasDisponibles.forEach { opcion ->
                        DropdownMenuItem(text = { Text(opcion) }, onClick = {
                            onCategoriaChange(opcion)
                            categoriaAbierta = false
                        })
                    }
                }
                formulario.errorCategoria?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = formulario.ubicacion,
                    onValueChange = onUbicacionChange,
                    label = { Text("Ubicación (opcional)") },
                    placeholder = { Text("Ejemplo: CRA · Estante audiovisual") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando
                )
                Text("Estado inicial", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { estadoAbierto = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                ) {
                    Text(if (formulario.estadoInicial == "MANTENCION") "En mantención" else "Disponible")
                }
                DropdownMenu(expanded = estadoAbierto, onDismissRequest = { estadoAbierto = false }) {
                    DropdownMenuItem(text = { Text("Disponible") }, onClick = {
                        onEstadoInicialChange("DISPONIBLE")
                        estadoAbierto = false
                    })
                    DropdownMenuItem(text = { Text("En mantención") }, onClick = {
                        onEstadoInicialChange("MANTENCION")
                        estadoAbierto = false
                    })
                }
                OutlinedTextField(
                    value = formulario.descripcion,
                    onValueChange = onDescripcionChange,
                    label = { Text("Descripción") },
                    placeholder = { Text("Describe las características del dispositivo") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando,
                    isError = formulario.errorDescripcion != null,
                    supportingText = {
                        formulario.errorDescripcion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    trailingIcon = {
                        if (formulario.errorDescripcion != null) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = "Revisar descripción", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                OutlinedTextField(
                    value = formulario.imagenUrl,
                    onValueChange = onImagenUrlChange,
                    label = { Text("URL de imagen (opcional)") },
                    placeholder = { Text("https://...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando,
                    isError = formulario.errorImagenUrl != null,
                    supportingText = {
                        Text(formulario.errorImagenUrl ?: "También puedes tomar una fotografía con la cámara.")
                    }
                )
                OutlinedButton(
                    onClick = { camara.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando
                ) {
                    Text(if (fotoBitmap == null) "Tomar foto con cámara (opcional)" else "Volver a tomar foto")
                }
                fotoBitmap?.let { foto ->
                    Image(
                        bitmap = foto.asImageBitmap(),
                        contentDescription = "Fotografía del equipo",
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                }
                if (mensajeError != null) {
                    Text(mensajeError, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onDismissMessage) { Text("Cerrar mensaje") }
                }
            }
        },
        confirmButton = {
            TextButton(
                // El ViewModel marca los campos que falten despues de intentar guardar
                enabled = !guardando,
                onClick = { onGuardar(fotoBytes, alGuardar) }
            ) { Text(if (guardando) "Guardando..." else "Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") }
        }
    )
}
