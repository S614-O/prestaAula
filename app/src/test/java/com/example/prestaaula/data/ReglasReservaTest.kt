package com.example.prestaaula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class ReglasReservaTest {

    @Test
    fun equipoDisponibleYBloqueLibrePermiteReservar() {
        assertTrue(puedeReservar(equipoDisponible = true, bloqueOcupado = false))
    }

    @Test
    fun bloqueOcupadoNoPermiteReservar() {
        assertFalse(puedeReservar(equipoDisponible = true, bloqueOcupado = true))
    }

    @Test
    fun equipoNoDisponibleNoPermiteReservar() {
        assertFalse(puedeReservar(equipoDisponible = false, bloqueOcupado = false))
    }

    @Test
    fun fechaDelDiaEsValida() {
        val hoy = fechaChile(14, Calendar.DECEMBER, 2026)
        assertEquals(ResultadoFechaReserva.VALIDA, validarFechaReserva("14-12-2026", hoy))
    }

    @Test
    fun rechazaFormatoIncorrecto() {
        assertEquals(
            ResultadoFechaReserva.FORMATO_INVALIDO,
            validarFechaReserva("2026/12/14", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun rechazaFechaInexistente() {
        assertEquals(
            ResultadoFechaReserva.FECHA_INEXISTENTE,
            validarFechaReserva("31-02-2026", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun rechazaFechaPasada() {
        assertEquals(
            ResultadoFechaReserva.FECHA_PASADA,
            validarFechaReserva("11-12-2026", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun aceptaFechaExactamenteTreintaDiasAdelanteSiEsDiaHabil() {
        assertEquals(
            ResultadoFechaReserva.VALIDA,
            validarFechaReserva("13-01-2027", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun rechazaFechaMasAllaDeTreintaDias() {
        assertEquals(
            ResultadoFechaReserva.FECHA_FUERA_DE_RANGO,
            validarFechaReserva("20-01-2027", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun rechazaFinDeSemanaFuturo() {
        assertEquals(
            ResultadoFechaReserva.FIN_DE_SEMANA,
            validarFechaReserva("19-12-2026", fechaChile(14, Calendar.DECEMBER, 2026))
        )
    }

    @Test
    fun reservaPendienteSePuedeCancelar() {
        assertEquals(ResultadoCancelacion.CANCELADA, validarCancelacion(true, "RESERVADA"))
    }

    @Test
    fun reservaRetiradaNoSePuedeCancelar() {
        assertEquals(ResultadoCancelacion.RESERVA_NO_CANCELABLE, validarCancelacion(true, "RETIRADA"))
    }

    @Test
    fun reservaInexistenteNoSePuedeCancelar() {
        assertEquals(ResultadoCancelacion.RESERVA_NO_ENCONTRADA, validarCancelacion(false, null))
    }

    @Test
    fun retiroSoloSePermiteConReservaPendienteYEquipoDisponible() {
        assertEquals(
            ResultadoRetiro.CONFIRMADO,
            validarRetiro(true, "RESERVADA", true, "DISPONIBLE")
        )
    }

    @Test
    fun retiroSeRechazaSiLaReservaNoExiste() {
        assertEquals(
            ResultadoRetiro.RESERVA_NO_ENCONTRADA,
            validarRetiro(false, null, false, null)
        )
    }

    @Test
    fun retiroSeRechazaSiElEquipoNoExiste() {
        assertEquals(
            ResultadoRetiro.EQUIPO_NO_ENCONTRADO,
            validarRetiro(true, "RESERVADA", false, null)
        )
    }

    @Test
    fun retiroSeRechazaSiEquipoEstaEnMantencion() {
        assertEquals(
            ResultadoRetiro.EQUIPO_NO_DISPONIBLE,
            validarRetiro(true, "RESERVADA", true, "MANTENCION")
        )
    }

    @Test
    fun retiroSeRechazaSiEquipoYaEstaPrestado() {
        assertEquals(
            ResultadoRetiro.EQUIPO_NO_DISPONIBLE,
            validarRetiro(true, "RESERVADA", true, "PRESTADO")
        )
    }

    @Test
    fun retiroSeRechazaSiLaReservaYaNoEstaPendiente() {
        assertEquals(
            ResultadoRetiro.RESERVA_NO_PENDIENTE,
            validarRetiro(true, "RETIRADA", true, "DISPONIBLE")
        )
    }

    @Test
    fun devolucionEnBuenEstadoNoExigeObservacion() {
        assertEquals(ResultadoDevolucion.DATOS_VALIDOS, validarDatosDevolucion("Buen estado", ""))
    }

    @Test
    fun incidenciaSinDescripcionSeRechaza() {
        assertEquals(
            ResultadoDevolucion.OBSERVACION_REQUERIDA,
            validarDatosDevolucion("Daño / Incidencia", "   ")
        )
    }

    @Test
    fun mantencionConDescripcionEsValida() {
        assertEquals(
            ResultadoDevolucion.DATOS_VALIDOS,
            validarDatosDevolucion("En mantenimiento", "No enciende")
        )
    }

    @Test
    fun estadoDeDevolucionNoReconocidoSeRechaza() {
        assertEquals(
            ResultadoDevolucion.ESTADO_NO_PERMITIDO,
            validarDatosDevolucion("Perdido", "Se extravió")
        )
    }

    private fun fechaChile(dia: Int, mes: Int, anio: Int): Date {
        return Calendar.getInstance(TimeZone.getTimeZone("America/Santiago")).apply {
            set(Calendar.YEAR, anio)
            set(Calendar.MONTH, mes)
            set(Calendar.DAY_OF_MONTH, dia)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }
}
