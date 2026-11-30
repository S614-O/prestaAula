package com.example.prestaaula.data


fun puedeReservar(
    equipoDisponible: Boolean,
    bloqueOcupado: Boolean
): Boolean {
    return equipoDisponible && !bloqueOcupado
}
