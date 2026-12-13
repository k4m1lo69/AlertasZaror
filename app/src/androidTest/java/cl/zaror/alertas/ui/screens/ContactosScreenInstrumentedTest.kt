package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.zaror.alertas.data.Contacto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactosScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun mostrarPantalla(
        contactos: List<Contacto> = emptyList(),
        error: String? = null,
        onAgregar: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
        onEliminar: (Int) -> Unit = {},
        onLimpiarError: () -> Unit = {}
    ) {
        composeRule.setContent {
            MaterialTheme {
                ContactosScreen(
                    contactos = contactos,
                    error = error,
                    onAgregar = onAgregar,
                    onEliminar = onEliminar,
                    onLimpiarError = onLimpiarError
                )
            }
        }
    }

    @Test
    fun formularioMuestraElementosPrincipalesYEstadoVacio() {
        mostrarPantalla()

        composeRule.onNodeWithText("Contactos de confianza").assertIsDisplayed()
        composeRule.onNodeWithText("Nombre").assertIsDisplayed()
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").assertIsDisplayed()
        composeRule.onNodeWithText("Agregar contacto").assertIsDisplayed()
        composeRule.onNodeWithText("Aún no tienes contactos de confianza.").assertIsDisplayed()
    }

    @Test
    fun contactosExistentesSeMuestranEnLaLista() {
        mostrarPantalla(
            contactos = listOf(
                Contacto(1, 10, "Ana Perez", "912345678"),
                Contacto(2, 10, "Luis Soto", "987654321")
            )
        )

        composeRule.onNodeWithText("Ana Perez").assertIsDisplayed()
        composeRule.onNodeWithText("912345678").assertIsDisplayed()
        composeRule.onNodeWithText("Luis Soto").assertIsDisplayed()
        composeRule.onNodeWithText("987654321").assertIsDisplayed()
    }

    @Test
    fun datosValidosEjecutanCallbackConInformacionCorrecta() {
        var nombreRecibido = ""
        var telefonoRecibido = ""
        var callbackExito: (() -> Unit)? = null

        mostrarPantalla(
            onAgregar = { nombre, telefono, alExito ->
                nombreRecibido = nombre
                telefonoRecibido = telefono
                callbackExito = alExito
            }
        )

        composeRule.onNodeWithText("Nombre").performTextInput("Ana Perez")
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").performTextInput("912345678")
        composeRule.onNodeWithText("Agregar contacto").performClick()

        composeRule.runOnIdle {
            assertEquals("Ana Perez", nombreRecibido)
            assertEquals("912345678", telefonoRecibido)
            assertEquals(true, callbackExito != null)
        }
    }

    @Test
    fun callbackDeExitoLimpiaElFormulario() {
        var cantidadEnvios = 0
        var ultimoNombre = ""
        var ultimoTelefono = ""

        mostrarPantalla(
            onAgregar = { nombre, telefono, alExito ->
                cantidadEnvios++
                ultimoNombre = nombre
                ultimoTelefono = telefono
                alExito()
            }
        )

        composeRule.onNodeWithText("Nombre").performTextInput("Ana Perez")
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").performTextInput("912345678")
        composeRule.onNodeWithText("Agregar contacto").performClick()

        composeRule.onNodeWithText("Nombre").performTextInput("Luis Soto")
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").performTextInput("987654321")
        composeRule.onNodeWithText("Agregar contacto").performClick()

        composeRule.runOnIdle {
            assertEquals(2, cantidadEnvios)
            assertEquals("Luis Soto", ultimoNombre)
            assertEquals("987654321", ultimoTelefono)
        }
    }

    @Test
    fun nombreCortoImpideAgregarContacto() {
        var agregado = false

        mostrarPantalla(
            onAgregar = { _, _, _ -> agregado = true }
        )

        composeRule.onNodeWithText("Nombre").performTextInput("AB")
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").performTextInput("912345678")
        composeRule.onNodeWithText("Agregar contacto").performClick()

        composeRule.onNodeWithText(
            "El nombre debe tener al menos 3 caracteres"
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(false, agregado)
        }
    }

    @Test
    fun telefonoInvalidoImpideAgregarContacto() {
        var agregado = false

        mostrarPantalla(
            onAgregar = { _, _, _ -> agregado = true }
        )

        composeRule.onNodeWithText("Nombre").performTextInput("Ana Perez")
        composeRule.onNodeWithText("Teléfono (ej. 912345678)").performTextInput("123")
        composeRule.onNodeWithText("Agregar contacto").performClick()

        composeRule.runOnIdle {
            assertEquals(false, agregado)
        }
    }

    @Test
    fun errorExternoSeMuestraYSeLimpiaAlEditar() {
        var limpiezas = 0

        mostrarPantalla(
            error = "No se pudo guardar el contacto",
            onLimpiarError = { limpiezas++ }
        )

        composeRule.onNodeWithText("No se pudo guardar el contacto").assertIsDisplayed()
        composeRule.onNodeWithText("Nombre").performTextInput("A")

        composeRule.runOnIdle {
            assertEquals(1, limpiezas)
        }
    }

    @Test
    fun eliminarContactoRequiereConfirmacion() {
        var idEliminado = -1

        mostrarPantalla(
            contactos = listOf(
                Contacto(7, 10, "Ana Perez", "912345678")
            ),
            onEliminar = { idEliminado = it }
        )

        composeRule.onNodeWithContentDescription("Eliminar contacto").performClick()

        composeRule.onNodeWithText(
            "¿Quitar a Ana Perez de tus contactos de confianza?"
        ).assertIsDisplayed()

        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.runOnIdle {
            assertEquals(-1, idEliminado)
        }

        composeRule.onNodeWithContentDescription("Eliminar contacto").performClick()
        composeRule.onNodeWithText("Eliminar").performClick()

        composeRule.runOnIdle {
            assertEquals(7, idEliminado)
        }
    }
}
