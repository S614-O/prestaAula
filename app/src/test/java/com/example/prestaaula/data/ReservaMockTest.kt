package com.example.prestaaula.data

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// En estas pruebas MockK simula la consulta de disponibilidad.
// JUnit ejecuta cada prueba y comprueba el resultado.
class ReservaMockTest {

    @Test
    fun equipoDisponibleYBloqueLibrePermiteReservar() {
        val consulta = mockk<ConsultaEquipos>()
        every { consulta.disponible(7L) } returns true

        val obtenido = permiteReservar(
            id = 7L,
            bloqueOcupado = false,
            consulta = consulta
        )

        assertTrue(obtenido)
        verify(exactly = 1) { consulta.disponible(7L) }
    }

    @Test
    fun equipoNoDisponibleNoPermiteReservar() {
        val consulta = mockk<ConsultaEquipos>()
        every { consulta.disponible(7L) } returns false

        val obtenido = permiteReservar(
            id = 7L,
            bloqueOcupado = false,
            consulta = consulta
        )

        assertFalse(obtenido)
        verify(exactly = 1) { consulta.disponible(7L) }
    }

    @Test
    fun bloqueOcupadoNoPermiteReservarAunqueElEquipoEsteDisponible() {
        val consulta = mockk<ConsultaEquipos>()
        every { consulta.disponible(7L) } returns true

        val obtenido = permiteReservar(
            id = 7L,
            bloqueOcupado = true,
            consulta = consulta
        )

        assertFalse(obtenido)
        verify(exactly = 1) { consulta.disponible(7L) }
    }
}
