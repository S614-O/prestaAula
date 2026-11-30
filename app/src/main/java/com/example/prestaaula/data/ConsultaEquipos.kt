package com.example.prestaaula.data
interface ConsultaEquipos {
    fun disponible(id: Long): Boolean
}

fun permiteReservar(
    id: Long,
    bloqueOcupado: Boolean,
    consulta: ConsultaEquipos
): Boolean {
    return puedeReservar(
        equipoDisponible = consulta.disponible(id),
        bloqueOcupado = bloqueOcupado
    )
}
