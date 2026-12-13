package com.example.prestaaula.data

import java.net.URI
import java.util.Locale
import java.text.ParsePosition

// Reglas sencillas para validar los datos del equipo antes de guardarlo en Room.
fun validarCodigoEquipo(codigo: String, codigosRegistrados: Iterable<String> = emptyList()): String? {
    val limpio = codigo.trim()
    return when {
        limpio.isBlank() -> "Escribe el código CRA del equipo."
        !limpio.matches(Regex("^[A-Za-z0-9][A-Za-z0-9._-]{2,19}$")) ->
            "Usa un código de 3 a 20 caracteres (ejemplo: CRA-025)."
        codigosRegistrados.any { it.equals(limpio, ignoreCase = true) } ->
            "Ese código ya está registrado en el inventario."
        else -> null
    }
}

fun validarUrlImagenEquipo(url: String): String? {
    val limpia = url.trim()
    if (limpia.isBlank()) return null
    val esUrlValida = runCatching {
        val uri = URI(limpia)
        (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()
    }.getOrDefault(false)
    return if (esUrlValida) null else "Ingresa una URL http o https válida."
}

// Calcula el siguiente identificador visible sin pedirle a CRA que lo escriba.
// El repositorio repite el cálculo dentro de una transacción para evitar duplicados.
fun generarCodigoCraAutomatico(codigosRegistrados: Iterable<String>): String {
    val mayor = codigosRegistrados.mapNotNull { codigo ->
        Regex("^CRA-(\\d+)$", RegexOption.IGNORE_CASE)
            .matchEntire(codigo.trim())
            ?.groupValues?.get(1)?.toIntOrNull()
    }.maxOrNull() ?: 0
    return "CRA-${(mayor + 1).toString().padStart(3, '0')}"
}

fun validarNombreCategoria(nombre: String, categoriasActivas: Iterable<String>): String? {
    val limpio = nombre.trim().replace(Regex("\\s+"), " ")
    return when {
        limpio.length !in 2..35 -> "La categoría debe tener entre 2 y 35 caracteres."
        categoriasActivas.any { it.equals(limpio, ignoreCase = true) } -> "Esa categoría ya existe."
        else -> null
    }
}


/**
 * Determina si una reserva todavía debe impedir eliminar un equipo.
 * Un préstamo RETIRADA siempre está activo; una reserva RESERVADA solo
 * está vigente si su fecha es hoy o posterior. CANCELADA y DEVUELTA son historial.
 * Si la fecha está dañada, se bloquea por seguridad.
 */
fun reservaImpideEliminarEquipo(estado: String, fechaReserva: String, fechaHoy: String): Boolean {
    return when (estado.trim().uppercase(Locale.ROOT)) {
        "RETIRADA" -> true
        "RESERVADA" -> {
            val formato = java.text.SimpleDateFormat("dd-MM-yyyy", Locale.ROOT).apply { isLenient = false }
            fun parsear(fecha: String) = runCatching {
                val posicion = ParsePosition(0)
                val resultado = formato.parse(fecha, posicion)
                resultado?.takeIf { posicion.index == fecha.length }
            }.getOrNull()
            val reserva = parsear(fechaReserva)
            val hoy = parsear(fechaHoy)
            if (reserva == null || hoy == null) true else !reserva.before(hoy)
        }
        else -> false
    }
}


/** Solo los equipos del catálogo v2, identificados con código CRA, se eliminan también en EduForal. */
fun requiereEliminacionRemota(origen: String, codigo: String?): Boolean =
    origen.equals("EDUFORAL", ignoreCase = true) && !codigo.isNullOrBlank()
