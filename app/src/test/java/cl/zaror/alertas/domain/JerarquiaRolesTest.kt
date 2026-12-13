package cl.zaror.alertas.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JerarquiaRolesTest {

    @Test
    fun losRolesDeGestionHeredanDeGestion() {
        val nombres = Rol.entries.filterIsInstance<Rol.Gestion>().map { it.nombre }

        assertEquals(listOf("DIRECTIVA", "COORDINADOR", "ADMINISTRADOR"), nombres)
    }

    @Test
    fun elVecinoNoEsDeGestion() {
        val vecino: Rol = Rol.VECINO

        assertFalse(vecino is Rol.Gestion)
        assertFalse(vecino.puedeVerTodas)
    }

    @Test
    fun todoRolDeGestionVeTodasLasAlertas() {
        Rol.entries.filterIsInstance<Rol.Gestion>().forEach { assertTrue(it.puedeVerTodas) }
    }

    @Test
    fun cadaRolRedefineSusPermisos() {
        assertTrue(Rol.VECINO.puedeCancelarPropias)
        assertFalse(Rol.DIRECTIVA.puedeMarcarAtendida)
        assertTrue(Rol.COORDINADOR.puedeMarcarAtendida)
        assertFalse(Rol.COORDINADOR.puedeEliminar)
        assertTrue(Rol.ADMINISTRADOR.puedeMarcarAtendida)
        assertTrue(Rol.ADMINISTRADOR.puedeAdministrarUsuarios)
        assertTrue(Rol.ADMINISTRADOR.puedeEliminar)
        assertFalse(Rol.ADMINISTRADOR.puedeCancelarPropias)
    }

    @Test
    fun soloElVecinoCancelaSuPropiaAlertaActiva() {
        assertTrue(Permisos.puedeCancelar(Rol.VECINO, 1, 1, Permisos.ESTADO_ACTIVA))
        assertFalse(Permisos.puedeCancelar(Rol.VECINO, 1, 2, Permisos.ESTADO_ACTIVA))
        assertFalse(Permisos.puedeCancelar(Rol.VECINO, 1, 1, Permisos.ESTADO_ATENDIDA))
        assertFalse(Permisos.puedeCancelar(Rol.ADMINISTRADOR, 1, 1, Permisos.ESTADO_ACTIVA))
    }

    @Test
    fun toStringDevuelveElNombreDelRol() {
        assertEquals("ADMINISTRADOR", Rol.ADMINISTRADOR.toString())
        assertEquals("Coordinador de cuadra", Rol.COORDINADOR.etiqueta)
    }
}