package com.example.prestaaula.red

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EduForalApiTest {

    @Test
    fun listarEquiposConsultaLaRutaV2YLeeLosCamposDelCra() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(
                MockResponse().setBody(
                    """{"equipos":[{"id":8,"nombre":"Proyector portátil HDMI","disponible":true,"ubicacion":null,"codigo":"CRA-008","categoria":"Proyección","estado":"disponible","descripcion":"Proyector para salas","imagenUrl":"https://eduforal.com/imagen.webp"}]}"""
                ).addHeader("Content-Type", "application/json")
            )
            val api = ConexionEduForal.crearApi(servidor.url("/api/practica/v2/").toString())
            val respuesta = runBlocking { api.listarEquipos() }
            val solicitud = servidor.takeRequest()

            assertEquals("/api/practica/v2/equipos", solicitud.requestUrl?.encodedPath)
            assertEquals(8, respuesta.equipos.single().id)
            assertEquals("CRA-008", respuesta.equipos.single().codigo)
            assertEquals(true, respuesta.equipos.single().disponible)
            assertEquals(null, respuesta.equipos.single().ubicacion)
            assertEquals("Proyección", respuesta.equipos.single().categoria)
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun listarEquiposPermiteFiltrosDeCategoriaYDisponibilidad() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(
                MockResponse().setBody("""{"equipos":[]}""")
                    .addHeader("Content-Type", "application/json")
            )
            val api = ConexionEduForal.crearApi(servidor.url("/api/practica/v2/").toString())
            runBlocking { api.listarEquipos(categoria = "proyeccion", disponible = true) }
            val solicitud = servidor.takeRequest()

            assertEquals("/api/practica/v2/equipos", solicitud.requestUrl?.encodedPath)
            assertEquals("proyeccion", solicitud.requestUrl?.queryParameter("categoria"))
            assertEquals("true", solicitud.requestUrl?.queryParameter("disponible"))
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun unaListaVaciaSeDistingueComoSinResultados() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(
                MockResponse().setBody("""{"equipos":[]}""")
                    .addHeader("Content-Type", "application/json")
            )
            val api = ConexionEduForal.crearApi(servidor.url("/").toString())
            val estado = runBlocking { resolverConsulta { api.listarEquipos().equipos } }
            assertTrue(estado is EstadoRemoto.Vacio)
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun error404SeEntregaComoErrorControlado() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(MockResponse().setResponseCode(404))
            val api = ConexionEduForal.crearApi(servidor.url("/").toString())
            val estado = runBlocking { resolverConsulta { api.listarEquipos().equipos } }
            assertTrue(estado is EstadoRemoto.Error)
            assertTrue((estado as EstadoRemoto.Error).mensaje.contains("no está"))
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun respuestaHttp500SeMuestraComoErrorDelServicio() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(MockResponse().setResponseCode(500))
            val api = ConexionEduForal.crearApi(servidor.url("/").toString())
            val estado = runBlocking { resolverConsulta { api.listarEquipos().equipos } }
            assertTrue(estado is EstadoRemoto.Error)
            assertTrue((estado as EstadoRemoto.Error).mensaje.contains("HTTP 500"))
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun desconexionNoSeInterpretaComoListaVacia() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
            val api = ConexionEduForal.crearApi(servidor.url("/").toString())
            val estado = runBlocking { resolverConsulta { api.listarEquipos().equipos } }
            assertTrue(estado is EstadoRemoto.Error)
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun eliminarEquipoIntentaDeleteYPermiteDetectarCuandoLaApiNoLoAdmite() {
        val servidor = MockWebServer()
        servidor.start()
        try {
            servidor.enqueue(MockResponse().setResponseCode(405))
            val api = ConexionEduForal.crearApi(servidor.url("/api/practica/v2/").toString())
            val respuesta = runBlocking { api.eliminarEquipo(8) }
            val solicitud = servidor.takeRequest()

            assertEquals("DELETE", solicitud.method)
            assertEquals("/api/practica/v2/equipos/8", solicitud.requestUrl?.encodedPath)
            assertEquals(405, respuesta.code())
            assertTrue(!respuesta.isSuccessful)
        } finally {
            servidor.shutdown()
        }
    }

}
