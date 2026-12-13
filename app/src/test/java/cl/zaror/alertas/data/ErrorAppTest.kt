package cl.zaror.alertas.data

import cl.zaror.alertas.data.remote.ErrorApp
import cl.zaror.alertas.data.remote.aErrorApp
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErrorAppTest {

    private fun http(codigo: Int, cuerpo: String): HttpException {
        val respuesta = Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
        return HttpException(respuesta)
    }

    @Test
    fun clasificaLosCodigosHttpConocidos() {
        assertTrue(http(401, "").aErrorApp() is ErrorApp.SesionExpirada)
        assertTrue(http(403, "").aErrorApp() is ErrorApp.SinPermiso)
        assertTrue(http(404, "").aErrorApp() is ErrorApp.NoEncontrado)
    }

    @Test
    fun elMensajeDelServidorConservaElCodigo() {
        val error = http(409, """{"error":"Alerta ya atendida"}""").aErrorApp()

        assertTrue(error is ErrorApp.MensajeDelServidor)
        assertEquals(409, (error as ErrorApp.MensajeDelServidor).codigo)
        assertEquals("Alerta ya atendida", error.message)
    }

    @Test
    fun soloSeReintentaLoQueTieneSentido() {
        assertTrue(http(500, "").aErrorApp().reintentable)
        assertFalse(http(409, "").aErrorApp().reintentable)
        assertTrue(IOException().aErrorApp().reintentable)
        assertFalse(http(401, "").aErrorApp().reintentable)
    }

    @Test
    fun clasificaErroresQueNoSonHttp() {
        assertTrue(IOException().aErrorApp() is ErrorApp.SinConexion)
        assertEquals("sin token", IllegalStateException("sin token").aErrorApp().message)
        assertTrue(IllegalStateException("x").aErrorApp() is ErrorApp.ReglaDeNegocio)
        assertTrue(RuntimeException("x").aErrorApp() is ErrorApp.Inesperado)
    }

    @Test
    fun unErrorAppYaClasificadoSeDevuelveIgual() {
        val original = ErrorApp.SinPermiso()

        assertSame(original, original.aErrorApp())
    }

    @Test
    fun todosLosErroresSonExcepcionesConMensaje() {
        val errores: List<Exception> = listOf(
            ErrorApp.SesionExpirada(), ErrorApp.SinPermiso(), ErrorApp.NoEncontrado(),
            ErrorApp.ErrorDelServidor(500), ErrorApp.SinConexion(), ErrorApp.Inesperado()
        )

        errores.forEach { assertTrue(it.message.orEmpty().isNotBlank()) }
    }
}