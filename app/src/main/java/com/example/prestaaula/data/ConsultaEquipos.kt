package com.example.prestaaula.data

// Esta interfaz representa la consulta que usamos para saber si un equipo esta disponible.
// En la app la respuesta sale del equipo que ya consultamos en Room.
interface ConsultaEquipos {
    fun disponible(id: Long): Boolean
}

// Esta funcion usa la consulta y tambien revisa que el bloque no este ocupado.
// La dejamos separada para poder simular la consulta en las pruebas con MockK.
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
