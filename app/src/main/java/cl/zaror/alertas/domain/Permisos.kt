package cl.zaror.alertas.domain

/** Reglas de quien puede hacer que con las alertas. Cada Rol define sus propios permisos. */
object Permisos {

    const val ESTADO_ACTIVA = "Activa"
    const val ESTADO_ATENDIDA = "Atendida"
    const val ESTADO_CANCELADA = "Cancelada"

    /** Administrador, coordinador y directiva ven todas las alertas; el vecino solo las suyas. */
    fun puedeVerTodas(rol: Rol): Boolean = rol.puedeVerTodas

    /** Administrador y coordinador marcan una alerta como atendida. */
    fun puedeMarcarAtendida(rol: Rol): Boolean = rol.puedeMarcarAtendida

    /** Solo el administrador aprueba vecinos, cambia roles y restablece contrasenas. */
    fun puedeAdministrarUsuarios(rol: Rol): Boolean = rol.puedeAdministrarUsuarios

    /** Solo el administrador elimina alertas (para no perder evidencia). */
    fun puedeEliminar(rol: Rol): Boolean = rol.puedeEliminar

    /** El vecino puede cancelar su propia alerta mientras siga activa. */
    fun puedeCancelar(
        rol: Rol,
        usuarioId: Int,
        duenoId: Int,
        estado: String
    ): Boolean {
        return rol.puedeCancelarPropias && usuarioId == duenoId && estado == ESTADO_ACTIVA
    }
}