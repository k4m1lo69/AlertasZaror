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
class RegistroScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formularioMuestraSusElementosPrincipales() {
        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = null,
                    procesando = false,
                    onRegistrar = { _, _, _, _ -> },
                    onVolverALogin = {},
                    onLimpiarError = {}
                )
            }
        }

        composeRule.onNodeWithText("Crear cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("Nombre completo").assertIsDisplayed()
        composeRule.onNodeWithText("Teléfono").assertIsDisplayed()
        composeRule.onNodeWithText("Dirección").assertIsDisplayed()
        composeRule.onNodeWithText("Contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("¿Ya tienes cuenta? Inicia sesión").assertIsDisplayed()
    }

    @Test
    fun formularioVacioMuestraTodosLosErrores() {
        var registros = 0

        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = null,
                    procesando = false,
                    onRegistrar = { _, _, _, _ -> registros++ },
                    onVolverALogin = {},
                    onLimpiarError = {}
                )
            }
        }

        composeRule.onNodeWithText("Crear cuenta").performClick()

        composeRule.onNodeWithText(
            "El nombre debe tener al menos 3 caracteres"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "El teléfono es obligatorio"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "La dirección debe tener al menos 5 caracteres"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "La contraseña debe tener al menos 8 caracteres"
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            "Las contraseñas no coinciden"
        ).assertIsDisplayed()

        assertEquals(0, registros)
    }

    @Test
    fun datosValidosEjecutanCallbackConInformacionCorrecta() {
        var nombreRecibido = ""
        var telefonoRecibido = ""
        var direccionRecibida = ""
        var claveRecibida = ""

        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = null,
                    procesando = false,
                    onRegistrar = { nombre, telefono, direccion, clave ->
                        nombreRecibido = nombre
                        telefonoRecibido = telefono
                        direccionRecibida = direccion
                        claveRecibida = clave
                    },
                    onVolverALogin = {},
                    onLimpiarError = {}
                )
            }
        }

        composeRule.onNodeWithText("Nombre completo")
            .performTextInput("Juan Perez")

        composeRule.onNodeWithText("Teléfono")
            .performScrollTo()
            .performTextInput("912345678")

        composeRule.onNodeWithText("Dirección")
            .performScrollTo()
            .performTextInput("Block 3, casa 15")

        composeRule.onNodeWithText("Contraseña")
            .performScrollTo()
            .performTextInput("Segura123")

        composeRule.onNodeWithText("Confirmar contraseña")
            .performScrollTo()
            .performTextInput("Segura123")

        composeRule.onNodeWithText("Crear cuenta")
            .performScrollTo()
            .performClick()

        assertEquals("Juan Perez", nombreRecibido)
        assertEquals("912345678", telefonoRecibido)
        assertEquals("Block 3, casa 15", direccionRecibida)
        assertEquals("Segura123", claveRecibida)
    }

    @Test
    fun contrasenasDiferentesImpidenElRegistro() {
        var registros = 0

        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = null,
                    procesando = false,
                    onRegistrar = { _, _, _, _ -> registros++ },
                    onVolverALogin = {},
                    onLimpiarError = {}
                )
            }
        }

        composeRule.onNodeWithText("Nombre completo")
            .performTextInput("Juan Perez")

        composeRule.onNodeWithText("Teléfono")
            .performScrollTo()
            .performTextInput("912345678")

        composeRule.onNodeWithText("Dirección")
            .performScrollTo()
            .performTextInput("Block 3, casa 15")

        composeRule.onNodeWithText("Contraseña")
            .performScrollTo()
            .performTextInput("Segura123")

        composeRule.onNodeWithText("Confirmar contraseña")
            .performScrollTo()
            .performTextInput("Diferente123")

        composeRule.onNodeWithText("Crear cuenta")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "Las contraseñas no coinciden"
        ).assertIsDisplayed()

        assertEquals(0, registros)
    }

    @Test
    fun procesandoDeshabilitaElBotonDeRegistro() {
        var registros = 0

        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = null,
                    procesando = true,
                    onRegistrar = { _, _, _, _ -> registros++ },
                    onVolverALogin = {},
                    onLimpiarError = {}
                )
            }
        }

        composeRule.onNodeWithText("Crear cuenta").assertIsNotEnabled()
        assertEquals(0, registros)
    }

    @Test
    fun errorDelServidorSeMuestraYSeLimpiaAlEditar() {
        var limpiezas = 0

        composeRule.setContent {
            MaterialTheme {
                RegistroScreen(
                    error = "El teléfono ya está registrado",
                    procesando = false,
                    onRegistrar = { _, _, _, _ -> },
                    onVolverALogin = {},
                    onLimpiarError = { limpiezas++ }
                )
            }
        }

        composeRule.onNodeWithText(
            "El teléfono ya está registrado"
        ).assertIsDisplayed()

        composeRule.onNodeWithText("Nombre completo")
            .performTextInput("Juan")

        assertEquals(1, limpiezas)
    }
}
