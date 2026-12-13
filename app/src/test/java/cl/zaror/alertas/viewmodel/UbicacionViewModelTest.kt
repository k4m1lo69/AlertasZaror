package cl.zaror.alertas.viewmodel

import cl.zaror.alertas.data.ClimaRepository
import cl.zaror.alertas.data.Coordenadas
import cl.zaror.alertas.data.FuenteUbicacion
import cl.zaror.alertas.data.GeocodingRepository
import cl.zaror.alertas.data.remote.ClimaApi
import cl.zaror.alertas.data.remote.ClimaRespuesta
import cl.zaror.alertas.data.remote.DireccionNominatim
import cl.zaror.alertas.data.remote.GeocodingApi
import cl.zaror.alertas.data.remote.GeocodingResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class UbicacionViewModelTest {

    @Before
    fun configurar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private class ApiFalsa(
        private val respuesta: GeocodingResponse
    ) : GeocodingApi {

        override suspend fun direccionDe(
            latitud: Double,
            longitud: Double
        ): GeocodingResponse {
            return respuesta
        }
    }

    private class ApiClimaFalsa : ClimaApi {

        override suspend fun consultarClima(
            latitud: Double,
            longitud: Double,
            variables: String,
            zonaHoraria: String,
            unidadViento: String,
            unidadTemperatura: String
        ): ClimaRespuesta {
            return ClimaRespuesta(
                timezone = null,
                abreviaturaZona = null,
                current = null
            )
        }
    }

    private fun fuenteFalsa(
        coordenadas: Coordenadas?
    ): FuenteUbicacion {
        return object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                return coordenadas
            }
        }
    }

    private fun crearViewModel(
        api: GeocodingApi,
        fuente: FuenteUbicacion,
        climaApi: ClimaApi = ApiClimaFalsa()
    ): UbicacionViewModel {
        return UbicacionViewModel(
            geocoding = GeocodingRepository(api),
            clima = ClimaRepository(climaApi),
            fuente = fuente
        )
    }

    private fun apiGeocodingVacia(): GeocodingApi {
        return ApiFalsa(
            GeocodingResponse(
                nombreCompleto = null,
                direccion = null,
                error = null
            )
        )
    }

    @Test
    fun debeObtenerYMostrarLaDireccion() = runTest {
        val api = ApiFalsa(
            GeocodingResponse(
                nombreCompleto = null,
                direccion = DireccionNominatim(
                    "123",
                    "Pasaje Uno",
                    null,
                    null,
                    "Cerrillos",
                    null,
                    null,
                    null
                ),
                error = null
            )
        )

        val viewModel = crearViewModel(
            api,
            fuenteFalsa(Coordenadas(-33.5, -70.7))
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertEquals(
            EstadoUbicacion.Lista("Pasaje Uno 123, Cerrillos"),
            viewModel.estado.value
        )
    }

    @Test
    fun debeInformarErrorCuandoNoObtieneCoordenadas() = runTest {
        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuenteFalsa(null)
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertTrue(viewModel.estado.value is EstadoUbicacion.Error)
    }

    @Test
    fun debeInformarErrorCuandoNoEncuentraDireccion() = runTest {
        val api = ApiFalsa(
            GeocodingResponse(
                nombreCompleto = null,
                direccion = null,
                error = "Unable to geocode"
            )
        )

        val viewModel = crearViewModel(
            api,
            fuenteFalsa(Coordenadas(-33.5, -70.7))
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertTrue(viewModel.estado.value is EstadoUbicacion.Error)
    }

    @Test
    fun debeInformarErrorCuandoFallaLaConexionDeGeocoding() = runTest {
        val api = object : GeocodingApi {
            override suspend fun direccionDe(
                latitud: Double,
                longitud: Double
            ): GeocodingResponse {
                throw IOException("Sin conexión")
            }
        }

        val viewModel = crearViewModel(
            api,
            fuenteFalsa(Coordenadas(-33.5, -70.7))
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertTrue(viewModel.estado.value is EstadoUbicacion.Error)
    }

    @Test
    fun debeInformarErrorCuandoFaltaPermisoDeUbicacion() = runTest {
        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                throw SecurityException("Permiso denegado")
            }
        }

        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuente
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertEquals(
            EstadoUbicacion.Error("Falta el permiso de ubicación"),
            viewModel.estado.value
        )
    }

    @Test
    fun debeInformarErrorDeClimaCuandoNoObtieneCoordenadas() = runTest {
        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuenteFalsa(null)
        )

        viewModel.consultarClima()
        advanceUntilIdle()

        assertTrue(viewModel.estadoClima.value is EstadoClima.Error)
    }

    @Test
    fun debeInformarErrorDeClimaCuandoFaltaPermisoDeUbicacion() = runTest {
        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                throw SecurityException("Permiso denegado")
            }
        }

        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuente
        )

        viewModel.consultarClima()
        advanceUntilIdle()

        assertEquals(
            EstadoClima.Error("Falta el permiso de ubicación"),
            viewModel.estadoClima.value
        )
    }

    @Test
    fun debeInformarErrorDeClimaCuandoFallaLaConexion() = runTest {
        val apiClima = object : ClimaApi {
            override suspend fun consultarClima(
                latitud: Double,
                longitud: Double,
                variables: String,
                zonaHoraria: String,
                unidadViento: String,
                unidadTemperatura: String
            ): ClimaRespuesta {
                throw IOException("Sin conexión")
            }
        }

        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuenteFalsa(Coordenadas(-33.5, -70.7)),
            apiClima
        )

        viewModel.consultarClima()
        advanceUntilIdle()

        assertTrue(viewModel.estadoClima.value is EstadoClima.Error)
    }

    @Test
    fun debeRestablecerEstadoDeDireccionAlConsumir() = runTest {
        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuenteFalsa(null)
        )

        viewModel.buscar()
        advanceUntilIdle()

        assertTrue(viewModel.estado.value is EstadoUbicacion.Error)

        viewModel.consumir()

        assertEquals(
            EstadoUbicacion.Inactivo,
            viewModel.estado.value
        )
    }

    @Test
    fun debeRestablecerEstadoDelClimaAlConsumir() = runTest {
        val viewModel = crearViewModel(
            apiGeocodingVacia(),
            fuenteFalsa(null)
        )

        viewModel.consultarClima()
        advanceUntilIdle()

        assertTrue(viewModel.estadoClima.value is EstadoClima.Error)

        viewModel.consumirClima()

        assertEquals(
            EstadoClima.Inactivo,
            viewModel.estadoClima.value
        )
    }

    @Test
    fun buscarIgnoraUnaSegundaSolicitudMientrasLaPrimeraEstaEnCurso() = runTest {
        val coordenadas = CompletableDeferred<Coordenadas?>()
        var llamadas = 0

        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                llamadas++
                return coordenadas.await()
            }
        }

        val viewModel = crearViewModel(apiGeocodingVacia(), fuente)

        viewModel.buscar()

        assertEquals(EstadoUbicacion.Buscando, viewModel.estado.value)

        viewModel.buscar()

        assertEquals(1, llamadas)

        coordenadas.complete(Coordenadas(-33.5, -70.7))
        advanceUntilIdle()

        assertEquals(1, llamadas)
    }

    @Test
    fun consultarClimaIgnoraUnaSegundaSolicitudMientrasLaPrimeraEstaEnCurso() = runTest {
        val coordenadas = CompletableDeferred<Coordenadas?>()
        var llamadas = 0

        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                llamadas++
                return coordenadas.await()
            }
        }

        val viewModel = crearViewModel(apiGeocodingVacia(), fuente)

        viewModel.consultarClima()

        assertEquals(EstadoClima.Consultando, viewModel.estadoClima.value)

        viewModel.consultarClima()

        assertEquals(1, llamadas)

        coordenadas.complete(Coordenadas(-33.5, -70.7))
        advanceUntilIdle()

        assertEquals(1, llamadas)
    }
    @Test
    fun buscarPropagaLaCancelacionSinConvertirlaEnError() = runTest {
        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                throw kotlinx.coroutines.CancellationException("Prueba de cancelación")
            }
        }

        val viewModel = crearViewModel(apiGeocodingVacia(), fuente)

        viewModel.buscar()

        assertEquals(EstadoUbicacion.Buscando, viewModel.estado.value)
    }

    @Test
    fun consultarClimaPropagaLaCancelacionSinConvertirlaEnError() = runTest {
        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas? {
                throw kotlinx.coroutines.CancellationException("Prueba de cancelación")
            }
        }

        val viewModel = crearViewModel(apiGeocodingVacia(), fuente)

        viewModel.consultarClima()

        assertEquals(EstadoClima.Consultando, viewModel.estadoClima.value)
    }
}


