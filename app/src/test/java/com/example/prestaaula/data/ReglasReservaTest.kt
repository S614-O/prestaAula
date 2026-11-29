package com.example.prestaaula.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Probamos la regla de reserva sin necesitar emulador ni base de datos.
class ReglasReservaTest {

    @Test
    fun equipoDisponibleYBloqueLibrePermiteReservar() {
        val resultado = puedeReservar(
            equipoDisponible = true,
            bloqueOcupado = false
        )

        assertTrue(resultado)
    }

    @Test
    fun bloqueOcupadoNoPermiteReservar() {
        val resultado = puedeReservar(
            equipoDisponible = true,
            bloqueOcupado = true
        )

        assertFalse(resultado)
    }

    @Test
    fun equipoNoDisponibleNoPermiteReservarAunqueElBloqueEsteLibre() {
        val resultado = puedeReservar(
            equipoDisponible = false,
            bloqueOcupado = false
        )

        assertFalse(resultado)
    }

    @Test
    fun equipoNoDisponibleYBloqueOcupadoTampocoPermiteReservar() {
        val resultado = puedeReservar(
            equipoDisponible = false,
            bloqueOcupado = true
        )

        assertFalse(resultado)
    }
}
