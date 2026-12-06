package cl.zaror.alertas.domain

import java.util.UUID

/**
 * Clave de idempotencia de una operación. Se genera una vez y se reutiliza mientras se reintenta
 * la misma operación (mismos datos); una operación nueva recibe una clave nueva.
 * El servidor usa la clave para no crear dos veces la misma alerta.
 */
class ClaveIdempotencia(
    private val generar: () -> String = { UUID.randomUUID().toString() }
) {

    private var firmaActual: String? = null
    private var claveActual: String? = null

    /** Clave para la operación con esta firma de datos: la misma si es un reintento. */
    fun paraOperacion(firma: String): String {
        val existente = claveActual
        if (existente != null && firma == firmaActual) {
            return existente
        }
        val nueva = generar()
        claveActual = nueva
        firmaActual = firma
        return nueva
    }

    /** La operación terminó bien: la siguiente será una operación nueva. */
    fun operacionCompletada() {
        claveActual = null
        firmaActual = null
    }
}