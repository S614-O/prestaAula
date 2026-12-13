package com.example.prestaaula.data

// Aqui conectamos las pantallas con Room Tambien estan las reglas principales para crear reservas retirar equipos y registrar devoluciones
// La idea de estos comentarios es explicar el codigo como apunte de clase


import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.withTransaction
import com.example.prestaaula.data.local.EquipoEntity
import com.example.prestaaula.data.local.CategoriaEntity
import com.example.prestaaula.data.local.PrestaAulaDatabase
import com.example.prestaaula.data.local.ReservaEntity
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.EstadoEquipo
import com.example.prestaaula.model.Reserva
import com.example.prestaaula.red.ConexionEduForal
import com.example.prestaaula.red.EquipoEduForalDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import java.io.IOException

// las pantallas no hacen SQL directamente llaman a este repositorio
class PrestaAulaRepository(private val database: PrestaAulaDatabase, private val context: Context) {
    private val equipoDao = database.equipoDao()
    private val reservaDao = database.reservaDao()
    private val categoriaDao = database.categoriaDao()

    // La misma lista incluye los equipos propios y los 24 equipos sincronizados desde EduForal.
    // Room permite que el inventario se siga mostrando cuando el dispositivo queda sin Internet.
    fun observarEquipos(): Flow<List<Equipo>> = equipoDao.observarTodos().map { lista ->
        lista.map { entity -> entity.toModelo() }
    }

    // La primera instalación crea las categorías de uso habitual del CRA.
    suspend fun inicializarCategorias() {
        if (categoriaDao.contarTodas() == 0) {
            listOf("Computación", "Proyección", "Tablets", "Audio", "Video", "Accesorios", "Robótica")
                .forEach { categoriaDao.insertarSiNoExiste(CategoriaEntity(nombre = it)) }
        }
    }

    fun observarCategorias(): Flow<List<String>> = categoriaDao.observarActivas()

    suspend fun agregarCategoria(nombre: String) {
        val limpia = nombre.trim().replace(Regex("\\s+"), " ")
        require(limpia.length in 2..35) { "La categoría debe tener entre 2 y 35 caracteres." }
        database.withTransaction {
            val error = validarNombreCategoria(limpia, categoriaDao.obtenerNombresActivos())
            require(error == null) { error ?: "Nombre de categoría no válido." }
            val existente = categoriaDao.obtenerPorNombre(limpia)
            if (existente != null) {
                categoriaDao.activar(existente.nombre)
            } else {
                categoriaDao.insertarSiNoExiste(CategoriaEntity(nombre = limpia))
            }
        }
    }

    // Quitar una categoría solo la desactiva: los equipos históricos conservan su texto.
    suspend fun eliminarCategoria(nombre: String) {
        database.withTransaction {
            val categoria = categoriaDao.obtenerPorNombre(nombre)
                ?: throw IllegalArgumentException("La categoría ya no existe.")
            if (!categoria.activa) throw IllegalArgumentException("La categoría ya estaba desactivada.")
            categoriaDao.desactivar(categoria.nombre)
        }
    }

    // Comprobamos la conexión antes de reservar o consultar la API.
    fun hayInternet(): Boolean {
        val administrador = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val red = administrador.activeNetwork ?: return false
        val capacidades = administrador.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    // Descarga el catálogo v2 y actualiza las filas existentes en lugar de borrarlas.
    // Así no se duplican equipos ni se rompen las reservas que apuntan al ID de Room.
    suspend fun sincronizarInventarioEduForal(): Int {
        if (!hayInternet()) throw IOException("No hay conexión a Internet.")

        val equipos = equiposSinDuplicados(ConexionEduForal.api.listarEquipos().equipos)
        database.withTransaction {
            // Las categorías nuevas del catálogo se agregan solo si nunca se administraron.
            equipos.map { it.categoria.trim() }.filter { it.isNotBlank() }.distinct()
                .forEach { categoria ->
                    if (categoriaDao.obtenerPorNombre(categoria) == null) {
                        categoriaDao.insertarSiNoExiste(CategoriaEntity(nombre = categoria))
                    }
                }
            // Elimina copias antiguas de productos v1 que no estén ligadas a reservas.
            equipoDao.eliminarProductosAntiguosSinReservas()
            equipos.forEach { remoto ->
                val estadoLocal = estadoApiAEstadoLocal(remoto)
                val existente = equipoDao.obtenerPorApiId(remoto.id)
                if (existente == null) {
                    equipoDao.insertar(
                        EquipoEntity(
                            nombre = remoto.nombre,
                            descripcion = remoto.descripcion,
                            categoria = remoto.categoria,
                            estado = estadoLocal,
                            apiId = remoto.id,
                            origen = "EDUFORAL",
                            codigo = remoto.codigo,
                            ubicacion = remoto.ubicacion,
                            disponibleApi = remoto.disponible,
                            estadoApi = remoto.estado,
                            imagenUrl = remoto.imagenUrl
                        )
                    )
                } else {
                    equipoDao.actualizarEquipoRemoto(
                        apiId = remoto.id,
                        nombre = remoto.nombre,
                        descripcion = remoto.descripcion,
                        categoria = remoto.categoria,
                        estado = estadoLocal,
                        codigo = remoto.codigo,
                        ubicacion = remoto.ubicacion,
                        disponibleApi = remoto.disponible,
                        estadoApi = remoto.estado,
                        imagenUrl = remoto.imagenUrl,
                        actualizadoEn = System.currentTimeMillis()
                    )
                }
            }
        }
        return equipos.size
    }

    private fun estadoApiAEstadoLocal(equipo: EquipoEduForalDto): String = when (equipo.estado.lowercase()) {
        "mantencion", "mantenimiento", "en mantencion", "en mantenimiento" -> EstadoEquipo.MANTENCION.name
        "prestado" -> EstadoEquipo.PRESTADO.name
        "disponible" -> if (equipo.disponible) EstadoEquipo.DISPONIBLE.name else EstadoEquipo.PRESTADO.name
        else -> if (equipo.disponible) EstadoEquipo.DISPONIBLE.name else EstadoEquipo.PRESTADO.name
    }

    // Mismo principio pero para las reservas
    fun observarReservas(): Flow<List<Reserva>> = reservaDao.observarTodas().map { lista ->
        lista.map { entity -> entity.toModelo() }
    }

    // Solo trae reservas que ya fueron retiradas y todavia no se devuelven
    fun observarPendientesDevolucion(): Flow<List<Reserva>> =
        reservaDao.observarPendientesDevolucion().map { lista -> lista.map { it.toModelo() } }

    // El código CRA se genera automáticamente dentro de la transacción para evitar duplicados.
    suspend fun siguienteCodigoCra(): String {
        val siguiente = (equipoDao.obtenerMayorNumeroCodigoCra() ?: 0) + 1
        return "CRA-${siguiente.toString().padStart(3, '0')}"
    }

    suspend fun agregarEquipo(
        nombre: String,
        descripcion: String,
        categoria: String,
        ubicacion: String?,
        estadoInicial: String,
        imagenUrl: String?,
        foto: ByteArray? = null
    ): String = database.withTransaction {
        val categoriaActiva = categoriaDao.obtenerPorNombre(categoria)?.activa == true
        require(categoriaActiva) { "Selecciona una categoría activa administrada por Administración." }
        val codigoGenerado = siguienteCodigoCra()
        equipoDao.insertar(
            EquipoEntity(
                codigo = codigoGenerado,
                nombre = nombre.trim(),
                descripcion = descripcion.trim(),
                categoria = categoria.trim(),
                ubicacion = ubicacion?.trim()?.ifBlank { null },
                estado = estadoInicial,
                imagenUrl = imagenUrl?.trim()?.ifBlank { null },
                foto = foto
            )
        )
        codigoGenerado
    }

    // La eliminación remota se confirma antes de quitar la copia local de Room.
    // Si EduForal no ofrece DELETE (405/501), el elemento permanece en el inventario.
    suspend fun eliminarEquipo(equipoId: String) {
        val id = equipoId.toLongOrNull()
            ?: throw IllegalArgumentException("El identificador del equipo no es válido.")
        val equipo = equipoDao.obtenerPorId(id)
            ?: throw IllegalArgumentException("El equipo ya no existe en el inventario.")

        if (tieneReservasActivas(id)) {
            throw IllegalStateException(
                "No se puede eliminar ${equipo.codigo ?: equipo.nombre}: tiene una reserva vigente o un préstamo pendiente de devolución."
            )
        }

        // Solo los registros del catálogo v2 tienen código CRA y pertenecen al endpoint actual.
        // Los antiguos productos v1 (por ejemplo, categorías como NOTEBOOKS sin código CRA)
        // se retiran de Room localmente; no se envía su ID antiguo al DELETE de equipos v2.
        if (requiereEliminacionRemota(equipo.origen, equipo.codigo)) {
            if (!hayInternet()) throw IOException("No hay Internet. No se pudo solicitar la eliminación a EduForal; el equipo se conserva.")
            val idRemoto = equipo.apiId
                ?: throw IllegalStateException("El equipo remoto no tiene un identificador de EduForal.")
            val respuesta = ConexionEduForal.api.eliminarEquipo(idRemoto)
            if (!respuesta.isSuccessful) {
                val detalle = when (respuesta.code()) {
                    404 -> "EduForal no encontró el equipo o no tiene disponible la ruta de eliminación (HTTP 404). El elemento se conserva en Room."
                    405, 501 -> "La API de práctica no permite eliminar equipos (HTTP ${respuesta.code()}). El elemento se conserva en Room."
                    else -> "EduForal rechazó la eliminación (HTTP ${respuesta.code()}). El elemento se conserva en Room."
                }
                throw IllegalStateException(detalle)
            }
        }

        database.withTransaction {
            // La verificación se repite dentro de la transacción antes de modificar el inventario.
            if (tieneReservasActivas(id)) {
                throw IllegalStateException("El equipo tiene una reserva vigente o un préstamo pendiente y se conserva.")
            }
            val historial = reservaDao.contarPorEquipo(id)
            if (historial > 0) {
                // No borramos reservas canceladas/devueltas; ocultamos solo el dispositivo del inventario.
                val ocultado = equipoDao.ocultarPorId(id)
                if (ocultado == 0) throw IllegalStateException("No se pudo quitar el equipo del inventario.")
            } else {
                val eliminados = equipoDao.eliminarPorId(id)
                if (eliminados == 0) throw IllegalStateException("No se pudo quitar el equipo del inventario local.")
            }
        }
    }

    // Las reservas canceladas, devueltas o RESERVADAS con fecha pasada son historial, no bloqueos.
    // Una reserva con fecha inválida se considera activa por seguridad.
    private suspend fun tieneReservasActivas(equipoId: Long): Boolean {
        val hoy = SimpleDateFormat("dd-MM-yyyy", Locale.ROOT).format(Date())
        return reservaDao.obtenerPorEquipo(equipoId).any { reserva ->
            reservaImpideEliminarEquipo(reserva.estado, reserva.fecha, hoy)
        }
    }

    // Antes de guardar revisamos que exista el equipo y que el horario no este ocupado
    // esta operacion devuelve true si se guardo y false si fallo alguna revision
    suspend fun crearReserva(
        equipoId: String,
        docente: String,
        curso: String,
        fecha: String,
        horario: String
    ): Boolean {
        // La regla también se aplica aquí para que ninguna pantalla pueda saltarse el bloqueo.
        if (!hayInternet()) return false

        return database.withTransaction {
            val id = equipoId.toLongOrNull() ?: return@withTransaction false
            val equipo = equipoDao.obtenerPorId(id) ?: return@withTransaction false
            if (validarFechaReserva(fecha) != ResultadoFechaReserva.VALIDA) return@withTransaction false

            // Revisamos el bloque y usamos la regla que tambien probamos con JUnit y MockK.
            val bloqueOcupado = reservaDao.existeConflicto(id, fecha, horario)
            val consultaEquipos = object : ConsultaEquipos {
                override fun disponible(id: Long): Boolean {
                    return equipo.id == id && equipo.estado == EstadoEquipo.DISPONIBLE.name
                }
            }
            val sePuedeReservar = permiteReservar(
                id = id,
                bloqueOcupado = bloqueOcupado,
                consulta = consultaEquipos
            )
            if (!sePuedeReservar) return@withTransaction false

            reservaDao.insertar(
                ReservaEntity(
                    equipoId = equipo.id,
                    equipoNombre = equipo.nombre,
                    docente = docente.trim(),
                    curso = curso.trim(),
                    fecha = fecha.trim(),
                    horario = horario.trim()
                )
            )
            true
        }
    }

    // Una reserva cancelada deja libre el bloque para otra solicitud.
    suspend fun cancelarReserva(reservaId: String): ResultadoCancelacion = database.withTransaction {
        val id = reservaId.toLongOrNull()
            ?: return@withTransaction ResultadoCancelacion.RESERVA_NO_ENCONTRADA
        val reserva = reservaDao.obtenerPorId(id)
        val resultado = validarCancelacion(reservaExiste = reserva != null, estadoReserva = reserva?.estado)
        if (resultado != ResultadoCancelacion.CANCELADA) return@withTransaction resultado
        reservaDao.actualizarEstado(id, "CANCELADA")
        ResultadoCancelacion.CANCELADA
    }

    // Validamos nuevamente la reserva y el equipo dentro de una sola transaccion.
    suspend fun confirmarRetiro(reservaId: String): ResultadoRetiro = database.withTransaction {
        val id = reservaId.toLongOrNull() ?: return@withTransaction ResultadoRetiro.RESERVA_NO_ENCONTRADA
        val reserva = reservaDao.obtenerPorId(id)
        if (reserva == null) return@withTransaction ResultadoRetiro.RESERVA_NO_ENCONTRADA
        val equipo = equipoDao.obtenerPorId(reserva.equipoId)

        val validacion = validarRetiro(
            reservaExiste = true,
            estadoReserva = reserva.estado,
            equipoExiste = equipo != null,
            estadoEquipo = equipo?.estado
        )
        if (validacion != ResultadoRetiro.CONFIRMADO) return@withTransaction validacion

        reservaDao.actualizarEstado(id, "RETIRADA")
        equipoDao.actualizarEstado(reserva.equipoId, EstadoEquipo.PRESTADO.name)
        ResultadoRetiro.CONFIRMADO
    }

    // Solo se registra la devolucion cuando el formulario y la reserva son validos.
    suspend fun registrarDevolucion(
        reservaId: String,
        estadoDevolucion: String,
        observaciones: String
    ): ResultadoDevolucion = database.withTransaction {
        val validacionFormulario = validarDatosDevolucion(estadoDevolucion, observaciones)
        if (validacionFormulario != ResultadoDevolucion.DATOS_VALIDOS) {
            return@withTransaction validacionFormulario
        }

        val id = reservaId.toLongOrNull() ?: return@withTransaction ResultadoDevolucion.RESERVA_NO_ENCONTRADA
        val reserva = reservaDao.obtenerPorId(id)
            ?: return@withTransaction ResultadoDevolucion.RESERVA_NO_ENCONTRADA
        if (reserva.estado != "RETIRADA") return@withTransaction ResultadoDevolucion.RESERVA_NO_RETIRADA

        reservaDao.registrarDevolucion(
            id = id,
            estadoDevolucion = estadoDevolucion,
            observaciones = observaciones.trim(),
            fechaDevolucion = System.currentTimeMillis()
        )
        val nuevoEstadoEquipo = if (estadoDevolucion == "Buen estado") {
            EstadoEquipo.DISPONIBLE.name
        } else {
            EstadoEquipo.MANTENCION.name
        }
        equipoDao.actualizarEstado(reserva.equipoId, nuevoEstadoEquipo)
        ResultadoDevolucion.DATOS_VALIDOS
    }

    // Convierte la fila de Room en un objeto mas comodo para la interfaz
    private fun EquipoEntity.toModelo() = Equipo(
        id = id.toString(),
        nombre = nombre,
        descripcion = descripcion,
        categoria = categoria,
        estado = EstadoEquipo.entries.firstOrNull { it.name == estado } ?: EstadoEquipo.DISPONIBLE,
        foto = foto,
        codigo = codigo,
        ubicacion = ubicacion,
        imagenUrl = imagenUrl,
        esRemoto = origen == "EDUFORAL"
    )

    // Tambien calculamos si la reserva es de hoy para separar las listas en pantalla
    private fun ReservaEntity.toModelo(): Reserva {
        val hoy = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
        return Reserva(
            id = id.toString(),
            equipoId = equipoId.toString(),
            equipoNombre = equipoNombre,
            docente = docente,
            curso = curso,
            fecha = fecha,
            horario = horario,
            estado = estado,
            esHoy = fecha == hoy,
            estadoDevolucion = estadoDevolucion,
            observacionesDevolucion = observacionesDevolucion,
            creadaEn = creadaEn,
            fechaDevolucion = fechaDevolucion
        )
    }
}
