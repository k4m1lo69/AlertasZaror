package cl.zaror.alertas.viewmodel

import cl.zaror.alertas.data.ClimaActual
import cl.zaror.alertas.data.ClimaRepository
import cl.zaror.alertas.data.Coordenadas
import cl.zaror.alertas.data.FuenteUbicacion
import cl.zaror.alertas.data.GeocodingRepository
import cl.zaror.alertas.data.remote.ClimaActualRespuesta
import cl.zaror.alertas.data.remote.ClimaApi
import cl.zaror.alertas.data.remote.ClimaRespuesta
import cl.zaror.alertas.data.remote.GeocodingApi
import cl.zaror.alertas.data.remote.GeocodingResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UbicacionViewModelClimaExitoTest {

    @Before
    fun configurar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun debeConsultarYMostrarElClimaCorrectamente() = runTest {

        val apiClima = object : ClimaApi {
            override suspend fun consultarClima(
                latitud: Double,
                longitud: Double,
                variables: String,
                zonaHoraria: String,
                unidadViento: String,
                unidadTemperatura: String
            ): ClimaRespuesta {
                return ClimaRespuesta(
                    timezone = "America/Santiago",
                    abreviaturaZona = "-03",
                    current = ClimaActualRespuesta(
                        time = "2026-12-08T09:00",
                        temperatura = 21.5,
                        humedad = 40.0,
                        precipitation = 0.2,
                        codigoClima = 3,
                        velocidadViento = 12.0
                    )
                )
            }
        }

        val apiGeocoding = object : GeocodingApi {
            override suspend fun direccionDe(
                latitud: Double,
                longitud: Double
            ): GeocodingResponse {
                return GeocodingResponse(null, null, null)
            }
        }

        val fuente = object : FuenteUbicacion {
            override suspend fun actual(): Coordenadas {
                return Coordenadas(-33.5, -70.7)
            }
        }

        val viewModel = UbicacionViewModel(
            geocoding = GeocodingRepository(apiGeocoding),
            clima = ClimaRepository(apiClima),
            fuente = fuente
        )

        viewModel.consultarClima()
        advanceUntilIdle()

        val climaEsperado = ClimaActual(
            hora = "2026-12-08T09:00",
            zonaHoraria = "America/Santiago",
            temperatura = 21.5,
            humedad = 40.0,
            precipitacion = 0.2,
            codigoClima = 3,
            velocidadViento = 12.0
        )

        assertEquals(
            EstadoClima.Disponible(climaEsperado),
            viewModel.estadoClima.value
        )
    }
}
