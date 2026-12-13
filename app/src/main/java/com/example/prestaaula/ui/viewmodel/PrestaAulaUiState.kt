package com.example.prestaaula.ui.viewmodel

import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.Reserva

// Este archivo junta los datos que necesitan las pantallas
// Asi no tenemos que pasar muchas listas y valores por separado

data class PrestaAulaUiState(
    val equipos: List<Equipo> = emptyList(),
    val categorias: List<String> = emptyList(),
    val notebooks: List<Equipo> = emptyList(),
    val proyectores: List<Equipo> = emptyList(),
    val otrosEquipos: List<Equipo> = emptyList(),
    val reservas: List<Reserva> = emptyList(),
    val reservasPorRetirar: List<Reserva> = emptyList(),
    val devolucionesPendientes: List<Reserva> = emptyList(),
    val reservasHoy: List<Reserva> = emptyList(),
    val reservasProximas: List<Reserva> = emptyList(),
    val reservasDevueltas: List<Reserva> = emptyList(),
    val reservasCanceladas: List<Reserva> = emptyList(),
    val reportes: ReportesUiState = ReportesUiState(),
    val formularioReserva: ReservaFormularioUiState = ReservaFormularioUiState(),
    val formularioEquipo: EquipoFormularioUiState = EquipoFormularioUiState(),
    val formulariosDevolucion: Map<String, DevolucionFormularioUiState> = emptyMap(),
    val cargando: Boolean = true,
    val sincronizandoInventario: Boolean = false,
    val mensajeInventario: String? = null,
    val operacionEnCurso: Boolean = false,
    val mensajeError: String? = null,
    val mensajeExito: String? = null
)

// Datos ya preparados para la pantalla de reportes
// La pantalla solamente tiene que mostrarlos

data class ReportesUiState(
    val prestamosMes: Int = 0,
    val equiposEnMantencion: Int = 0,
    val totalIncidencias: Int = 0,
    val equiposConIncidencias: List<IncidenciaUiState> = emptyList(),
    val historialReciente: List<Reserva> = emptyList()
)

data class IncidenciaUiState(
    val equipoNombre: String,
    val cantidad: Int
)

// Aqui se guardan los valores del formulario mientras se esta haciendo una reserva
// Los cursos y horarios tambien se entregan desde el ViewModel

data class ReservaFormularioUiState(
    val docente: String = "",
    val curso: String = "",
    val fecha: String = "",
    val horario: String = "",
    val cursosDisponibles: List<String> = crearCursosEscolares(),
    val bloquesDisponibles: List<String> = emptyList(),
    val equipoDisponible: Boolean = false,
    val esViernes: Boolean = false,
    val formularioValido: Boolean = false,
    // Estos mensajes se muestran cuando se intenta guardar y falta algun dato
    val mostrarErrores: Boolean = false,
    val errorDocente: String? = null,
    val errorCurso: String? = null,
    val errorFecha: String? = null,
    val errorHorario: String? = null,
    val errorEquipo: String? = null
)

// Lista de cursos que se pueden elegir desde primero basico hasta cuarto medio
private fun crearCursosEscolares(): List<String> = buildList {
    for (grado in 1..8) {
        add("$grado° Básico A")
        add("$grado° Básico B")
    }
    for (grado in 1..4) {
        add("$grado° Medio A")
        add("$grado° Medio B")
    }
}

// Estado del formulario que usa el encargado para registrar un recurso
// La validacion de los campos se hace en el ViewModel

data class EquipoFormularioUiState(
    val codigo: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val categoria: String = "Computación",
    val ubicacion: String = "",
    val estadoInicial: String = "DISPONIBLE",
    val imagenUrl: String = "",
    val categoriasDisponibles: List<String> = emptyList(),
    val formularioValido: Boolean = false,
    val mostrarErrores: Boolean = false,
    val errorCategoria: String? = null,
    val errorNombre: String? = null,
    val errorDescripcion: String? = null,
    val errorImagenUrl: String? = null
)

// Cada reserva retirada puede tener sus propios datos de devolucion

data class DevolucionFormularioUiState(
    val estado: String = "Buen estado",
    val observaciones: String = "",
    val mostrarErrores: Boolean = false,
    val errorEstado: String? = null,
    val errorObservaciones: String? = null
)
