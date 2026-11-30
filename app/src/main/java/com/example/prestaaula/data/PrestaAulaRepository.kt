package com.example.prestaaula.data

// Aqui conectamos las pantallas con Room Tambien estan las reglas principales para crear reservas retirar equipos y registrar devoluciones
// La idea de estos comentarios es explicar el codigo como apunte de clase


import androidx.room.withTransaction
import com.example.prestaaula.data.local.EquipoEntity
import com.example.prestaaula.data.local.PrestaAulaDatabase
import com.example.prestaaula.data.local.ReservaEntity
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.EstadoEquipo
import com.example.prestaaula.model.Reserva
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrestaAulaRepository(private val database: PrestaAulaDatabase) {
    private val equipoDao = database.equipoDao()
    private val reservaDao = database.reservaDao()


    fun observarEquipos(): Flow<List<Equipo>> = equipoDao.observarTodos().map { lista ->
        lista.map { entity -> entity.toModelo() }
    }

    // Mismo principio pero para las reservas
    fun observarReservas(): Flow<List<Reserva>> = reservaDao.observarTodas().map { lista ->
        lista.map { entity -> entity.toModelo() }
    }

    fun observarPendientesDevolucion(): Flow<List<Reserva>> =
        reservaDao.observarPendientesDevolucion().map { lista -> lista.map { it.toModelo() } }

    suspend fun agregarEquipo(nombre: String, descripcion: String, categoria: String) {
        equipoDao.insertar(
            EquipoEntity(
                nombre = nombre.trim(),
                descripcion = descripcion.trim(),
                categoria = categoria.trim().uppercase(Locale.ROOT),
                estado = EstadoEquipo.DISPONIBLE.name
            )
        )
    }


    suspend fun crearReserva(
        equipoId: String,
        docente: String,
        curso: String,
        fecha: String,
        horario: String
    ): Boolean = database.withTransaction {
        val id = equipoId.toLongOrNull() ?: return@withTransaction false
        val equipo = equipoDao.obtenerPorId(id) ?: return@withTransaction false
        if (!fechaValida(fecha)) return@withTransaction false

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

    suspend fun confirmarRetiro(reservaId: String): Boolean = database.withTransaction {
        val id = reservaId.toLongOrNull() ?: return@withTransaction false
        val reserva = reservaDao.obtenerPorId(id) ?: return@withTransaction false
        if (reserva.estado != "RESERVADA") return@withTransaction false
        reservaDao.actualizarEstado(id, "RETIRADA")
        equipoDao.actualizarEstado(reserva.equipoId, EstadoEquipo.PRESTADO.name)
        true
    }

    suspend fun registrarDevolucion(
        reservaId: String,
        estadoDevolucion: String,
        observaciones: String
    ): Boolean = database.withTransaction {
        val id = reservaId.toLongOrNull() ?: return@withTransaction false
        val reserva = reservaDao.obtenerPorId(id) ?: return@withTransaction false
        if (reserva.estado != "RETIRADA") return@withTransaction false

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
        true
    }

    private fun fechaValida(valor: String): Boolean {
        return try {
            val formato = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply { isLenient = false }
            val fecha = formato.parse(valor) ?: return false
            formato.format(fecha) == valor
        } catch (_: Exception) {
            false
        }
    }

    private fun EquipoEntity.toModelo() = Equipo(
        id = id.toString(),
        nombre = nombre,
        descripcion = descripcion,
        categoria = categoria,
        estado = EstadoEquipo.entries.firstOrNull { it.name == estado } ?: EstadoEquipo.DISPONIBLE
    )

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
