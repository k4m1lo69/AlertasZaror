package cl.zaror.alertas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import cl.zaror.alertas.data.*
import cl.zaror.alertas.domain.Permisos
import cl.zaror.alertas.domain.Rol
import cl.zaror.alertas.ui.components.AlertaCard
import cl.zaror.alertas.ui.screens.AdminScreen
import cl.zaror.alertas.ui.screens.ContactosScreen
import cl.zaror.alertas.ui.screens.CuentaScreen
import cl.zaror.alertas.ui.screens.LoginScreen
import cl.zaror.alertas.ui.screens.NuevaAlertaScreen
import cl.zaror.alertas.ui.screens.RegistroScreen
import cl.zaror.alertas.ui.screens.ReporteFallaScreen
import cl.zaror.alertas.ui.theme.AlertasZaror10Theme
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.zaror.alertas.viewmodel.*

class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)

        val db = AppDatabase.obtener(this)

        val repository = AlertasRepository(
            db.alertaDao(),
            cl.zaror.alertas.data.remote.RetrofitClient.alertasApi,
            TokenManager(this)
        )
        val factory = AlertasViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[AlertasViewModel::class.java]

        val contactosFactory = ContactosViewModelFactory(
            ContactosRepository(db.contactoDao())
        )
        val contactosViewModel = ViewModelProvider(
            this,
            contactosFactory
        )[ContactosViewModel::class.java]

        val ubicacionViewModel = ViewModelProvider(
            this,
            UbicacionViewModelFactory(
                GeocodingRepository(
                    cl.zaror.alertas.data.remote.RetrofitClient.geocodingApi
                ),
                ClimaRepository(
                    cl.zaror.alertas.data.remote.RetrofitClient.climaApi
                ),
                UbicacionGps(this)
            )
        )[UbicacionViewModel::class.java]

        val usuarioDao = db.usuarioDao()
        val sesionManager = SesionManager(this)

        val authFactory = AuthViewModelFactory(
            UsuariosRepository(usuarioDao),
            sesionManager,
            usuarioDao,
            cl.zaror.alertas.data.remote.RetrofitClient.authApi,
            TokenManager(this)
        )
        val authViewModel = ViewModelProvider(
            this,
            authFactory
        )[AuthViewModel::class.java]

        val adminViewModel = ViewModelProvider(
            this,
            AdminViewModelFactory(
                cl.zaror.alertas.data.remote.RetrofitClient.authApi,
                TokenManager(this)
            )
        )[AdminViewModel::class.java]

        setContent {
            AlertasZaror10Theme {
                AccesoApp(authViewModel, viewModel, contactosViewModel, ubicacionViewModel, adminViewModel)
            }
        }
    }
}

/** Decide qué mostrar según la sesión: carga, login/registro o la app. */
@Composable
fun AccesoApp(
    authViewModel: AuthViewModel,
    viewModel: AlertasViewModel,
    contactosViewModel: ContactosViewModel,
    ubicacionViewModel: UbicacionViewModel,
    adminViewModel: AdminViewModel
) {
    val estado by authViewModel.estadoSesion.collectAsState()
    val error by authViewModel.error.collectAsState()
    val procesando by authViewModel.procesando.collectAsState()
    var mostrarRegistro by remember { mutableStateOf(false) }

    when (val sesion = estado) {
        EstadoSesion.Cargando -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        EstadoSesion.SinSesion -> if (mostrarRegistro) {
            RegistroScreen(
                error = error,
                procesando = procesando,
                onRegistrar = authViewModel::registrar,
                onVolverALogin = {
                    authViewModel.limpiarError()
                    mostrarRegistro = false
                },
                onLimpiarError = authViewModel::limpiarError
            )
        } else {
            LoginScreen(
                error = error,
                procesando = procesando,
                onIniciarSesion = authViewModel::iniciarSesion,
                onIrARegistro = {
                    authViewModel.limpiarError()
                    mostrarRegistro = true
                },
                onLimpiarError = authViewModel::limpiarError
            )
        }

        is EstadoSesion.Activa -> AlertasApp(
            viewModel = viewModel,
            contactosViewModel = contactosViewModel,
            ubicacionViewModel = ubicacionViewModel,
            authViewModel = authViewModel,
            adminViewModel = adminViewModel,
            usuario = sesion.usuario,
            onCerrarSesion = authViewModel::cerrarSesion
        )
    }
}

@Composable
fun AlertasApp(
    viewModel: AlertasViewModel,
    contactosViewModel: ContactosViewModel,
    ubicacionViewModel: UbicacionViewModel,
    authViewModel: AuthViewModel,
    adminViewModel: AdminViewModel,
    usuario: UsuarioSesion,
    onCerrarSesion: () -> Unit
) {
    var pantalla by remember { mutableStateOf("Inicio") }
    val alertasFlow = remember(usuario) { viewModel.alertasVisibles(usuario) }
    val alertas by alertasFlow.collectAsState(initial = emptyList())
    val contactosFlow = remember(usuario) { contactosViewModel.contactos(usuario) }
    val contactos by contactosFlow.collectAsState(initial = emptyList())
    val errorContacto by contactosViewModel.error.collectAsState()
    val errorAlertas by viewModel.error.collectAsState()
    val estadoUbicacion by ubicacionViewModel.estado.collectAsState()
    val estadoClima by ubicacionViewModel.estadoClima.collectAsState()
    val mensajeCuenta by authViewModel.mensaje.collectAsState()
    val procesandoCuenta by authViewModel.procesando.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val esAdmin = Permisos.puedeVerTodas(usuario.rol)
    val activas = alertas.count { it.estado == "Activa" }

    // Trae las alertas del servidor al abrir la app y al volver a Inicio o Alertas.
    LaunchedEffect(usuario, pantalla) {
        if (pantalla == "Inicio" || pantalla == "Alertas") {
            viewModel.refrescar(usuario)
        }
    }

    LaunchedEffect(errorAlertas) {
        errorAlertas?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limpiarError()
        }
    }

    val pestanas = listOf(
        Triple("Inicio", "Inicio", Icons.Default.Home),
        Triple("Alertas", "Alertas", Icons.Default.Notifications),
        Triple("Nueva", "Nueva", Icons.Default.AddCircle),
        Triple("Falla", "Falla", Icons.Default.Build),
        Triple("Contactos", "Contactos", Icons.Default.Contacts)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                pestanas.forEach { (ruta, etiqueta, icono) ->
                    NavigationBarItem(
                        selected = pantalla == ruta,
                        onClick = { pantalla = ruta },
                        icon = { Icon(icono, contentDescription = etiqueta) },
                        label = { Text(etiqueta) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (pantalla !in listOf("Nueva", "Falla", "Contactos", "Cuenta", "Admin")) {
                BotonAlarma { pantalla = "Nueva" }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = pantalla,
            modifier = Modifier.padding(padding),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "AnimacionPantallas"
        ) { pantallaActual ->
            when (pantallaActual) {
                "Inicio" -> PantallaInicio(
                    usuario = usuario.nombre,
                    esAdmin = esAdmin,
                    activas = activas,
                    total = alertas.size,
                    rolTexto = usuario.rol.etiqueta,
                    onMiCuenta = { pantalla = "Cuenta" },
                    onAdministrar = if (Permisos.puedeAdministrarUsuarios(usuario.rol)) {
                        { pantalla = "Admin" }
                    } else {
                        null
                    },
                    onCerrarSesion = onCerrarSesion
                )
                "Nueva" -> NuevaAlertaScreen(
                    nombreUsuario = usuario.nombre,
                    estadoUbicacion = estadoUbicacion,
                    estadoClima = estadoClima,
                    onBuscarUbicacion = ubicacionViewModel::buscar,
                    onUbicacionAplicada = ubicacionViewModel::consumir,
                    onConsultarClima = ubicacionViewModel::consultarClima
                ) { tipo, descripcion, ubicacion, fotoUri ->
                    viewModel.registrarAlerta(
                        usuario = usuario,
                        tipo = tipo,
                        descripcion = descripcion,
                        ubicacion = ubicacion,
                        fotoUri = fotoUri,
                        onExito = { if (pantalla == "Nueva") pantalla = "Alertas" }
                    )
                }

                "Falla" -> ReporteFallaScreen(
                    nombreUsuario = usuario.nombre
                ) { tipoFalla, descripcion, equipo ->
                    viewModel.registrarAlerta(
                        usuario = usuario,
                        tipo = "Falla de alarma",
                        descripcion = "[$tipoFalla] $descripcion",
                        ubicacion = equipo,
                        onExito = { if (pantalla == "Falla") pantalla = "Alertas" }
                    )
                }

                "Cuenta" -> CuentaScreen(
                    usuario = usuario,
                    mensaje = mensajeCuenta,
                    procesando = procesandoCuenta,
                    onGuardarPerfil = { nombre, direccion ->
                        authViewModel.guardarPerfil(usuario.id, nombre, direccion)
                    },
                    onCambiarClave = authViewModel::cambiarClave,
                    onLimpiarMensaje = authViewModel::limpiarMensaje,
                    onVolver = {
                        authViewModel.limpiarMensaje()
                        pantalla = "Inicio"
                    }
                )

                "Admin" -> if (Permisos.puedeAdministrarUsuarios(usuario.rol)) {
                    AdminScreen(
                        viewModel = adminViewModel,
                        onVolver = { pantalla = "Inicio" }
                    )
                } else {
                    Text("No tienes permiso para esta sección.", modifier = Modifier.padding(24.dp))
                }

                "Contactos" -> ContactosScreen(
                    contactos = contactos,
                    error = errorContacto,
                    onAgregar = { nombre, telefono, alExito ->
                        contactosViewModel.agregar(usuario, nombre, telefono, alExito)
                    },
                    onEliminar = { id -> contactosViewModel.eliminar(usuario, id) },
                    onLimpiarError = contactosViewModel::limpiarError
                )

                "Alertas" -> if (alertas.isEmpty()) {
                    Text(
                        if (esAdmin) {
                            "Aún no hay alertas registradas."
                        } else {
                            "Aún no tienes alertas. Usa «Activar alarma» para registrar una."
                        },
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 96.dp
                        )
                    ) {
                        items(alertas, key = { it.id }) { alerta ->
                            AlertaCard(
                                alerta = alerta,
                                puedeAtender = Permisos.puedeMarcarAtendida(usuario.rol) &&
                                        alerta.estado == Permisos.ESTADO_ACTIVA,
                                puedeCancelar = Permisos.puedeCancelar(
                                    rol = usuario.rol,
                                    usuarioId = usuario.id,
                                    duenoId = alerta.usuarioId,
                                    estado = alerta.estado
                                ),
                                puedeEliminar = Permisos.puedeEliminar(usuario.rol),
                                mostrarReportante = esAdmin,
                                onAtender = { id -> viewModel.marcarComoAtendida(usuario, id) },
                                onCancelar = { id -> viewModel.cancelarAlerta(usuario, id) },
                                onEliminar = { id -> viewModel.eliminarAlerta(usuario, id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Botón con animación de pulso infinita para llamar la atención. */
@Composable
private fun PantallaInicio(
    usuario: String,
    esAdmin: Boolean,
    activas: Int,
    total: Int,
    rolTexto: String,
    onMiCuenta: () -> Unit,
    onAdministrar: (() -> Unit)?,
    onCerrarSesion: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    val entrada by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 750),
        label = "entradaInicio"
    )

    val contador by animateIntAsState(
        targetValue = activas,
        animationSpec = tween(durationMillis = 650),
        label = "contadorAlertas"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .graphicsLayer {
                alpha = entrada
                translationY = (1f - entrada) * 28f
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    Icons.Default.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.padding(15.dp).size(34.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column {
                Text(
                    "Alertas Zaror",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    "Junta de Vecinos Población Zaror",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (activas > 0) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (activas > 0) "Atención: hay alertas activas"
                        else "Estado de las alertas",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Text(
                    contador.toString(),
                    style = MaterialTheme.typography.displayLarge
                )

                Text(
                    if (esAdmin) "Alertas activas en la comunidad"
                    else "Alertas activas registradas por ti",
                    style = MaterialTheme.typography.bodyMedium
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                )

                Text(
                    if (esAdmin) "Total registradas: $total"
                    else "Total de mis alertas: $total",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(14.dp))

                Column {
                    Text(
                        "¡Bienvenido!",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        usuario,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        rolTexto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onMiCuenta,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Edit, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Mi cuenta")
        }

        if (onAdministrar != null) {
            Button(
                onClick = onAdministrar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Administrar vecinos")
            }
        }

        TextButton(
            onClick = onCerrarSesion,
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.Default.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión")
        }
    }
}

@Composable
private fun BotonAlarma(onClick: () -> Unit) {
    val contexto = androidx.compose.ui.platform.LocalContext.current
    val propietario = LocalLifecycleOwner.current

    var animacionesActivas by remember {
        mutableStateOf(
            android.provider.Settings.Global.getFloat(
                contexto.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) != 0f
        )
    }

    DisposableEffect(propietario, contexto) {
        val observador = androidx.lifecycle.LifecycleEventObserver { _, evento ->
            if (evento == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                animacionesActivas =
                    android.provider.Settings.Global.getFloat(
                        contexto.contentResolver,
                        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f
                    ) != 0f
            }
        }

        propietario.lifecycle.addObserver(observador)

        onDispose {
            propietario.lifecycle.removeObserver(observador)
        }
    }

    val transicion = rememberInfiniteTransition(label = "pulso")

    val escalaPulso by transicion.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(800),
            RepeatMode.Reverse
        ),
        label = "escala"
    )

    val escala = if (animacionesActivas) escalaPulso else 1f

    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.graphicsLayer {
            scaleX = escala
            scaleY = escala
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(Icons.Default.NotificationsActive, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Activar alarma")
    }
}
