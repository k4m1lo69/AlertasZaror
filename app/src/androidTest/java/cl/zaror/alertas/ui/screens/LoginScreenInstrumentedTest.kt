package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formularioMuestraElementosPrincipales() {
        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> }, {}, {})
            }
        }

        composeRule.onNodeWithText("Alertas Zaror").assertIsDisplayed()
        composeRule.onNodeWithText("Junta de Vecinos Población Zaror").assertIsDisplayed()
        composeRule.onNodeWithText("Iniciar sesión").assertIsDisplayed()
        composeRule.onNodeWithText("Teléfono").assertIsDisplayed()
        composeRule.onNodeWithText("Contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("¿No tienes cuenta? Regístrate").assertIsDisplayed()
        composeRule.onNodeWithText("¿Olvidaste tu contraseña?").assertIsDisplayed()
    }

    @Test
    fun telefonoVacioImpideInicioSesion() {
        var inicios = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> inicios++ }, {}, {})
            }
        }

        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()
        composeRule.onNodeWithText("El teléfono es obligatorio").assertIsDisplayed()
        assertEquals(0, inicios)
    }

    @Test
    fun telefonoIncorrectoImpideInicioSesion() {
        var inicios = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> inicios++ }, {}, {})
            }
        }

        composeRule.onNodeWithText("Teléfono").performTextInput("812345678")
        composeRule.onNodeWithText("Contraseña").performScrollTo().performTextInput("Segura123")
        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        composeRule.onNodeWithText(
            "El teléfono debe tener 9 dígitos y comenzar con 9 (ej. 912345678)"
        ).assertIsDisplayed()

        assertEquals(0, inicios)
    }

    @Test
    fun claveVaciaImpideInicioSesion() {
        var inicios = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> inicios++ }, {}, {})
            }
        }

        composeRule.onNodeWithText("Teléfono").performTextInput("912345678")
        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        composeRule.onNodeWithText("Ingresa tu contraseña").assertIsDisplayed()
        assertEquals(0, inicios)
    }

    @Test
    fun datosValidosEjecutanCallbackConInformacionCorrecta() {
        var telefonoRecibido = ""
        var claveRecibida = ""

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(
                    null,
                    false,
                    { telefono, clave ->
                        telefonoRecibido = telefono
                        claveRecibida = clave
                    },
                    {},
                    {}
                )
            }
        }

        composeRule.onNodeWithText("Teléfono").performTextInput("912345678")
        composeRule.onNodeWithText("Contraseña").performScrollTo().performTextInput("Segura123")
        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        assertEquals("912345678", telefonoRecibido)
        assertEquals("Segura123", claveRecibida)
    }

    @Test
    fun procesandoDeshabilitaBotonInicioSesion() {
        var inicios = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, true, { _, _ -> inicios++ }, {}, {})
            }
        }

        composeRule.onNodeWithText("Iniciar sesión").assertIsNotEnabled()
        assertEquals(0, inicios)
    }

    @Test
    fun ayudaRecuperacionSeMuestraYSeCierra() {
        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> }, {}, {})
            }
        }

        composeRule.onNodeWithText("¿Olvidaste tu contraseña?")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Recuperar contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("Entendido").performClick()
        composeRule.onNodeWithText("Recuperar contraseña").assertDoesNotExist()
    }

    @Test
    fun errorExternoSeMuestraYSeLimpiaAlEditar() {
        var limpiezas = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen("Credenciales incorrectas", false, { _, _ -> }, {}, { limpiezas++ })
            }
        }

        composeRule.onNodeWithText("Credenciales incorrectas").assertIsDisplayed()
        composeRule.onNodeWithText("Teléfono").performTextInput("9")
        assertEquals(1, limpiezas)
    }

    @Test
    fun botonRegistroEjecutaNavegacion() {
        var navegaciones = 0

        composeRule.setContent {
            MaterialTheme {
                LoginScreen(null, false, { _, _ -> }, { navegaciones++ }, {})
            }
        }

        composeRule.onNodeWithText("¿No tienes cuenta? Regístrate")
            .performScrollTo()
            .performClick()

        assertEquals(1, navegaciones)
    }
}
