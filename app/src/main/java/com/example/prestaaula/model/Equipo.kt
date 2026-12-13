package com.example.prestaaula.model

// Modelo que utiliza la interfaz para mostrar un equipo del CRA.
enum class EstadoEquipo(val etiqueta: String) {
    DISPONIBLE("DISPONIBLE"),
    PRESTADO("PRESTADO"),
    MANTENCION("EN MANTENCIÓN")
}

data class Equipo(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val estado: EstadoEquipo,
    val foto: ByteArray? = null,
    val codigo: String? = null,
    val ubicacion: String? = null,
    val imagenUrl: String? = null,
    val esRemoto: Boolean = false
)
