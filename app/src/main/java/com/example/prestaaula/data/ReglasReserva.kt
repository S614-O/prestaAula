package com.example.prestaaula.data

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Esta regla comprueba si se puede reservar un equipo en un bloque.
fun puedeReservar(
    equipoDisponible: Boolean,
    bloqueOcupado: Boolean
): Boolean = equipoDisponible && !bloqueOcupado

// La politica del proyecto permite reservar desde hoy, de lunes a viernes y hasta 30 dias por adelantado.
enum class ResultadoFechaReserva {
    VALIDA,
    FORMATO_INVALIDO,
    FECHA_INEXISTENTE,
    FECHA_PASADA,
    FECHA_FUERA_DE_RANGO,
    FIN_DE_SEMANA
}

fun validarFechaReserva(valor: String, hoy: Date = Date()): ResultadoFechaReserva {
    if (!Regex("^\\d{2}-\\d{2}-\\d{4}$").matches(valor)) {
        return ResultadoFechaReserva.FORMATO_INVALIDO
    }

    val zonaChile = TimeZone.getTimeZone("America/Santiago")
    val formato = SimpleDateFormat("dd-MM-yyyy", Locale.forLanguageTag("es-CL")).apply {
        isLenient = false
        timeZone = zonaChile
    }
    val posicion = ParsePosition(0)
    val fecha = formato.parse(valor, posicion)
    if (fecha == null || posicion.index != valor.length || formato.format(fecha) != valor) {
        return ResultadoFechaReserva.FECHA_INEXISTENTE
    }

    val calendarioFecha = Calendar.getInstance(zonaChile).apply { time = fecha }
    val calendarioHoy = Calendar.getInstance(zonaChile).apply {
        time = hoy
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    if (calendarioFecha.before(calendarioHoy)) return ResultadoFechaReserva.FECHA_PASADA

    // Regla del proyecto: se permite reservar hasta 30 días calendario por adelantado.
    val limiteReserva = Calendar.getInstance(zonaChile).apply {
        time = hoy
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, 30)
    }
    if (calendarioFecha.after(limiteReserva)) return ResultadoFechaReserva.FECHA_FUERA_DE_RANGO

    val dia = calendarioFecha.get(Calendar.DAY_OF_WEEK)
    if (dia == Calendar.SATURDAY || dia == Calendar.SUNDAY) {
        return ResultadoFechaReserva.FIN_DE_SEMANA
    }

    return ResultadoFechaReserva.VALIDA
}

enum class ResultadoCancelacion(val mensajeError: String? = null) {
    CANCELADA,
    RESERVA_NO_ENCONTRADA("No se encontró la reserva."),
    RESERVA_NO_CANCELABLE("Solo puedes cancelar una reserva que todavía no ha sido retirada.")
}

fun validarCancelacion(reservaExiste: Boolean, estadoReserva: String?): ResultadoCancelacion {
    if (!reservaExiste) return ResultadoCancelacion.RESERVA_NO_ENCONTRADA
    if (estadoReserva != "RESERVADA") return ResultadoCancelacion.RESERVA_NO_CANCELABLE
    return ResultadoCancelacion.CANCELADA
}

enum class ResultadoRetiro(val mensajeError: String? = null) {
    CONFIRMADO,
    RESERVA_NO_ENCONTRADA("La reserva ya no existe."),
    RESERVA_NO_PENDIENTE("La reserva ya fue retirada o no está pendiente."),
    EQUIPO_NO_ENCONTRADO("No se encontró el equipo asociado a la reserva."),
    EQUIPO_NO_DISPONIBLE("El equipo no está disponible para entregar. Revisa si está prestado o en mantención.")
}

// Se valida el retiro con el estado actual de Room, dentro de la misma transaccion.
fun validarRetiro(
    reservaExiste: Boolean,
    estadoReserva: String?,
    equipoExiste: Boolean,
    estadoEquipo: String?
): ResultadoRetiro {
    if (!reservaExiste) return ResultadoRetiro.RESERVA_NO_ENCONTRADA
    if (estadoReserva != "RESERVADA") return ResultadoRetiro.RESERVA_NO_PENDIENTE
    if (!equipoExiste) return ResultadoRetiro.EQUIPO_NO_ENCONTRADO
    if (estadoEquipo != "DISPONIBLE") return ResultadoRetiro.EQUIPO_NO_DISPONIBLE
    return ResultadoRetiro.CONFIRMADO
}

enum class ResultadoDevolucion(val mensajeError: String? = null) {
    DATOS_VALIDOS,
    ESTADO_NO_PERMITIDO("Selecciona un estado de devolución válido."),
    OBSERVACION_REQUERIDA("Describe la incidencia o el motivo de mantención antes de confirmar."),
    RESERVA_NO_ENCONTRADA("No se encontró la reserva."),
    RESERVA_NO_RETIRADA("Solo se pueden devolver equipos que figuran como retirados.")
}

// En los estados distintos de Buen estado se debe dejar una observacion.
fun validarDatosDevolucion(estado: String, observaciones: String): ResultadoDevolucion {
    val estadosPermitidos = setOf("Buen estado", "En mantenimiento", "Daño / Incidencia")
    if (estado !in estadosPermitidos) return ResultadoDevolucion.ESTADO_NO_PERMITIDO
    if (estado != "Buen estado" && observaciones.isBlank()) {
        return ResultadoDevolucion.OBSERVACION_REQUERIDA
    }
    return ResultadoDevolucion.DATOS_VALIDOS
}


// La API puede repetir un elemento; el identificador del profesor permite conservar solo uno.
fun equiposSinDuplicados(
    equipos: List<com.example.prestaaula.red.EquipoEduForalDto>
): List<com.example.prestaaula.red.EquipoEduForalDto> = equipos.distinctBy { it.id }
