package cl.zaror.alertas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.zaror.alertas.data.Alerta
import cl.zaror.alertas.data.AlertasRepository
import cl.zaror.alertas.data.remote.mensajeDeError
import cl.zaror.alertas.domain.ClaveIdempotencia
import cl.zaror.alertas.domain.Permisos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AlertasViewModel(
    private val repositorio: AlertasRepository
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)

    /** Último error al hablar con el servidor, listo para mostrarse. */
    val error: StateFlow<String?> = _error

    /** Clave de idempotencia de la alerta que se está creando (se reutiliza al reintentar). */
    private val claveDeAlerta = ClaveIdempotencia()
    private var enviandoAlerta = false

    fun limpiarError() {
        _error.value = null
    }

    /**
     * Alertas que el usuario tiene permiso de ver:
     * el administrador ve todas; el vecino solo las suyas.
     */
    fun alertasVisibles(usuario: UsuarioSesion): Flow<List<Alerta>> {
        return if (Permisos.puedeVerTodas(usuario.rol)) {
            repositorio.observarTodas()
        } else {
            repositorio.observarDeUsuario(usuario.id)
        }
    }

    /** Trae las alertas del servidor. Si falla, se sigue mostrando la copia local. */
    fun refrescar(usuario: UsuarioSesion) {
        ejecutar { repositorio.refrescar(usuario.id) }
    }

    /**
     * Crea una alerta identificando siempre al usuario de la sesión.
     * Ignora un segundo envío mientras hay uno en curso. Si falla y el usuario reintenta con los
     * mismos datos, se reutiliza la clave y el servidor no crea una alerta duplicada.
     * [onExito] se llama solo cuando el servidor guardó la alerta: la pantalla puede cerrar el
     * formulario entonces, y conservar lo escrito si el envío falla.
     */
    fun registrarAlerta(
        usuario: UsuarioSesion,
        tipo: String,
        descripcion: String,
        ubicacion: String,
        fotoUri: String? = null,
        onExito: () -> Unit = {}
    ) {
        if (enviandoAlerta) return
        enviandoAlerta = true
        val firma = listOf(usuario.id, tipo, descripcion.trim(), ubicacion.trim()).joinToString("|")
        val clave = claveDeAlerta.paraOperacion(firma)
        viewModelScope.launch {
            try {
                repositorio.guardarAlerta(
                    Alerta(
                        tipo = tipo,
                        descripcion = descripcion,
                        ubicacion = ubicacion,
                        fotoUri = fotoUri,
                        reportadaPor = usuario.nombre,
                        usuarioId = usuario.id
                    ),
                    clave
                )
                claveDeAlerta.operacionCompletada()
                onExito()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = mensajeDeError(e)
            } finally {
                enviandoAlerta = false
            }
        }
    }

    fun marcarComoAtendida(usuario: UsuarioSesion, id: Int) {
        if (!Permisos.puedeMarcarAtendida(usuario.rol)) return
        ejecutar { repositorio.marcarAtendida(id) }
    }

    fun cancelarAlerta(usuario: UsuarioSesion, id: Int) {
        ejecutar { repositorio.cancelarPropia(id) }
    }

    fun eliminarAlerta(usuario: UsuarioSesion, id: Int) {
        if (!Permisos.puedeEliminar(usuario.rol)) return
        ejecutar { repositorio.eliminarAlerta(id) }
    }

    private fun ejecutar(operacion: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = mensajeDeError(e)
            }
        }
    }
}