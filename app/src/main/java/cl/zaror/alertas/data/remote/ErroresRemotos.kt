package cl.zaror.alertas.data.remote

import com.google.gson.JsonParser
import java.io.IOException
import retrofit2.HttpException

/**
 * Errores de la app. Cada subclase hereda de ErrorApp, trae su propio mensaje
 * para el usuario y redefine (polimorfismo) si conviene reintentar la operacion.
 */
sealed class ErrorApp(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {

    /** Si tiene sentido volver a intentar la operacion. */
    open val reintentable: Boolean = false

    /** El servidor explico el problema en el cuerpo de la respuesta. */
    class MensajeDelServidor(mensaje: String, val codigo: Int, causa: Throwable? = null) :
        ErrorApp(mensaje, causa)

    class SesionExpirada(causa: Throwable? = null) :
        ErrorApp("Tu sesi\u00f3n expir\u00f3. Cierra sesi\u00f3n e ingresa de nuevo", causa)

    class SinPermiso(causa: Throwable? = null) :
        ErrorApp("No tienes permiso para hacer eso", causa)

    class NoEncontrado(causa: Throwable? = null) :
        ErrorApp("La alerta ya no existe", causa)

    class ErrorDelServidor(val codigo: Int, causa: Throwable? = null) :
        ErrorApp("El servidor respondi\u00f3 con un error ($codigo)", causa) {
        override val reintentable: Boolean = codigo >= 500
    }

    class SinConexion(causa: Throwable? = null) :
        ErrorApp("No se pudo conectar con el servidor", causa) {
        override val reintentable: Boolean = true
    }

    /** Una regla de la app se incumplio (por ejemplo, falta el token de sesion). */
    class ReglaDeNegocio(mensaje: String, causa: Throwable? = null) : ErrorApp(mensaje, causa)

    class Inesperado(causa: Throwable? = null) :
        ErrorApp("Ocurri\u00f3 un error inesperado", causa)
}

/** Clasifica cualquier excepcion como un ErrorApp. */
fun Throwable.aErrorApp(): ErrorApp = when (this) {
    is ErrorApp -> this
    is HttpException -> {
        val delServidor = textoDelServidor(this)
        when {
            delServidor != null -> ErrorApp.MensajeDelServidor(delServidor, code(), this)
            code() == 401 -> ErrorApp.SesionExpirada(this)
            code() == 403 -> ErrorApp.SinPermiso(this)
            code() == 404 -> ErrorApp.NoEncontrado(this)
            else -> ErrorApp.ErrorDelServidor(code(), this)
        }
    }
    is IOException -> ErrorApp.SinConexion(this)
    is IllegalStateException -> ErrorApp.ReglaDeNegocio(message ?: "Error inesperado", this)
    else -> ErrorApp.Inesperado(this)
}

/** Convierte un error de red o del servidor en un mensaje corto para el usuario. */
fun mensajeDeError(e: Throwable): String = e.aErrorApp().message ?: ""

private fun textoDelServidor(e: HttpException): String? {
    return runCatching {
        val cuerpo = e.response()?.errorBody()?.string().orEmpty()
        JsonParser.parseString(cuerpo).asJsonObject.get("error").asString
    }.getOrNull()
}