package cl.zaror.alertas.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdministradoresSesionInstrumentedTest {

    private lateinit var sesion: SesionManager
    private lateinit var token: TokenManager

    @Before
    fun preparar() = runBlocking {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        sesion = SesionManager(context)
        token = TokenManager(context)

        sesion.cerrarSesion()
        token.limpiar()
    }

    @Test
    fun sesionComienzaSinUsuario() = runBlocking {
        assertNull(sesion.usuarioId.first())
    }

    @Test
    fun sesionGuardaUsuario() = runBlocking {
        sesion.iniciarSesion(25)
        assertEquals(25, sesion.usuarioId.first())
    }

    @Test
    fun sesionEliminaUsuarioAlCerrar() = runBlocking {
        sesion.iniciarSesion(25)
        sesion.cerrarSesion()
        assertNull(sesion.usuarioId.first())
    }

    @Test
    fun sesionActualizaUsuario() = runBlocking {
        sesion.iniciarSesion(25)
        sesion.iniciarSesion(40)
        assertEquals(40, sesion.usuarioId.first())
    }

    @Test
    fun tokenComienzaVacio() = runBlocking {
        assertNull(token.token.first())
        assertNull(token.rol.first())
    }

    @Test
    fun tokenGuardaCredenciales() = runBlocking {
        token.guardar("jwt-prueba-123", "ADMIN")
        assertEquals("jwt-prueba-123", token.token.first())
        assertEquals("ADMIN", token.rol.first())
    }

    @Test
    fun tokenLimpiaCredenciales() = runBlocking {
        token.guardar("jwt-prueba-123", "ADMIN")
        token.limpiar()
        assertNull(token.token.first())
        assertNull(token.rol.first())
    }

    @Test
    fun tokenReemplazaCredenciales() = runBlocking {
        token.guardar("jwt-antiguo", "USUARIO")
        token.guardar("jwt-nuevo", "ADMIN")

        assertEquals("jwt-nuevo", token.token.first())
        assertEquals("ADMIN", token.rol.first())
    }
}
