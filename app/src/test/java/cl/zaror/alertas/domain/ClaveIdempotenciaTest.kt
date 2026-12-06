package cl.zaror.alertas.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaveIdempotenciaTest {

    private fun generadorSecuencial(): () -> String {
        var n = 0
        return { "clave-${++n}" }
    }

    @Test
    fun unReintentoConLosMismosDatosReutilizaLaMismaClave() {
        val clave = ClaveIdempotencia(generadorSecuencial())

        val primera = clave.paraOperacion("3|Robo|Humo en el pasaje|Calle 1")
        val reintento = clave.paraOperacion("3|Robo|Humo en el pasaje|Calle 1")

        assertEquals(primera, reintento)
    }

    @Test
    fun siCambianLosDatosEsUnaOperacionNuevaConOtraClave() {
        val clave = ClaveIdempotencia(generadorSecuencial())

        val primera = clave.paraOperacion("3|Robo|Humo en el pasaje|Calle 1")
        val otra = clave.paraOperacion("3|Robo|Ruidos extraños|Calle 2")

        assertNotEquals(primera, otra)
    }

    @Test
    fun despuesDeCompletarseLaSiguienteOperacionUsaUnaClaveNueva() {
        val clave = ClaveIdempotencia(generadorSecuencial())

        val primera = clave.paraOperacion("3|Robo|Humo en el pasaje|Calle 1")
        clave.operacionCompletada()
        val siguiente = clave.paraOperacion("3|Robo|Humo en el pasaje|Calle 1")

        assertNotEquals(primera, siguiente)
    }

    @Test
    fun laClaveGeneradaPorDefectoCumpleElFormatoQueExigeElServidor() {
        val generada = ClaveIdempotencia().paraOperacion("cualquier firma")

        assertTrue(Regex("[A-Za-z0-9-]{8,64}").matches(generada))
    }
}