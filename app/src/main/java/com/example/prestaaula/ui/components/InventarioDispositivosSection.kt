package com.example.prestaaula.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.EstadoEquipo

// Cache sencillo para no descargar varias veces la misma imagen del catálogo.
private val cacheImagenesEduForal = ConcurrentHashMap<String, Bitmap>()

// Se reutiliza para que CRA y Administración consulten exactamente el mismo inventario.
@Composable
fun InventarioDispositivosSection(
    equipos: List<Equipo>,
    sincronizando: Boolean,
    mensajeSincronizacion: String?,
    onSincronizar: () -> Unit,
    onEliminarEquipo: ((String) -> Unit)? = null
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var categoriaSeleccionada by rememberSaveable { mutableStateOf("Todas") }
    var soloDisponibles by rememberSaveable { mutableStateOf(false) }
    var menuCategoriasAbierto by rememberSaveable { mutableStateOf(false) }
    var equipoPendienteEliminar by remember { mutableStateOf<Equipo?>(null) }

    val categorias = listOf("Todas") + equipos.map { it.categoria }.distinct().sorted()
    val filtrados = equipos.filter { equipo ->
        val coincideBusqueda = busqueda.isBlank() ||
            equipo.nombre.contains(busqueda, ignoreCase = true) ||
            equipo.codigo.orEmpty().contains(busqueda, ignoreCase = true) ||
            equipo.categoria.contains(busqueda, ignoreCase = true) ||
            equipo.ubicacion.orEmpty().contains(busqueda, ignoreCase = true) ||
            equipo.estado.etiqueta.contains(busqueda, ignoreCase = true)
        val coincideCategoria = categoriaSeleccionada == "Todas" || equipo.categoria == categoriaSeleccionada
        val coincideDisponibilidad = !soloDisponibles || equipo.estado == EstadoEquipo.DISPONIBLE
        coincideBusqueda && coincideCategoria && coincideDisponibilidad
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Todos los dispositivos", style = MaterialTheme.typography.titleLarge)
        Text(
            "Inventario local y los equipos del catálogo v2 de EduForal. Los datos quedan guardados en Room.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it.take(80) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Buscar por nombre, código o categoría") },
            singleLine = true
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                OutlinedButton(onClick = { menuCategoriasAbierto = true }) {
                    Text("Categoría: $categoriaSeleccionada")
                }
                DropdownMenu(
                    expanded = menuCategoriasAbierto,
                    onDismissRequest = { menuCategoriasAbierto = false }
                ) {
                    categorias.forEach { categoria ->
                        DropdownMenuItem(
                            text = { Text(categoria) },
                            onClick = {
                                categoriaSeleccionada = categoria
                                menuCategoriasAbierto = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = soloDisponibles,
                    onCheckedChange = { soloDisponibles = it }
                )
                Text("Disponibles", style = MaterialTheme.typography.bodySmall)
            }
        }
        Button(
            onClick = onSincronizar,
            modifier = Modifier.fillMaxWidth(),
            enabled = !sincronizando
        ) {
            Text(if (sincronizando) "Actualizando inventario..." else "Actualizar desde EduForal")
        }
        if (!mensajeSincronizacion.isNullOrBlank()) {
            Text(
                mensajeSincronizacion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "Mostrando ${filtrados.size} de ${equipos.size} dispositivos",
            style = MaterialTheme.typography.labelLarge
        )
        if (filtrados.isEmpty()) {
            Text("No hay dispositivos que coincidan con los filtros.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filtrados.forEach { equipo ->
                val fotoLocal = remember(equipo.foto) {
                    equipo.foto?.let { datos -> BitmapFactory.decodeByteArray(datos, 0, datos.size) }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!equipo.imagenUrl.isNullOrBlank()) {
                            EquipoImagenRemota(
                                url = equipo.imagenUrl,
                                descripcion = "Imagen de ${equipo.nombre}"
                            )
                        } else if (fotoLocal != null) {
                            Image(
                                bitmap = fotoLocal.asImageBitmap(),
                                contentDescription = "Fotografía de ${equipo.nombre}",
                                modifier = Modifier.fillMaxWidth().height(140.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                equipo.nombre,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            StatusChip(equipo.estado)
                        }
                        Text(
                            "${equipo.codigo ?: "Sin código"} · ${equipo.categoria}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Ubicación: ${equipo.ubicacion?.takeIf { it.isNotBlank() } ?: "No informada"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            equipo.descripcion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                if (equipo.esRemoto) "Origen: EduForal v2" else "Origen: inventario local",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (onEliminarEquipo != null) {
                            OutlinedButton(
                                onClick = { equipoPendienteEliminar = equipo },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Eliminar dispositivo")
                            }
                        }
                    }
                }
            }
        }
    }

    equipoPendienteEliminar?.let { equipo ->
        AlertDialog(
            onDismissRequest = { equipoPendienteEliminar = null },
            title = { Text("Eliminar dispositivo") },
            text = {
                Text(
                    if (equipo.esRemoto) {
                        "Se solicitará eliminar ${equipo.codigo ?: equipo.nombre} a EduForal. Si la API de práctica no permite DELETE, se mostrará el error y el equipo seguirá en el inventario."
                    } else {
                        "¿Quieres eliminar ${equipo.codigo ?: equipo.nombre} del inventario local? Los equipos con reservas asociadas no se pueden eliminar."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onEliminarEquipo?.invoke(equipo.id)
                    equipoPendienteEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { equipoPendienteEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

// La descarga ocurre fuera del hilo principal. Si falla, la tarjeta del equipo sigue apareciendo.
@Composable
fun EquipoImagenRemota(url: String?, descripcion: String) {
    var imagen by remember(url) { mutableStateOf<Bitmap?>(null) }
    var cargaTerminada by remember(url) { mutableStateOf(url.isNullOrBlank()) }

    LaunchedEffect(url) {
        cargaTerminada = false
        imagen = if (url.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                cacheImagenesEduForal[url] ?: descargarImagen(url)?.also {
                    cacheImagenesEduForal[url] = it
                }
            }
        }
        cargaTerminada = true
    }

    if (imagen != null) {
        Image(
            bitmap = imagen!!.asImageBitmap(),
            contentDescription = descripcion,
            modifier = Modifier.fillMaxWidth().height(145.dp),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier.fillMaxWidth()
                .height(90.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                when {
                    !cargaTerminada -> "Cargando imagen..."
                    url.isNullOrBlank() -> "Sin imagen registrada"
                    else -> "Imagen no disponible"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun descargarImagen(url: String): Bitmap? {
    var conexion: HttpURLConnection? = null
    return try {
        conexion = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
            instanceFollowRedirects = true
            doInput = true
        }
        conexion.connect()
        if (conexion.responseCode in 200..299) {
            conexion.inputStream.use { BitmapFactory.decodeStream(it) }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        conexion?.disconnect()
    }
}
