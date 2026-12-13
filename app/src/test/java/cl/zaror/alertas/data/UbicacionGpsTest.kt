package cl.zaror.alertas.data

import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class UbicacionGpsTest {

    private lateinit var cliente: FusedLocationProviderClient
    private lateinit var tarea: Task<Location>
    private lateinit var cancelacion: CancellationTokenSource
    private lateinit var exito: io.mockk.CapturingSlot<OnSuccessListener<Location>>
    private lateinit var fallo: io.mockk.CapturingSlot<OnFailureListener>
    private lateinit var gps: UbicacionGps

    @Before
    fun preparar() {
        cliente = mockk()
        tarea = mockk()
        cancelacion = mockk()
        exito = slot()
        fallo = slot()

        every { cancelacion.token } returns mockk()
        every { cancelacion.cancel() } just runs

        every {
            cliente.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancelacion.token
            )
        } returns tarea

        every {
            tarea.addOnSuccessListener(capture(exito))
        } returns tarea

        every {
            tarea.addOnFailureListener(capture(fallo))
        } returns tarea

        gps = UbicacionGps(cliente) { cancelacion }
    }

    @Test
    fun debeConvertirUnaUbicacionValidaEnCoordenadas() = runTest {
        val ubicacion = mockk<Location>()
        every { ubicacion.latitude } returns -33.45
        every { ubicacion.longitude } returns -70.66

        val resultado = async { gps.actual() }
        runCurrent()

        exito.captured.onSuccess(ubicacion)

        assertEquals(Coordenadas(-33.45, -70.66), resultado.await())

        verify {
            cliente.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancelacion.token
            )
        }
    }

    @Test
    fun debeDevolverNullCuandoNoExisteUbicacion() = runTest {
        val resultado = async { gps.actual() }
        runCurrent()

        exito.captured.onSuccess(null)

        assertNull(resultado.await())
    }

    @Test
    fun debePropagarElErrorDelProveedorDeUbicacion() = runTest {
        val error = IllegalStateException("Error de GPS")
        var resultado: Result<Coordenadas?>? = null

        val trabajo = launch {
            resultado = runCatching {
                gps.actual()
            }
        }

        runCurrent()
        fallo.captured.onFailure(error)
        trabajo.join()

        val obtenido = resultado?.exceptionOrNull()

        assertEquals(error::class, obtenido?.let { it::class })
        assertEquals("Error de GPS", obtenido?.message)
    }

    @Test
    fun debeCancelarLaSolicitudGpsAlCancelarLaCorrutina() = runTest {
        val trabajo = launch {
            gps.actual()
        }
        runCurrent()

        trabajo.cancelAndJoin()

        verify(exactly = 1) {
            cancelacion.cancel()
        }
    }
}


