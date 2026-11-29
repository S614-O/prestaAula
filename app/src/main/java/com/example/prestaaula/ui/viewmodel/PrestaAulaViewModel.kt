package com.example.prestaaula.ui.viewmodel

// Este ViewModel guarda el estado principal de PrestaAula
// Tambien recibe las acciones de las pantallas y llama al repositorio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.prestaaula.PrestaAulaApplication
import com.example.prestaaula.data.PrestaAulaRepository
import com.example.prestaaula.model.Equipo
import com.example.prestaaula.model.EstadoEquipo
import com.example.prestaaula.model.Reserva
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class PrestaAulaViewModel(private val repositorio: PrestaAulaRepository) : ViewModel() {

    // MutableStateFlow queda privado porque solo el ViewModel debe cambiar el estado
    private val _uiState = MutableStateFlow(PrestaAulaUiState())

    // Las pantallas reciben esta version que solo permite observar los datos
    val uiState: StateFlow<PrestaAulaUiState> = _uiState.asStateFlow()

    // Guardamos que equipo se esta reservando para no depender de datos de la pantalla
    private var equipoIdSeleccionado: String? = null

    init {
        // combine junta los cambios de las tablas y prepara un solo estado para toda la app
        viewModelScope.launch {
            combine(
                repositorio.observarEquipos(),
                repositorio.observarReservas(),
                repositorio.observarPendientesDevolucion()
            ) { equipos, reservas, pendientes ->
                DatosRoom(equipos, reservas, pendientes)
            }.catch { _ ->
                // Si Room tiene un problema la app deja de cargar y muestra un mensaje
                _uiState.update {
                    it.copy(
                        cargando = false,
                        mensajeError = "No se pudieron cargar los datos guardados."
                    )
                }
            }.collect { datos ->
                _uiState.update { actual ->
                    // Las listas de hoy y proximas se preparan aqui para que la pantalla no las calcule
                    val hoy = datos.reservas.filter { it.esHoy && it.estado != "DEVUELTA" }
                    val proximas = datos.reservas.filter { !it.esHoy && it.estado != "DEVUELTA" }
                    val devueltas = datos.reservas.filter { it.estado == "DEVUELTA" }

                    val equipoDisponible = datos.equipos.any {
                        it.id == equipoIdSeleccionado && it.estado == EstadoEquipo.DISPONIBLE
                    }
                    val formulario = validarFormulario(
                        actual.formularioReserva.copy(equipoDisponible = equipoDisponible),
                        equipoDisponible
                    )

                    val notebooks = datos.equipos.filter {
                        it.categoria.equals("NOTEBOOKS", true) || it.categoria.equals("NOTEBOOK", true)
                    }
                    val proyectores = datos.equipos.filter {
                        it.categoria.equals("PROYECTORES", true) || it.categoria.equals("PROYECTOR", true)
                    }
                    val otros = datos.equipos.filterNot { it in notebooks || it in proyectores }

                    actual.copy(
                        equipos = datos.equipos,
                        notebooks = notebooks,
                        proyectores = proyectores,
                        otrosEquipos = otros,
                        reservas = datos.reservas,
                        devolucionesPendientes = datos.pendientes,
                        reservasHoy = hoy,
                        reservasProximas = proximas,
                        reservasDevueltas = devueltas,
                        reportes = calcularReportes(datos.equipos, datos.reservas),
                        formularioReserva = formulario,
                        cargando = false
                    )
                }
            }
        }
    }

    // El formulario se reinicia cuando se entra a reservar otro equipo
    fun iniciarFormularioReserva(equipoId: String) {
        equipoIdSeleccionado = equipoId
        _uiState.update { actual ->
            val equipoDisponible = actual.equipos.any {
                it.id == equipoId && it.estado == EstadoEquipo.DISPONIBLE
            }
            actual.copy(
                formularioReserva = validarFormulario(
                    ReservaFormularioUiState(equipoDisponible = equipoDisponible),
                    equipoDisponible
                ),
                mensajeError = null,
                mensajeExito = null
            )
        }
    }

    // Cada campo avisa al ViewModel cuando cambia
    fun actualizarDocente(valor: String) = actualizarFormulario { copy(docente = valor) }
    fun actualizarCurso(valor: String) = actualizarFormulario { copy(curso = valor) }
    fun actualizarHorario(valor: String) = actualizarFormulario { copy(horario = valor) }

    // El calendario entrega los milisegundos y aqui los convertimos al formato que guardamos en Room
    fun seleccionarFecha(fechaUtcMillis: Long) {
        val fechaTexto = SimpleDateFormat("dd-MM-yyyy", Locale.forLanguageTag("es-CL")).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(fechaUtcMillis))

        actualizarFormulario {
            copy(fecha = fechaTexto, horario = "")
        }
    }

    private fun actualizarFormulario(
        cambio: ReservaFormularioUiState.() -> ReservaFormularioUiState
    ) {
        _uiState.update { actual ->
            val nuevoFormulario = actual.formularioReserva.cambio()
            actual.copy(
                formularioReserva = validarFormulario(nuevoFormulario, nuevoFormulario.equipoDisponible),
                mensajeError = null
            )
        }
    }

    // Aqui se revisa si todos los datos tienen sentido antes de permitir guardar
    private fun validarFormulario(
        formulario: ReservaFormularioUiState,
        equipoDisponible: Boolean
    ): ReservaFormularioUiState {
        val bloques = obtenerBloquesParaFecha(formulario.fecha)
        val viernes = esViernes(formulario.fecha)
        val errorDocente = if (formulario.mostrarErrores && formulario.docente.isBlank()) {
            "Escribe el nombre del docente"
        } else null
        val errorCurso = if (formulario.mostrarErrores && formulario.curso !in formulario.cursosDisponibles) {
            "Selecciona un curso"
        } else null
        val errorFecha = if (formulario.mostrarErrores && formulario.fecha.isBlank()) {
            "Selecciona la fecha de la reserva"
        } else if (formulario.mostrarErrores && !fechaEscolarValida(formulario.fecha)) {
            "Elige un dia habil que no haya pasado"
        } else null
        val errorHorario = if (formulario.mostrarErrores && formulario.horario !in bloques) {
            if (bloques.isEmpty()) "Primero selecciona una fecha valida" else "Selecciona un bloque horario"
        } else null
        val errorEquipo = if (formulario.mostrarErrores && !equipoDisponible) {
            "Este equipo no esta disponible para reservar"
        } else null

        val valido = equipoDisponible &&
            formulario.docente.isNotBlank() &&
            formulario.curso in formulario.cursosDisponibles &&
            fechaEscolarValida(formulario.fecha) &&
            formulario.horario in bloques

        return formulario.copy(
            bloquesDisponibles = bloques,
            equipoDisponible = equipoDisponible,
            esViernes = viernes,
            formularioValido = valido,
            errorDocente = errorDocente,
            errorCurso = errorCurso,
            errorFecha = errorFecha,
            errorHorario = errorHorario,
            errorEquipo = errorEquipo
        )
    }

    // El ViewModel vuelve a revisar todos los datos antes de guardar la reserva
    fun crearReserva(alTerminar: (Boolean) -> Unit) {
        val estado = _uiState.value
        val equipoId = equipoIdSeleccionado
        val equipoDisponible = estado.equipos.any {
            it.id == equipoId && it.estado == EstadoEquipo.DISPONIBLE
        }
        val formulario = validarFormulario(
            estado.formularioReserva.copy(mostrarErrores = true),
            equipoDisponible
        )

        // Mostramos los errores de cada campo antes de intentar guardar
        _uiState.update {
            it.copy(
                formularioReserva = formulario,
                mensajeError = if (formulario.formularioValido) null else "Revisa los campos marcados antes de continuar"
            )
        }

        if (!formulario.formularioValido || equipoId == null) {
            alTerminar(false)
            return
        }

        ejecutarOperacion(
            mensajeExito = "La reserva se guardó correctamente",
            mensajeError = "No se pudo guardar la reserva. Comprueba la disponibilidad y el horario.",
            operacion = {
                repositorio.crearReserva(
                    equipoId = equipoId,
                    docente = formulario.docente,
                    curso = formulario.curso,
                    fecha = formulario.fecha,
                    horario = formulario.horario
                )
            },
            alTerminar = alTerminar
        )
    }

    // Al abrir el formulario de equipo lo dejamos limpio
    fun iniciarFormularioEquipo() {
        _uiState.update {
            it.copy(
                formularioEquipo = EquipoFormularioUiState(),
                mensajeError = null,
                mensajeExito = null
            )
        }
    }

    fun actualizarNombreEquipo(valor: String) = actualizarFormularioEquipo { copy(nombre = valor) }
    fun actualizarDescripcionEquipo(valor: String) = actualizarFormularioEquipo { copy(descripcion = valor) }
    fun actualizarCategoriaEquipo(valor: String) = actualizarFormularioEquipo { copy(categoria = valor) }

    private fun actualizarFormularioEquipo(
        cambio: EquipoFormularioUiState.() -> EquipoFormularioUiState
    ) {
        _uiState.update { actual ->
            val formulario = validarFormularioEquipo(cambio(actual.formularioEquipo))
            actual.copy(
                formularioEquipo = formulario,
                mensajeError = null
            )
        }
    }

    // Revisamos los campos del equipo y dejamos un mensaje sencillo si falta algo
    private fun validarFormularioEquipo(
        formulario: EquipoFormularioUiState
    ): EquipoFormularioUiState {
        val errorNombre = if (formulario.mostrarErrores && formulario.nombre.isBlank()) {
            "Escribe el nombre del equipo"
        } else null
        val errorDescripcion = if (formulario.mostrarErrores && formulario.descripcion.isBlank()) {
            "Escribe una descripcion"
        } else null

        return formulario.copy(
            formularioValido = formulario.nombre.isNotBlank() && formulario.descripcion.isNotBlank(),
            errorNombre = errorNombre,
            errorDescripcion = errorDescripcion
        )
    }

    // Los datos del equipo se revisan aqui antes de mandarlos al repositorio
    fun agregarEquipo(alTerminar: (Boolean) -> Unit) {
        val formulario = validarFormularioEquipo(
            _uiState.value.formularioEquipo.copy(mostrarErrores = true)
        )
        _uiState.update {
            it.copy(
                formularioEquipo = formulario,
                mensajeError = if (formulario.formularioValido) null else "Revisa los campos marcados"
            )
        }

        if (!formulario.formularioValido) {
            alTerminar(false)
            return
        }

        ejecutarOperacion(
            mensajeExito = "El equipo se registró correctamente.",
            mensajeError = "No se pudo registrar el equipo.",
            operacion = {
                repositorio.agregarEquipo(
                    formulario.nombre.trim(),
                    formulario.descripcion.trim(),
                    formulario.categoria
                )
                true
            },
            alTerminar = { guardado ->
                if (guardado) {
                    _uiState.update { it.copy(formularioEquipo = EquipoFormularioUiState()) }
                }
                alTerminar(guardado)
            }
        )
    }

    // Cada tarjeta de devolucion tiene su propio estado y sus propias observaciones
    fun actualizarEstadoDevolucion(reservaId: String, estado: String) {
        _uiState.update { actual ->
            val formulario = actual.formulariosDevolucion[reservaId] ?: DevolucionFormularioUiState()
            actual.copy(
                formulariosDevolucion = actual.formulariosDevolucion +
                    (reservaId to formulario.copy(estado = estado)),
                mensajeError = null
            )
        }
    }

    fun actualizarObservacionesDevolucion(reservaId: String, observaciones: String) {
        _uiState.update { actual ->
            val formulario = actual.formulariosDevolucion[reservaId] ?: DevolucionFormularioUiState()
            actual.copy(
                formulariosDevolucion = actual.formulariosDevolucion +
                    (reservaId to formulario.copy(observaciones = observaciones)),
                mensajeError = null
            )
        }
    }

    // El resultado del retiro lo controla el repositorio porque ahi se actualizan dos tablas
    fun confirmarRetiro(reservaId: String) {
        ejecutarOperacion(
            mensajeExito = "Retiro confirmado. El equipo queda como prestado.",
            mensajeError = "No se pudo confirmar el retiro. Comprueba el estado de la reserva.",
            operacion = { repositorio.confirmarRetiro(reservaId) }
        )
    }

    // Lo mismo pasa al devolver un equipo se actualiza la reserva y el inventario juntos
    fun registrarDevolucion(reservaId: String) {
        val formulario = _uiState.value.formulariosDevolucion[reservaId]
            ?: DevolucionFormularioUiState()

        ejecutarOperacion(
            mensajeExito = "Devolución registrada correctamente.",
            mensajeError = "No se pudo registrar la devolución.",
            operacion = {
                repositorio.registrarDevolucion(
                    reservaId,
                    formulario.estado,
                    formulario.observaciones
                )
            },
            alTerminar = { guardada ->
                if (guardada) {
                    _uiState.update {
                        it.copy(formulariosDevolucion = it.formulariosDevolucion - reservaId)
                    }
                }
            }
        )
    }

    // Esta funcion se usa para mostrar carga exito o error en las operaciones de Room
    private fun ejecutarOperacion(
        mensajeExito: String,
        mensajeError: String,
        operacion: suspend () -> Boolean,
        alTerminar: (Boolean) -> Unit = {}
    ) {
        if (_uiState.value.operacionEnCurso) {
            alTerminar(false)
            return
        }

        // Se actualiza altiro para evitar que un doble toque lance dos operaciones
        _uiState.update {
            it.copy(operacionEnCurso = true, mensajeError = null, mensajeExito = null)
        }

        viewModelScope.launch {
            val resultado = try {
                operacion()
            } catch (cancelado: CancellationException) {
                // No atrapamos la cancelacion porque viewModelScope la usa al cerrar el ViewModel
                throw cancelado
            } catch (_: Exception) {
                false
            }

            _uiState.update {
                it.copy(
                    operacionEnCurso = false,
                    mensajeError = if (resultado) null else mensajeError,
                    mensajeExito = if (resultado) mensajeExito else null
                )
            }
            alTerminar(resultado)
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeError = null, mensajeExito = null) }
    }

    // Los calculos de reportes se hacen aca y la pantalla recibe los resultados listos
    private fun calcularReportes(equipos: List<Equipo>, reservas: List<Reserva>): ReportesUiState {
        val ahora = Calendar.getInstance()
        val prestamosMes = reservas.count { reserva ->
            val fecha = Calendar.getInstance().apply { timeInMillis = reserva.creadaEn }
            fecha.get(Calendar.MONTH) == ahora.get(Calendar.MONTH) &&
                fecha.get(Calendar.YEAR) == ahora.get(Calendar.YEAR)
        }

        val incidencias = reservas
            .filter { it.estadoDevolucion != null && it.estadoDevolucion != "Buen estado" }
            .groupBy { it.equipoNombre }
            .map { (nombre, lista) -> IncidenciaUiState(nombre, lista.size) }
            .sortedByDescending { it.cantidad }

        return ReportesUiState(
            prestamosMes = prestamosMes,
            equiposEnMantencion = equipos.count { it.estado == EstadoEquipo.MANTENCION },
            totalIncidencias = incidencias.sumOf { it.cantidad },
            equiposConIncidencias = incidencias,
            historialReciente = reservas.sortedByDescending { it.creadaEn }.take(6)
        )
    }

    // Revisa que la fecha exista que no sea pasada y que sea de lunes a viernes
    private fun fechaEscolarValida(valor: String): Boolean {
        val fecha = convertirFecha(valor) ?: return false
        val calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = fecha }
        val dia = calendario.get(Calendar.DAY_OF_WEEK)
        if (dia == Calendar.SATURDAY || dia == Calendar.SUNDAY) return false

        val hoy = Calendar.getInstance()
        val hoyUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(hoy.get(Calendar.YEAR), hoy.get(Calendar.MONTH), hoy.get(Calendar.DAY_OF_MONTH))
        }
        return !fecha.before(hoyUtc.time)
    }

    private fun obtenerBloquesParaFecha(valor: String): List<String> {
        val fecha = convertirFecha(valor) ?: return emptyList()
        val calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = fecha }
        return if (calendario.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
            bloquesViernes
        } else if (fechaEscolarValida(valor)) {
            bloquesLunesAJueves
        } else {
            emptyList()
        }
    }

    private fun esViernes(valor: String): Boolean {
        val fecha = convertirFecha(valor) ?: return false
        val calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = fecha }
        return calendario.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    private fun convertirFecha(valor: String): Date? {
        return try {
            val formato = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val fecha = formato.parse(valor) ?: return null
            if (formato.format(fecha) != valor) null else fecha
        } catch (_: Exception) {
            null
        }
    }

    // Factory para crear el ViewModel con el repositorio que esta en Application
    companion object {
        private val bloquesLunesAJueves = listOf(
            "08:00 - 08:45", "08:45 - 09:30", "09:50 - 10:35", "10:35 - 11:20",
            "11:40 - 12:25", "12:25 - 13:10", "13:55 - 14:40", "14:40 - 15:25"
        )
        private val bloquesViernes = listOf(
            "08:00 - 08:45", "08:45 - 09:30", "09:45 - 10:30",
            "10:30 - 11:15", "11:30 - 12:15", "12:15 - 13:00"
        )

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrestaAulaApplication
                PrestaAulaViewModel(app.repositorio)
            }
        }
    }

    // Datos que llegan de las tres consultas observadas de Room
    private data class DatosRoom(
        val equipos: List<Equipo>,
        val reservas: List<Reserva>,
        val pendientes: List<Reserva>
    )
}
