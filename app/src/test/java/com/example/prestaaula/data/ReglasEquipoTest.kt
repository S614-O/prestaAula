package com.example.prestaaula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReglasEquipoTest {
    @Test
    fun codigoCraValidoSeAcepta() {
        assertNull(validarCodigoEquipo("CRA-025"))
    }

    @Test
    fun codigoVacioSeRechaza() {
        assertEquals("Escribe el código CRA del equipo.", validarCodigoEquipo("  "))
    }

    @Test
    fun codigoDuplicadoSeRechazaSinDistinguirMayusculas() {
        assertEquals(
            "Ese código ya está registrado en el inventario.",
            validarCodigoEquipo("cra-001", listOf("CRA-001", "CRA-002"))
        )
    }

    @Test
    fun codigoConCaracteresNoPermitidosSeRechaza() {
        assertEquals(
            "Usa un código de 3 a 20 caracteres (ejemplo: CRA-025).",
            validarCodigoEquipo("CRA 025")
        )
    }

    @Test
    fun urlHttpValidaSeAcepta() {
        assertNull(validarUrlImagenEquipo("https://eduforal.com/imagen.webp"))
    }

    @Test
    fun urlVaciaEsOpcional() {
        assertNull(validarUrlImagenEquipo(""))
    }

    @Test
    fun urlSinProtocoloSeRechaza() {
        assertEquals("Ingresa una URL http o https válida.", validarUrlImagenEquipo("eduforal.com/imagen.webp"))
    }
}
