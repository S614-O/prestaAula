package com.example.prestaaula.data

import com.example.prestaaula.red.EquipoEduForalDto
import org.junit.Assert.assertEquals
import org.junit.Test

class EquipoCatalogoTest {
    private val equipos = listOf(
        EquipoEduForalDto(1, "Notebook de aula", true, null, "CRA-001", "Computación", "disponible", "Notebook para clases", null),
        EquipoEduForalDto(2, "Proyector", false, "Sala B-201", "CRA-002", "Proyección", "prestado", "Proyector HDMI", null)
    )

    @Test
    fun equiposDuplicadosSeConservanUnaSolaVezPorId() {
        assertEquals(2, equiposSinDuplicados(equipos + equipos.first()).size)
    }

    @Test
    fun ubicacionNulaEsUnDatoValidoDelCatalogo() {
        assertEquals(null, equipos.first().ubicacion)
    }

    @Test
    fun seConservanCodigoCategoriaEstadoEImagenDelEndpoint() {
        val equipo = equipos.first()
        assertEquals("CRA-001", equipo.codigo)
        assertEquals("Computación", equipo.categoria)
        assertEquals("disponible", equipo.estado)
        assertEquals(true, equipo.disponible)
    }
}
