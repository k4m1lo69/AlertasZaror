package cl.zaror.alertas.backend.alertas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import cl.zaror.alertas.backend.alertas.AlertaExcepciones.AccesoDenegadoException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.AlertaNoEncontradaException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.ClaveReutilizadaException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.EstadoInvalidoException;
import cl.zaror.alertas.backend.auth.AuthExcepciones.ValidacionException;

class AlertaServiceTest {

    private static final Instant AHORA = Instant.parse("2026-11-12T12:00:00Z");
    private static final long VECINO = 10L;
    private static final long OTRO_VECINO = 11L;
    private static final long ADMIN = 1L;
    private static final String CLAVE = "3f2b8c1e-9a4d-4e7b-8c55-1d2e3f4a5b6c";

    private final AlertaRepository repo = mock(AlertaRepository.class);
    private final AlertaService servicio = new AlertaService(repo, Clock.fixed(AHORA, ZoneOffset.UTC));

    private Alerta alerta(long id, long usuarioId, String estado) {
        return new Alerta(id, usuarioId, "EMERGENCIA", "Descripción de prueba", "Pasaje Uno 123",
                null, estado, AHORA, null, null, "Vecino Prueba");
    }

    /** La alerta tal como quedaría guardada al crearla con solicitudValida(). */
    private Alerta alertaDeLaSolicitud(long id, long usuarioId) {
        return new Alerta(id, usuarioId, "EMERGENCIA", "Humo en el pasaje", "Pasaje Uno 123",
                null, "ACTIVA", AHORA, null, null, "Vecino Prueba");
    }

    private AlertaRequest solicitudValida() {
        return new AlertaRequest("EMERGENCIA", "  Humo en el pasaje  ", " Pasaje Uno 123 ", null);
    }

    @Test
    void crearDebeGuardarConElUsuarioDelTokenYTextosRecortados() {
        when(repo.crear(anyLong(), anyString(), anyString(), anyString(), any(), any())).thenReturn(5L);
        when(repo.buscarPorId(5L)).thenReturn(Optional.of(alerta(5L, VECINO, "ACTIVA")));

        AlertaResponse r = servicio.crear(VECINO, solicitudValida());

        verify(repo).crear(eq(VECINO), eq("EMERGENCIA"), eq("Humo en el pasaje"), eq("Pasaje Uno 123"),
                isNull(), isNull());
        verify(repo, never()).buscarPorClave(anyString());
        assertThat(r.id()).isEqualTo(5L);
        assertThat(r.estado()).isEqualTo("ACTIVA");
    }

    @Test
    void crearConDatosInvalidosDebeInformarTodosLosErrores() {
        AlertaRequest mala = new AlertaRequest("OTRO", "corta", " ", null);

        assertThatThrownBy(() -> servicio.crear(VECINO, mala))
                .isInstanceOfSatisfying(ValidacionException.class, e ->
                        assertThat(e.errores()).containsKeys("tipo", "descripcion", "ubicacion"));
        verify(repo, never()).crear(anyLong(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void crearConClaveNuevaDebeGuardarLaClave() {
        when(repo.buscarPorClave(CLAVE)).thenReturn(Optional.empty());
        when(repo.crear(anyLong(), anyString(), anyString(), anyString(), any(), anyString())).thenReturn(5L);
        when(repo.buscarPorId(5L)).thenReturn(Optional.of(alertaDeLaSolicitud(5L, VECINO)));

        AlertaResponse r = servicio.crear(VECINO, solicitudValida(), CLAVE);

        verify(repo).crear(eq(VECINO), eq("EMERGENCIA"), eq("Humo en el pasaje"), eq("Pasaje Uno 123"),
                isNull(), eq(CLAVE));
        assertThat(r.id()).isEqualTo(5L);
    }

    @Test
    void repetirLaMismaClaveConLosMismosDatosDevuelveLaAlertaAnteriorSinCrearOtra() {
        when(repo.buscarPorClave(CLAVE)).thenReturn(Optional.of(alertaDeLaSolicitud(5L, VECINO)));

        AlertaResponse r = servicio.crear(VECINO, solicitudValida(), CLAVE);

        assertThat(r.id()).isEqualTo(5L);
        verify(repo, never()).crear(anyLong(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void repetirLaMismaClaveConDatosDistintosDebeRechazarse() {
        when(repo.buscarPorClave(CLAVE)).thenReturn(Optional.of(alertaDeLaSolicitud(5L, VECINO)));
        AlertaRequest distinta = new AlertaRequest("EMERGENCIA", "Otra descripción distinta", "Pasaje Uno 123", null);

        assertThatThrownBy(() -> servicio.crear(VECINO, distinta, CLAVE))
                .isInstanceOf(ClaveReutilizadaException.class);
        verify(repo, never()).crear(anyLong(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void laClaveDeOtroUsuarioNoDebePoderReutilizarse() {
        when(repo.buscarPorClave(CLAVE)).thenReturn(Optional.of(alertaDeLaSolicitud(5L, OTRO_VECINO)));

        assertThatThrownBy(() -> servicio.crear(VECINO, solicitudValida(), CLAVE))
                .isInstanceOf(ClaveReutilizadaException.class);
    }

    @Test
    void solicitudesSimultaneasConLaMismaClaveNoDebenCrearDosAlertas() {
        // La primera consulta no ve nada; al insertar, la restricción UNIQUE de la base rechaza
        // la segunda solicitud, y el servicio devuelve la alerta que creó la primera.
        when(repo.buscarPorClave(CLAVE)).thenReturn(Optional.empty(), Optional.of(alertaDeLaSolicitud(5L, VECINO)));
        when(repo.crear(anyLong(), anyString(), anyString(), anyString(), any(), anyString()))
                .thenThrow(new DuplicateKeyException("ORA-00001: restricción única violada"));

        AlertaResponse r = servicio.crear(VECINO, solicitudValida(), CLAVE);

        assertThat(r.id()).isEqualTo(5L);
    }

    @Test
    void unaClaveConFormatoInvalidoDebeRechazarse() {
        assertThatThrownBy(() -> servicio.crear(VECINO, solicitudValida(), "corta"))
                .isInstanceOfSatisfying(ValidacionException.class, e ->
                        assertThat(e.errores()).containsKey("idempotencyKey"));
        verify(repo, never()).crear(anyLong(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void vecinoSoloDebeListarSusAlertas() {
        when(repo.listarDeUsuario(VECINO)).thenReturn(List.of(alerta(1L, VECINO, "ACTIVA")));

        List<AlertaResponse> lista = servicio.listar(VECINO, false);

        assertThat(lista).hasSize(1);
        verify(repo, never()).listarTodas();
    }

    @Test
    void administradorDebeListarTodas() {
        when(repo.listarTodas()).thenReturn(List.of(
                alerta(1L, VECINO, "ACTIVA"), alerta(2L, OTRO_VECINO, "ACTIVA")));

        assertThat(servicio.listar(ADMIN, true)).hasSize(2);
        verify(repo, never()).listarDeUsuario(anyLong());
    }

    @Test
    void vecinoNoDebeVerLaAlertaDeOtroVecino() {
        when(repo.buscarPorId(2L)).thenReturn(Optional.of(alerta(2L, OTRO_VECINO, "ACTIVA")));

        assertThatThrownBy(() -> servicio.obtener(2L, VECINO, false))
                .isInstanceOf(AlertaNoEncontradaException.class);
    }

    @Test
    void obtenerInexistenteDebeFallar() {
        when(repo.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener(99L, ADMIN, true))
                .isInstanceOf(AlertaNoEncontradaException.class);
    }

    @Test
    void administradorDebePoderMarcarAtendidaYQuedaRegistrado() {
        when(repo.buscarPorId(3L)).thenReturn(Optional.of(alerta(3L, VECINO, "ACTIVA")));

        servicio.cambiarEstado(3L, ADMIN, true, "ATENDIDA");

        verify(repo).actualizarEstado(3L, "ATENDIDA", ADMIN, AHORA);
    }

    @Test
    void vecinoNoDebePoderMarcarAtendida() {
        when(repo.buscarPorId(3L)).thenReturn(Optional.of(alerta(3L, VECINO, "ACTIVA")));

        assertThatThrownBy(() -> servicio.cambiarEstado(3L, VECINO, false, "ATENDIDA"))
                .isInstanceOf(AccesoDenegadoException.class);
        verify(repo, never()).actualizarEstado(anyLong(), anyString(), any(), any());
    }

    @Test
    void vecinoDebePoderCancelarSuPropiaAlerta() {
        when(repo.buscarPorId(3L)).thenReturn(Optional.of(alerta(3L, VECINO, "ACTIVA")));

        servicio.cambiarEstado(3L, VECINO, false, "CANCELADA");

        verify(repo).actualizarEstado(eq(3L), eq("CANCELADA"), isNull(), isNull());
    }

    @Test
    void noDebePermitirCambiarUnaAlertaQueYaNoEstaActiva() {
        when(repo.buscarPorId(3L)).thenReturn(Optional.of(alerta(3L, VECINO, "ATENDIDA")));

        assertThatThrownBy(() -> servicio.cambiarEstado(3L, ADMIN, true, "CANCELADA"))
                .isInstanceOf(EstadoInvalidoException.class);
    }

    @Test
    void estadoDesconocidoDebeRechazarse() {
        when(repo.buscarPorId(3L)).thenReturn(Optional.of(alerta(3L, VECINO, "ACTIVA")));

        assertThatThrownBy(() -> servicio.cambiarEstado(3L, ADMIN, true, "BORRADA"))
                .isInstanceOf(ValidacionException.class);
    }

    @Test
    void vecinoDebePoderEliminarSuAlerta() {
        when(repo.buscarPorId(4L)).thenReturn(Optional.of(alerta(4L, VECINO, "ACTIVA")));

        servicio.eliminar(4L, VECINO, false);

        verify(repo).eliminar(4L);
    }

    @Test
    void vecinoNoDebePoderEliminarLaAlertaDeOtro() {
        when(repo.buscarPorId(4L)).thenReturn(Optional.of(alerta(4L, OTRO_VECINO, "ACTIVA")));

        assertThatThrownBy(() -> servicio.eliminar(4L, VECINO, false))
                .isInstanceOf(AlertaNoEncontradaException.class);
        verify(repo, never()).eliminar(anyLong());
    }
}