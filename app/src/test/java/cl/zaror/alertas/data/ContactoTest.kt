package cl.zaror.alertas.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactoTest {

    @Test
    fun constructorUtilizaIdPredeterminadoYCreaPropiedadesAccesibles() {
        val contacto = Contacto(
            usuarioId = 7,
            nombre = "Luis",
            telefono = "912345678"
        )

        assertEquals(0, contacto.id)
        assertEquals(7, contacto.usuarioId)
        assertEquals("Luis", contacto.nombre)
        assertEquals("912345678", contacto.telefono)
    }
}
