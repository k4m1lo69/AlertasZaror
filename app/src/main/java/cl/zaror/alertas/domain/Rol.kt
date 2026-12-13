package cl.zaror.alertas.domain

/**
 * Roles de la app. El rol se calcula, nunca lo elige el usuario al registrarse.
 *
 * Jerarquia (herencia):
 *   Rol
 *   |-- VECINO
 *   |-- Gestion (supervisan la comunidad: ven todas las alertas)
 *       |-- DIRECTIVA
 *       |-- COORDINADOR
 *       |-- ADMINISTRADOR
 *
 * Cada rol redefine (polimorfismo) lo que puede hacer. Permisos solo delega.
 */
sealed class Rol(val nombre: String, val etiqueta: String) {

    open val puedeVerTodas: Boolean = false
    open val puedeMarcarAtendida: Boolean = false
    open val puedeAdministrarUsuarios: Boolean = false
    open val puedeEliminar: Boolean = false
    open val puedeCancelarPropias: Boolean = false

    /** Roles que supervisan la comunidad. */
    sealed class Gestion(nombre: String, etiqueta: String) : Rol(nombre, etiqueta) {
        override val puedeVerTodas: Boolean = true
    }

    object VECINO : Rol("VECINO", "Vecino") {
        override val puedeCancelarPropias: Boolean = true
    }

    object DIRECTIVA : Gestion("DIRECTIVA", "Directiva")

    object COORDINADOR : Gestion("COORDINADOR", "Coordinador de cuadra") {
        override val puedeMarcarAtendida: Boolean = true
    }

    object ADMINISTRADOR : Gestion("ADMINISTRADOR", "Administrador") {
        override val puedeMarcarAtendida: Boolean = true
        override val puedeAdministrarUsuarios: Boolean = true
        override val puedeEliminar: Boolean = true
    }

    override fun toString(): String = nombre

    companion object {
        /** Todos los roles existentes. */
        val entries: List<Rol>
            get() = listOf(VECINO, DIRECTIVA, COORDINADOR, ADMINISTRADOR)

        /** Convierte el texto que manda el servidor. Cualquier valor desconocido es VECINO. */
        fun desdeServidor(texto: String?): Rol = when (texto?.trim()?.uppercase()) {
            "ADMIN", "ADMINISTRADOR" -> ADMINISTRADOR
            "COORDINADOR" -> COORDINADOR
            "DIRECTIVA" -> DIRECTIVA
            else -> VECINO
        }
    }
}