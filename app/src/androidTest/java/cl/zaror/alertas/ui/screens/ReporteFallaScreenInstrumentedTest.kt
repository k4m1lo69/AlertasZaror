package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReporteFallaScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val tipo = "Sirena sin sonido"
    private val equipo = "Sector norte"
    private val descripcion = "La sirena presenta una falla durante la activación."

    private fun mostrarPantalla(
        nombre: String = "Usuario de prueba",
        onRegistrar: (String, String, String) -> Unit = { _, _, _ -> }
    ) {
        composeRule.setContent {
            MaterialTheme {
                ReporteFallaScreen(
                    nombreUsuario = nombre,
                    onRegistrar = onRegistrar
                )
            }
        }
    }

    @Test
    fun formularioMuestraElementosPrincipales() {
        mostrarPantalla()

        composeRule.onNodeWithText("Reporte de falla del sistema").assertIsDisplayed()
        composeRule.onNodeWithText("Tipo de falla").assertIsDisplayed()
        composeRule.onNodeWithText("Equipo o sector afectado").assertIsDisplayed()
        composeRule.onNodeWithText("Descripción").assertIsDisplayed()
        composeRule.onNodeWithText("Registrar falla").assertIsDisplayed()
    }

    @Test
    fun muestraNombreDeQuienReporta() {
        mostrarPantalla(nombre = "María González")

        composeRule.onNodeWithText("Reportada por: María González").assertIsDisplayed()
    }

    @Test
    fun muestraLosCuatroTiposDeFalla() {
        mostrarPantalla()

        listOf(
            "Sirena sin sonido",
            "Batería baja",
            "Sin energía eléctrica",
            "Botón dañado"
        ).forEach { opcion ->
            composeRule.onNodeWithText(opcion).assertIsDisplayed()
        }
    }

    @Test
    fun formularioVacioImpideRegistrar() {
        var registrado = false
        mostrarPantalla { _, _, _ -> registrado = true }

        composeRule.onNodeWithText("Registrar falla").performClick()

        composeRule.onNodeWithText("Debes seleccionar el tipo de falla").assertIsDisplayed()
        composeRule.onNodeWithText("El equipo o sector debe tener al menos 3 caracteres").assertIsDisplayed()
        composeRule.onNodeWithText("La descripción es obligatoria").assertIsDisplayed()
        assertEquals(false, registrado)
    }

    @Test
    fun equipoConMenosDeTresCaracteresImpideRegistrar() {
        var registrado = false
        mostrarPantalla { _, _, _ -> registrado = true }

        composeRule.onNodeWithText(tipo).performClick()
        composeRule.onNodeWithText("Equipo o sector afectado").performTextInput("AB")
        composeRule.onNodeWithText("Descripción").performTextInput(descripcion)
        composeRule.onNodeWithText("Registrar falla").performClick()

        composeRule.onNodeWithText(
            "El equipo o sector debe tener al menos 3 caracteres"
        ).assertIsDisplayed()
        assertEquals(false, registrado)
    }

    @Test
    fun descripcionCortaImpideRegistrar() {
        var registrado = false
        mostrarPantalla { _, _, _ -> registrado = true }

        composeRule.onNodeWithText(tipo).performClick()
        composeRule.onNodeWithText("Equipo o sector afectado").performTextInput(equipo)
        composeRule.onNodeWithText("Descripción").performTextInput("Falla")
        composeRule.onNodeWithText("Registrar falla").performClick()

        composeRule.onNodeWithText(
            "La descripción debe tener al menos 10 caracteres"
        ).assertIsDisplayed()
        assertEquals(false, registrado)
    }

    @Test
    fun descripcionSuperiorA240CaracteresImpideRegistrar() {
        var registrado = false
        mostrarPantalla { _, _, _ -> registrado = true }

        composeRule.onNodeWithText(tipo).performClick()
        composeRule.onNodeWithText("Equipo o sector afectado").performTextInput(equipo)
        composeRule.onNodeWithText("Descripción").performTextInput("A".repeat(241))
        composeRule.onNodeWithText("Registrar falla").performClick()

        composeRule.onNodeWithText(
            "La descripción no puede superar 240 caracteres"
        ).assertIsDisplayed()
        assertEquals(false, registrado)
    }

    @Test
    fun datosValidosEjecutanCallbackConValoresLimpios() {
        var tipoRecibido = ""
        var descripcionRecibida = ""
        var equipoRecibido = ""

        mostrarPantalla { tipoFalla, detalle, sector ->
            tipoRecibido = tipoFalla
            descripcionRecibida = detalle
            equipoRecibido = sector
        }

        composeRule.onNodeWithText(tipo).performClick()
        composeRule.onNodeWithText("Equipo o sector afectado")
            .performTextInput("  $equipo  ")
        composeRule.onNodeWithText("Descripción")
            .performTextInput("  $descripcion  ")

        composeRule.onNodeWithText("Registrar falla").performClick()

        composeRule.runOnIdle {
            assertEquals(tipo, tipoRecibido)
            assertEquals(descripcion, descripcionRecibida)
            assertEquals(equipo, equipoRecibido)
        }
    }
}

