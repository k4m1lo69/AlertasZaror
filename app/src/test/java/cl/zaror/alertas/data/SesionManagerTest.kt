package cl.zaror.alertas.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SesionManagerTest {

    private lateinit var manager: SesionManager

    @Before
    fun preparar() {
        manager = SesionManager(InMemoryPreferencesDataStore())
    }

    @Test
    fun debeComenzarSinUsuarioAutenticado() = runBlocking {
        assertNull(manager.usuarioId.first())
    }

    @Test
    fun debeGuardarElIdDelUsuarioAlIniciarSesion() = runBlocking {
        manager.iniciarSesion(25)
        assertEquals(25, manager.usuarioId.first())
    }

    @Test
    fun debeEliminarElIdAlCerrarSesion() = runBlocking {
        manager.iniciarSesion(25)
        manager.cerrarSesion()
        assertNull(manager.usuarioId.first())
    }

    @Test
    fun debeActualizarLaSesionAlCambiarDeUsuario() = runBlocking {
        manager.iniciarSesion(25)
        manager.iniciarSesion(40)
        assertEquals(40, manager.usuarioId.first())
    }
}
