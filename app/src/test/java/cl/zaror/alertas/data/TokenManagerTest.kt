package cl.zaror.alertas.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class TokenManagerTest {

    private lateinit var manager: TokenManager

    @Before
    fun preparar() {
        manager = TokenManager(InMemoryPreferencesDataStore())
    }

    @Test
    fun debeComenzarSinTokenNiRol() = runBlocking {
        assertNull(manager.token.first())
        assertNull(manager.rol.first())
    }

    @Test
    fun debeGuardarElTokenYElRol() = runBlocking {
        manager.guardar("jwt-prueba-123", "ADMIN")
        assertEquals("jwt-prueba-123", manager.token.first())
        assertEquals("ADMIN", manager.rol.first())
    }

    @Test
    fun debeEliminarElTokenYElRolAlLimpiar() = runBlocking {
        manager.guardar("jwt-prueba-123", "VECINO")
        manager.limpiar()
        assertNull(manager.token.first())
        assertNull(manager.rol.first())
    }

    @Test
    fun debeReemplazarLosDatosDeUnaSesionAnterior() = runBlocking {
        manager.guardar("token-antiguo", "VECINO")
        manager.guardar("token-nuevo", "ADMIN")
        assertEquals("token-nuevo", manager.token.first())
        assertEquals("ADMIN", manager.rol.first())
    }
}
