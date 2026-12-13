package com.example.prestaaula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasAdministracionTest {

    @Test
    fun codigoCraSeGeneraDesdeElNumeroMayor() {
        assertEquals("CRA-026", generarCodigoCraAutomatico(listOf("CRA-001", "CRA-008", "CRA-025")))
    }

    @Test
    fun codigoCraComienzaEn001CuandoNoHayCodigos() {
        assertEquals("CRA-001", generarCodigoCraAutomatico(emptyList()))
    }

    @Test
    fun codigoCraIgnoraCodigosQueNoSiguenElFormato() {
        assertEquals("CRA-010", generarCodigoCraAutomatico(listOf("CRA-009", "CRA-A10", "OTRO-100")))
    }

    @Test
    fun nombreCategoriaValidoSeAcepta() {
        assertNull(validarNombreCategoria("Impresión", listOf("Computación", "Audio")))
    }

    @Test
    fun categoriaDuplicadaNoSeAceptaAunqueCambieMayusculas() {
        assertTrue(validarNombreCategoria("audio", listOf("Audio"))!!.contains("ya existe"))
    }

    @Test
    fun categoriaDemasiadoCortaNoSeAcepta() {
        assertTrue(validarNombreCategoria("A", emptyList())!!.contains("2 y 35"))
    }
    @Test
    fun reservaCanceladaNoImpideEliminarEquipo() {
        assertEquals(false, reservaImpideEliminarEquipo("CANCELADA", "20-10-2026", "13-12-2026"))
    }

    @Test
    fun reservaDevueltaNoImpideEliminarEquipo() {
        assertEquals(false, reservaImpideEliminarEquipo("DEVUELTA", "20-10-2026", "13-12-2026"))
    }

    @Test
    fun reservaReservadaConFechaPasadaNoImpideEliminarEquipo() {
        assertEquals(false, reservaImpideEliminarEquipo("RESERVADA", "20-10-2026", "13-12-2026"))
    }

    @Test
    fun reservaParaHoyImpideEliminarEquipo() {
        assertEquals(true, reservaImpideEliminarEquipo("RESERVADA", "13-12-2026", "13-12-2026"))
    }

    @Test
    fun prestamoRetiradoImpideEliminarEquipoAunqueFechaSeaAntigua() {
        assertEquals(true, reservaImpideEliminarEquipo("RETIRADA", "20-10-2026", "13-12-2026"))
    }

    @Test
    fun reservaConFechaInvalidaSeBloqueaPorSeguridad() {
        assertEquals(true, reservaImpideEliminarEquipo("RESERVADA", "31-02-2026", "13-12-2026"))
    }

    @Test
    fun productoHeredadoSinCodigoCraSeEliminaSoloEnRoom() {
        assertEquals(false, requiereEliminacionRemota("EDUFORAL", null))
        assertEquals(false, requiereEliminacionRemota("EDUFORAL", ""))
    }

    @Test
    fun equipoActualEduForalConCodigoCraRequiereDeleteRemoto() {
        assertEquals(true, requiereEliminacionRemota("EDUFORAL", "CRA-008"))
    }

    @Test
    fun equipoLocalNoRequiereDeleteRemoto() {
        assertEquals(false, requiereEliminacionRemota("LOCAL", "CRA-025"))
    }

}

