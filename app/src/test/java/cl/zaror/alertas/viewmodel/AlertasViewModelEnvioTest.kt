package cl.zaror.alertas.viewmodel

import cl.zaror.alertas.data.AlertasRepository
import cl.zaror.alertas.domain.Rol
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlertasViewModelEnvioTest {

    private val repositorio = mockk<AlertasRepository>(relaxed = true)
    private val usuario = UsuarioSesion(3, "Ana", "912345678", "Calle 1", Rol.VECINO)

    @Before
    fun configurar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun alRegistrarConExitoSeAvisaParaCerrarElFormulario() = runTest {
        var avisos = 0
        val vm = AlertasViewModel(repositorio)

        vm.registrarAlerta(usuario, "Robo", "Descripcion", "Calle 5", onExito = { avisos++ })

        assertEquals(1, avisos)
    }

    @Test
    fun siElEnvioFallaNoSeCierraElFormularioYSeMuestraElError() = runTest {
        coEvery { repositorio.guardarAlerta(any(), any()) } throws RuntimeException("sin conexion")
        var avisos = 0
        val vm = AlertasViewModel(repositorio)

        vm.registrarAlerta(usuario, "Robo", "Descripcion", "Calle 5", onExito = { avisos++ })

        assertEquals(0, avisos)
        assertNotNull(vm.error.value)
    }

    @Test
    fun elReintentoTrasUnFalloUsaLaMismaClaveDeIdempotencia() = runTest {
        val claves = mutableListOf<String>()
        coEvery { repositorio.guardarAlerta(any(), capture(claves)) } throws RuntimeException("sin conexion") andThen Unit
        val vm = AlertasViewModel(repositorio)

        vm.registrarAlerta(usuario, "Robo", "Descripcion", "Calle 5")
        vm.registrarAlerta(usuario, "Robo", "Descripcion", "Calle 5")

        assertEquals(2, claves.size)
        assertEquals(claves[0], claves[1])
    }
}