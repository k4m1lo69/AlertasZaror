package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.zaror.alertas.data.ClimaActual
import cl.zaror.alertas.viewmodel.EstadoClima
import cl.zaror.alertas.viewmodel.EstadoUbicacion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NuevaAlertaScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formularioMuestraSusElementosPrincipales() {
        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Registrar nueva alerta").assertIsDisplayed()
        composeRule.onNodeWithText("Tipo de alerta").assertIsDisplayed()
        composeRule.onNodeWithText("Emergencia").assertIsDisplayed()
        composeRule.onNodeWithText("Descripción").assertIsDisplayed()
        composeRule.onNodeWithText("Ubicación de prueba").assertIsDisplayed()
        composeRule.onNodeWithText("Registrar alerta").assertIsDisplayed()
        composeRule.onNodeWithText("Reportada por: Usuario de prueba").assertIsDisplayed()
    }

    @Test
    fun registrarFormularioVacioMuestraErroresDeValidacion() {
        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Registrar alerta").performClick()

        composeRule.onNodeWithText(
            "Debes seleccionar un tipo de alerta"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "La descripción es obligatoria"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "La ubicación es obligatoria"
        ).assertIsDisplayed()
    }

    @Test
    fun registrarConDatosValidosEjecutaCallbackConDatosCorrectos() {
        var tipoRecibido = ""
        var descripcionRecibida = ""
        var ubicacionRecibida = ""
        var fotoRecibida: String? = null

        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    onRegistrar = { tipo, descripcion, ubicacion, foto ->
                        tipoRecibido = tipo
                        descripcionRecibida = descripcion
                        ubicacionRecibida = ubicacion
                        fotoRecibida = foto
                    }
                )
            }
        }

        composeRule.onNodeWithText("Emergencia").performClick()

        composeRule.onNodeWithText("Descripción")
            .performTextInput("Emergencia en el sector por incendio")

        composeRule.onNodeWithText("Ubicación de prueba")
            .performScrollTo()
            .performTextInput("Block 3, casa 15")

        composeRule.onNodeWithText("Registrar alerta")
            .performScrollTo()
            .performClick()

        composeRule.runOnIdle {
            assertEquals("Emergencia", tipoRecibido)
            assertEquals(
                "Emergencia en el sector por incendio",
                descripcionRecibida
            )
            assertEquals(
                "Block 3, casa 15",
                ubicacionRecibida
            )
            assertEquals(null, fotoRecibida)
        }
    }
    @Test
    fun ubicacionListaActualizaElCampoYNotificaAplicacion() {
        var ubicacionAplicada = false

        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    estadoUbicacion = EstadoUbicacion.Lista(
                        "Pasaje Los Aromos 123"
                    ),
                    onUbicacionAplicada = {
                        ubicacionAplicada = true
                    },
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText(
            "Pasaje Los Aromos 123"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(true, ubicacionAplicada)
        }
    }

    @Test
    fun estadoClimaConsultandoMuestraMensajeInformativo() {
        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    estadoClima = EstadoClima.Consultando,
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText(
            "Obteniendo las condiciones meteorológicas de tu ubicación."
        ).assertIsDisplayed()
    }

    @Test
    fun estadoClimaErrorMuestraMensajeRecibido() {
        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    estadoClima = EstadoClima.Error(
                        "No fue posible consultar el clima"
                    ),
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText(
            "No fue posible consultar el clima"
        ).assertIsDisplayed()
    }

    @Test
    fun estadoClimaDisponibleMuestraInformacionMeteorologica() {
        val clima = ClimaActual(
            hora = "2026-12-08T18:00",
            zonaHoraria = "America/Santiago",
            temperatura = 22.0,
            humedad = 60.0,
            precipitacion = 0.0,
            codigoClima = 0,
            velocidadViento = 10.0
        )

        composeRule.setContent {
            MaterialTheme {
                NuevaAlertaScreen(
                    nombreUsuario = "Usuario de prueba",
                    estadoClima = EstadoClima.Disponible(clima),
                    onRegistrar = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText(
            "Open-Meteo",
            substring = true
        ).assertIsDisplayed()
    }
}








