package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.zaror.alertas.domain.Rol
import cl.zaror.alertas.viewmodel.Aviso
import cl.zaror.alertas.viewmodel.UsuarioSesion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CuentaScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val usuario = UsuarioSesion(
        id = 1,
        nombre = "Usuario de Prueba",
        telefono = "912345678",
        direccion = "Calle Principal 123",
        rol = Rol.VECINO
    )

    @Test
    fun pantallaMuestraDatosPersonalesYCamposPrincipales() {
        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onNodeWithText("Mi cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("Teléfono: 912345678 · Rol: Vecino").assertIsDisplayed()
        composeRule.onNodeWithText("Datos personales").assertIsDisplayed()
        composeRule.onNodeWithText("Cambiar contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("Nombre completo").assertIsDisplayed()
        composeRule.onNodeWithText("Dirección").assertIsDisplayed()
        composeRule.onNodeWithText("Contraseña actual").assertIsDisplayed()
        composeRule.onNodeWithText("Contraseña nueva").assertIsDisplayed()
        composeRule.onNodeWithText("Repetir contraseña nueva").assertIsDisplayed()
    }

    @Test
    fun datosValidosEjecutanCallbackDePerfilConValoresLimpios() {
        var nombreRecibido = ""
        var direccionRecibida = ""

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { nombre, direccion ->
                        nombreRecibido = nombre
                        direccionRecibida = direccion
                    },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onAllNodes(hasSetTextAction())[0]
            .performTextReplacement("  Nuevo Nombre  ")
        composeRule.onAllNodes(hasSetTextAction())[1]
            .performTextReplacement("  Avenida Central 456  ")

        composeRule.onNodeWithText("Guardar datos")
            .performScrollTo()
            .performClick()

        composeRule.runOnIdle {
            assertEquals("Nuevo Nombre", nombreRecibido)
            assertEquals("Avenida Central 456", direccionRecibida)
        }
    }

    @Test
    fun nombreCortoImpideGuardarPerfil() {
        var callbackEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> callbackEjecutado = true },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onAllNodes(hasSetTextAction())[0]
            .performTextReplacement("AB")

        composeRule.onNodeWithText("Guardar datos")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "El nombre debe tener al menos 3 caracteres"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(!callbackEjecutado)
        }
    }

    @Test
    fun direccionCortaImpideGuardarPerfil() {
        var callbackEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> callbackEjecutado = true },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onAllNodes(hasSetTextAction())[1]
            .performTextReplacement("Casa")

        composeRule.onNodeWithText("Guardar datos")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "La dirección debe tener al menos 5 caracteres"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(!callbackEjecutado)
        }
    }

    @Test
    fun contraseñaActualVaciaImpideCambiarClave() {
        var callbackEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> callbackEjecutado = true },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onNodeWithText("Cambiar contraseña")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "Ingresa tu contraseña actual"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(!callbackEjecutado)
        }
    }

    @Test
    fun contraseñaNuevaDebilImpideCambiarClave() {
        var callbackEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> callbackEjecutado = true },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        val campos = composeRule.onAllNodes(hasSetTextAction())
        campos[2].performScrollTo().performTextReplacement("Actual123")
        campos[3].performScrollTo().performTextReplacement("corta")
        campos[4].performScrollTo().performTextReplacement("corta")

        composeRule.onNodeWithText("Cambiar contraseña")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "La contraseña debe tener al menos 8 caracteres"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(!callbackEjecutado)
        }
    }

    @Test
    fun confirmacionDiferenteImpideCambiarClave() {
        var callbackEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> callbackEjecutado = true },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        val campos = composeRule.onAllNodes(hasSetTextAction())
        campos[2].performScrollTo().performTextReplacement("Actual123")
        campos[3].performScrollTo().performTextReplacement("Nueva1234")
        campos[4].performScrollTo().performTextReplacement("Otra1234")

        composeRule.onNodeWithText("Cambiar contraseña")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "Las contraseñas no coinciden"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(!callbackEjecutado)
        }
    }

    @Test
    fun datosValidosEjecutanCallbackDeCambioDeClave() {
        var claveActualRecibida = ""
        var claveNuevaRecibida = ""

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { actual, nueva ->
                        claveActualRecibida = actual
                        claveNuevaRecibida = nueva
                    },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        val campos = composeRule.onAllNodes(hasSetTextAction())
        campos[2].performScrollTo().performTextReplacement("Actual123")
        campos[3].performScrollTo().performTextReplacement("Nueva1234")
        campos[4].performScrollTo().performTextReplacement("Nueva1234")

        composeRule.onNodeWithText("Cambiar contraseña")
            .performScrollTo()
            .performClick()

        composeRule.runOnIdle {
            assertEquals("Actual123", claveActualRecibida)
            assertEquals("Nueva1234", claveNuevaRecibida)
        }
    }

    @Test
    fun procesandoDeshabilitaLosBotonesDeAccion() {
        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = null,
                    procesando = true,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = {}
                )
            }
        }

        composeRule.onNodeWithText("Guardar datos").assertIsNotEnabled()

        composeRule.onAllNodes(hasClickAction())[2].assertIsNotEnabled()
    }

    @Test
    fun mensajeSeMuestraYBotonVolverEjecutaCallback() {
        var volverEjecutado = false

        composeRule.setContent {
            MaterialTheme {
                CuentaScreen(
                    usuario = usuario,
                    mensaje = Aviso("Perfil actualizado correctamente"),
                    procesando = false,
                    onGuardarPerfil = { _, _ -> },
                    onCambiarClave = { _, _ -> },
                    onLimpiarMensaje = {},
                    onVolver = { volverEjecutado = true }
                )
            }
        }

        composeRule.onNodeWithText(
            "Perfil actualizado correctamente"
        ).assertIsDisplayed()

        composeRule.onNodeWithText("← Volver").performClick()

        composeRule.runOnIdle {
            assertTrue(volverEjecutado)
        }
    }
}

