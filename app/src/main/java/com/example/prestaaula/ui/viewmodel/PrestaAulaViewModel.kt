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
import com.example.prestaaula.data.ResultadoDevolucion
import com.example.prestaaula.data.ResultadoCancelacion
import com.example.prestaaula.data.ResultadoFechaReserva
import com.example.prestaaula.data.ResultadoRetiro
import com.example.prestaaula.data.validarDatosDevolucion
import com.example.prestaaula.data.validarFechaReserva
import com.example.prestaaula.data.validarUrlImagenEquipo
import com.example.prestaaula.data.generarCodigoCraAutomatico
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
        // Las categorías se guardan en Room y Administración decide cuáles quedan activas.
        viewModelScope.launch {
            repositorio.inicializarCategorias()
            repositorio.observarCategorias().collect { categorias ->
                _uiState.update { actual ->
                    val categoriaActual = actual.formularioEquipo.categoria
                    val categoriaElegida = if (categoriaActual in categorias) categoriaActual else categorias.firstOrNull().orEmpty()
                    val formulario = validarFormularioEquipo(
                        actual.formularioEquipo.copy(
                            categoriasDisponibles = categorias,
                            categoria = categoriaElegida
                        )
                    )
                    actual.copy(categorias = categorias, formularioEquipo = formulario)
                }
            }
        }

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
                    val hoy = datos.reservas.filter {
                        it.esHoy && it.estado != "DEVUELTA" && it.estado != "CANCELADA"
                    }
                    val proximas = datos.reservas.filter {
                        !it.esHoy && it.estado != "DEVUELTA" && it.estado != "CANCELADA"
                    }
                    val devueltas = datos.reservas.filter { it.estado == "DEVUELTA" }
                    val canceladas = datos.reservas.filter { it.estado == "CANCELADA" }

                    val equipoDisponible = datos.equipos.any {
                        it.id == equipoIdSeleccionado && it.estado == EstadoEquipo.DISPONIBLE
                    }
                    val formulario = validarFormulario(
                        actual.formularioReserva.copy(equipoDisponible = equipoDisponible),
                        equipoDisponible
                    )

                    val notebooks = datos.equipos.filter {
                        it.categoria.contains("comput", true) ||
                            it.categoria.contains("notebook", true) ||
                            it.categoria.equals("NOTEBOOKS", true)
                    }
                    val proyectores = datos.equipos.filter {
                        it.categoria.contains("proyecc", true) ||
                            it.categoria.equals("PROYECTORES", true) ||
                            it.categoria.equals("PROYECTOR", true)
                    }
                    val otros = datos.equipos.filterNot { it in notebooks || it in proyectores }

                    actual.copy(
                        equipos = datos.equipos,
                        notebooks = notebooks,
                        proyectores = proyectores,
                        otrosEquipos = otros,
                        reservas = datos.reservas,
                        reservasPorRetirar = datos.reservas.filter { it.estado == "RESERVADA" },
                        devolucionesPendientes = datos.pendientes,
                        reservasHoy = hoy,
                        reservasProximas = proximas,
                        reservasDevueltas = devueltas,
                        reservasCanceladas = canceladas,
                        reportes = calcularReportes(datos.equipos, datos.reservas),
                        formularioReserva = formulario,
                        cargando = false
                    )
                }
            }
        }
        sincronizarInventario()
    }

    // Al abrir PrestaAula se intenta actualizar el inventario; Room sigue mostrando la copia local.
    fun sincronizarInventario() {
        if (_uiState.value.sincronizandoInventario) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(sincronizandoInventario = true, mensajeInventario = "Actualizando inventario...")
            }
            try {
                if (!repositorio.hayInternet()) {
                    _uiState.update {
                        it.copy(
                            mensajeInventario = "Sin Internet. Se muestran los equipos guardados en este dispositivo.",
                            sincronizandoInventario = false
                        )
                    }
                    return@launch
                }
                val cantidad = repositorio.sincronizarInventarioEduForal()
                _uiState.update {
                    it.copy(
                        mensajeInventario = "Inventario actualizado: $cantidad equipos recibidos desde EduForal.",
                        sincronizandoInventario = false
                    )
                }
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        mensajeInventario = "No se pudo actualizar EduForal. Se conserva el inventario guardado en Room.",
                        sincronizandoInventario = false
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
        val resultadoFecha = validarFechaReserva(formulario.fecha)
        val errorFecha = if (!formulario.mostrarErrores) null else when (resultadoFecha) {
            ResultadoFechaReserva.VALIDA -> null
            ResultadoFechaReserva.FORMATO_INVALIDO -> "La fecha debe tener formato dd-MM-yyyy."
            ResultadoFechaReserva.FECHA_INEXISTENTE -> "La fecha ingresada no existe."
            ResultadoFechaReserva.FECHA_PASADA -> "No se permiten fechas anteriores a hoy."
            ResultadoFechaReserva.FECHA_FUERA_DE_RANGO -> "La reserva debe realizarse dentro de los próximos 30 días."
            ResultadoFechaReserva.FIN_DE_SEMANA -> "Selecciona un día hábil, de lunes a viernes."
        }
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
        // La reserva requiere conexión para no confirmar usando disponibilidad desactualizada.
        if (!repositorio.hayInternet()) {
            _uiState.update {
                it.copy(mensajeError = "No puedes realizar una reserva sin Internet. El catálogo sigue disponible para consulta.")
            }
            alTerminar(false)
            return
        }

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

    // El código se muestra como una vista previa, pero se vuelve a calcular dentro de Room al guardar.
    fun iniciarFormularioEquipo() {
        val actual = _uiState.value
        val categorias = actual.categorias
        val codigo = generarCodigoCraAutomatico(actual.equipos.mapNotNull { it.codigo })
        _uiState.update {
            it.copy(
                formularioEquipo = EquipoFormularioUiState(
                    codigo = codigo,
                    categoriasDisponibles = categorias,
                    categoria = categorias.firstOrNull().orEmpty()
                ),
                mensajeError = null,
                mensajeExito = null
            )
        }
    }

    fun actualizarNombreEquipo(valor: String) = actualizarFormularioEquipo { copy(nombre = valor.take(80)) }
    fun actualizarDescripcionEquipo(valor: String) = actualizarFormularioEquipo { copy(descripcion = valor.take(350)) }
    fun actualizarCategoriaEquipo(valor: String) = actualizarFormularioEquipo { copy(categoria = valor) }
    fun actualizarUbicacionEquipo(valor: String) = actualizarFormularioEquipo { copy(ubicacion = valor.take(80)) }
    fun actualizarEstadoInicialEquipo(valor: String) = actualizarFormularioEquipo { copy(estadoInicial = valor) }
    fun actualizarImagenUrlEquipo(valor: String) = actualizarFormularioEquipo { copy(imagenUrl = valor.take(300)) }

    fun agregarCategoria(nombre: String) {
        ejecutarOperacionConResultado(
            mensajeExito = "Categoría agregada. Ahora CRA puede seleccionarla.",
            operacion = {
                repositorio.agregarCategoria(nombre)
                ResultadoOperacionUi(true)
            }
        )
    }

    fun eliminarCategoria(nombre: String) {
        ejecutarOperacionConResultado(
            mensajeExito = "Categoría quitada de las opciones de CRA. Los equipos existentes conservan su categoría.",
            operacion = {
                repositorio.eliminarCategoria(nombre)
                ResultadoOperacionUi(true)
            }
        )
    }

    fun eliminarEquipo(equipoId: String) {
        ejecutarOperacionConResultado(
            mensajeExito = "Equipo eliminado correctamente.",
            operacion = {
                repositorio.eliminarEquipo(equipoId)
                ResultadoOperacionUi(true)
            }
        )
    }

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
        // El código ya no lo escribe CRA: el repositorio genera un código único al guardar.
        val errorNombre = if (formulario.mostrarErrores && formulario.nombre.isBlank()) {
            "Escribe el nombre del equipo."
        } else null
        val errorDescripcion = if (formulario.mostrarErrores && formulario.descripcion.isBlank()) {
            "Escribe una descripción."
        } else null
        val errorImagenUrlBase = validarUrlImagenEquipo(formulario.imagenUrl)
        val errorImagenUrl = if (formulario.mostrarErrores) errorImagenUrlBase else null
        val categoriaValida = formulario.categoria in formulario.categoriasDisponibles
        val estadoValido = formulario.estadoInicial in listOf("DISPONIBLE", "MANTENCION")
        val errorCategoria = if (formulario.mostrarErrores && !categoriaValida) {
            "Selecciona una categoría activa. Administración puede agregar nuevas categorías."
        } else null
        val camposObligatoriosValidos = formulario.nombre.isNotBlank() && formulario.descripcion.isNotBlank()

        return formulario.copy(
            formularioValido = camposObligatoriosValidos && errorImagenUrlBase == null &&
                categoriaValida && estadoValido,
            errorCategoria = errorCategoria,
            errorNombre = errorNombre,
            errorDescripcion = errorDescripcion,
            errorImagenUrl = errorImagenUrl
        )
    }

    // Los datos del equipo se revisan aqui antes de mandarlos al repositorio
    fun agregarEquipo(foto: ByteArray?, alTerminar: (Boolean) -> Unit) {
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

        var codigoRegistrado: String? = null
        ejecutarOperacionConResultado(
            mensajeExito = "El equipo se registró correctamente.",
            operacion = {
                codigoRegistrado = repositorio.agregarEquipo(
                    nombre = formulario.nombre.trim(),
                    descripcion = formulario.descripcion.trim(),
                    categoria = formulario.categoria,
                    ubicacion = formulario.ubicacion,
                    estadoInicial = formulario.estadoInicial,
                    imagenUrl = formulario.imagenUrl,
                    foto = foto
                )
                ResultadoOperacionUi(true)
            },
            alTerminar = { guardado ->
                if (guardado) {
                    _uiState.update {
                        it.copy(
                            formularioEquipo = EquipoFormularioUiState(),
                            mensajeExito = "Equipo registrado correctamente con el código ${codigoRegistrado ?: "CRA asignado"}."
                        )
                    }
                }
                alTerminar(guardado)
            }
        )
    }

    // Cada tarjeta de devolución conserva su estado y observaciones aunque falle la validación.
    fun actualizarEstadoDevolucion(reservaId: String, estado: String) {
        _uiState.update { actual ->
            val formulario = actual.formulariosDevolucion[reservaId] ?: DevolucionFormularioUiState()
            val actualizado = formulario.copy(estado = estado)
            val validacion = validarDatosDevolucion(actualizado.estado, actualizado.observaciones)
            actual.copy(
                formulariosDevolucion = actual.formulariosDevolucion +
                    (reservaId to actualizado.copy(
                        errorEstado = if (actualizado.mostrarErrores && validacion == ResultadoDevolucion.ESTADO_NO_PERMITIDO) "Selecciona un estado válido." else null,
                        errorObservaciones = if (actualizado.mostrarErrores && validacion == ResultadoDevolucion.OBSERVACION_REQUERIDA) validacion.mensajeError else null
                    )),
                mensajeError = null
            )
        }
    }

    fun actualizarObservacionesDevolucion(reservaId: String, observaciones: String) {
        _uiState.update { actual ->
            val formulario = actual.formulariosDevolucion[reservaId] ?: DevolucionFormularioUiState()
            val actualizado = formulario.copy(observaciones = observaciones)
            val validacion = validarDatosDevolucion(actualizado.estado, actualizado.observaciones)
            actual.copy(
                formulariosDevolucion = actual.formulariosDevolucion +
                    (reservaId to actualizado.copy(
                        errorEstado = if (actualizado.mostrarErrores && validacion == ResultadoDevolucion.ESTADO_NO_PERMITIDO) "Selecciona un estado válido." else null,
                        errorObservaciones = if (actualizado.mostrarErrores && validacion == ResultadoDevolucion.OBSERVACION_REQUERIDA) validacion.mensajeError else null
                    )),
                mensajeError = null
            )
        }
    }

    // Solo permite cancelar reservas que todavía no han sido retiradas.
    fun cancelarReserva(reservaId: String) {
        ejecutarOperacionConResultado(
            mensajeExito = "Reserva cancelada. El bloque quedó libre.",
            operacion = {
                val resultado = repositorio.cancelarReserva(reservaId)
                if (resultado == ResultadoCancelacion.CANCELADA) {
                    ResultadoOperacionUi(exito = true)
                } else {
                    ResultadoOperacionUi(exito = false, mensajeError = resultado.mensajeError)
                }
            }
        )
    }

    // El repositorio vuelve a consultar reserva y equipo dentro de una transacción.
    fun confirmarRetiro(reservaId: String) {
        ejecutarOperacionConResultado(
            mensajeExito = "Retiro confirmado. El equipo queda como prestado.",
            operacion = {
                val resultado = repositorio.confirmarRetiro(reservaId)
                if (resultado == ResultadoRetiro.CONFIRMADO) {
                    ResultadoOperacionUi(exito = true)
                } else {
                    ResultadoOperacionUi(exito = false, mensajeError = resultado.mensajeError)
                }
            }
        )
    }

    // Si una incidencia no tiene descripción, conservamos el formulario para que se pueda corregir.
    fun registrarDevolucion(reservaId: String) {
        val formulario = _uiState.value.formulariosDevolucion[reservaId]
            ?: DevolucionFormularioUiState()
        val validacion = validarDatosDevolucion(formulario.estado, formulario.observaciones)

        if (validacion != ResultadoDevolucion.DATOS_VALIDOS) {
            val mensaje = validacion.mensajeError ?: "Revisa los datos de la devolución."
            _uiState.update { actual ->
                val conErrores = formulario.copy(
                    mostrarErrores = true,
                    errorEstado = if (validacion == ResultadoDevolucion.ESTADO_NO_PERMITIDO) mensaje else null,
                    errorObservaciones = if (validacion == ResultadoDevolucion.OBSERVACION_REQUERIDA) mensaje else null
                )
                actual.copy(
                    formulariosDevolucion = actual.formulariosDevolucion + (reservaId to conErrores),
                    mensajeError = mensaje,
                    mensajeExito = null
                )
            }
            return
        }

        ejecutarOperacionConResultado(
            mensajeExito = "Devolución registrada correctamente.",
            operacion = {
                val resultado = repositorio.registrarDevolucion(
                    reservaId,
                    formulario.estado,
                    formulario.observaciones
                )
                if (resultado == ResultadoDevolucion.DATOS_VALIDOS) {
                    ResultadoOperacionUi(exito = true)
                } else {
                    ResultadoOperacionUi(exito = false, mensajeError = resultado.mensajeError)
                }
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

    // Operaciones que necesitan entregar a la interfaz el motivo concreto del rechazo.
    private fun ejecutarOperacionConResultado(
        mensajeExito: String,
        operacion: suspend () -> ResultadoOperacionUi,
        alTerminar: (Boolean) -> Unit = {}
    ) {
        if (_uiState.value.operacionEnCurso) {
            alTerminar(false)
            return
        }
        _uiState.update { it.copy(operacionEnCurso = true, mensajeError = null, mensajeExito = null) }
        viewModelScope.launch {
            val resultado = try {
                operacion()
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (error: Exception) {
                ResultadoOperacionUi(false, error.message ?: "Ocurrió un error. Intenta nuevamente.")
            }
            _uiState.update {
                it.copy(
                    operacionEnCurso = false,
                    mensajeError = if (resultado.exito) null else resultado.mensajeError,
                    mensajeExito = if (resultado.exito) mensajeExito else null
                )
            }
            alTerminar(resultado.exito)
        }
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

    // La misma regla se comparte con el repositorio y con las pruebas unitarias.
    private fun fechaEscolarValida(valor: String): Boolean =
        validarFechaReserva(valor) == ResultadoFechaReserva.VALIDA

    private fun obtenerBloquesParaFecha(valor: String): List<String> {
        if (!fechaEscolarValida(valor)) return emptyList()
        val fecha = convertirFecha(valor) ?: return emptyList()
        val calendario = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = fecha }
        return if (calendario.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) bloquesViernes
        else bloquesLunesAJueves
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

private data class ResultadoOperacionUi(val exito: Boolean, val mensajeError: String? = null)
