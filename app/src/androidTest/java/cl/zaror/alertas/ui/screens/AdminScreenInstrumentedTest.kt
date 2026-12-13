package cl.zaror.alertas.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.zaror.alertas.data.TokenManager
import cl.zaror.alertas.data.remote.*
import cl.zaror.alertas.viewmodel.AdminViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private class FakeAdminApi : AuthApi {

    val pendiente = UsuarioResponse(
        1L, "Ana Vecina", "912345678", "VECINO", "PENDIENTE"
    )

    val aprobado = UsuarioResponse(
        2L, "Pedro Vecino", "923456789", "VECINO", "APROBADO"
    )

    val cuadraPrueba = CuadraResponse(
        1L, "Calle Uno", "100-200", "Norte"
    )

    override suspend fun login(datos: LoginRequest) =
        TokenResponse("token-prueba", "Bearer", 3600)

    override suspend fun registrar(datos: RegistroRequest) = pendiente

    override suspend fun obtenerPerfil(autorizacion: String) = aprobado

    override suspend fun actualizarPerfil(
        autorizacion: String,
        datos: PerfilRequest
    ) = aprobado

    override suspend fun cambiarClave(
        autorizacion: String,
        datos: CambiarClaveRequest
    ) {}

    override suspend fun usuariosPorEstado(
        autorizacion: String,
        estado: String
    ): List<UsuarioResponse> {
        return when (estado) {
            "PENDIENTE" -> listOf(pendiente)
            "APROBADO" -> listOf(aprobado)
            else -> emptyList()
        }
    }

    override suspend fun cuadras(autorizacion: String) =
        listOf(cuadraPrueba)

    override suspend fun aprobarUsuario(
        autorizacion: String,
        id: Long,
        datos: AprobarRequest
    ) = pendiente

    override suspend fun rechazarUsuario(
        autorizacion: String,
        id: Long
    ) = pendiente

    override suspend fun cambiarRolUsuario(
        autorizacion: String,
        id: Long,
        datos: RolRequest
    ) = aprobado

    override suspend fun restablecerClaveUsuario(
        autorizacion: String,
        id: Long
    ) = ClaveTemporalResponse("Temporal123")
}

@RunWith(AndroidJUnit4::class)
class AdminScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tokenManager: TokenManager
    private lateinit var api: FakeAdminApi
    private lateinit var viewModel: AdminViewModel

    @Before
    fun preparar() = runBlocking {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        tokenManager = TokenManager(context)
        tokenManager.limpiar()
        tokenManager.guardar("token-prueba", "ADMIN")

        api = FakeAdminApi()
        viewModel = AdminViewModel(api, tokenManager)
    }

    @After
    fun limpiar() = runBlocking {
        tokenManager.limpiar()
    }

    @Test
    fun panelCargaUsuariosPendientesYFiltros() {
        composeRule.setContent {
            MaterialTheme {
                AdminScreen(
                    viewModel = viewModel,
                    onVolver = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10000) {
            viewModel.estado.value.usuarios.isNotEmpty() &&
                viewModel.estado.value.cuadras.isNotEmpty() &&
                !viewModel.estado.value.cargando
        }

        composeRule.onNodeWithText("Administrar vecinos")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Pendientes")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Aprobados")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Rechazados")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Ana Vecina")
            .assertIsDisplayed()

        composeRule.onNodeWithText("912345678")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Elegir cuadra")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Aprobar")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Rechazar")
            .assertIsDisplayed()

        assertEquals("PENDIENTE", viewModel.estado.value.filtro)
        assertEquals(1, viewModel.estado.value.usuarios.size)
        assertEquals(1, viewModel.estado.value.cuadras.size)
    }
}

