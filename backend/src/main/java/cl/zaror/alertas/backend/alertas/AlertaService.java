package cl.zaror.alertas.backend.alertas;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import cl.zaror.alertas.backend.alertas.AlertaExcepciones.AccesoDenegadoException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.AlertaNoEncontradaException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.ClaveReutilizadaException;
import cl.zaror.alertas.backend.alertas.AlertaExcepciones.EstadoInvalidoException;
import cl.zaror.alertas.backend.auth.AuthExcepciones.ValidacionException;

/**
 * Reglas de visibilidad: el vecino ve y modifica solo sus alertas; el administrador ve todas
 * y es el único que puede marcarlas como atendidas.
 */
@Service
public class AlertaService {

    private static final String PATRON_CLAVE = "[A-Za-z0-9-]{8,64}";

    private final AlertaRepository alertas;
    private final Clock reloj;

    public AlertaService(AlertaRepository alertas, Clock reloj) {
        this.alertas = alertas;
        this.reloj = reloj;
    }

    public AlertaResponse crear(long usuarioId, AlertaRequest solicitud) {
        return crear(usuarioId, solicitud, null);
    }

    /**
     * Crea una alerta. Si llega una clave de idempotencia ya usada con los mismos datos, devuelve
     * la alerta original en lugar de crear otra; con datos distintos responde conflicto.
     */
    public AlertaResponse crear(long usuarioId, AlertaRequest solicitud, String clave) {
        Map<String, String> errores = new LinkedHashMap<>();
        agregar(errores, "tipo", ValidacionesAlerta.validarTipo(solicitud.tipo()));
        agregar(errores, "descripcion", ValidacionesAlerta.validarDescripcion(solicitud.descripcion()));
        agregar(errores, "ubicacion", ValidacionesAlerta.validarUbicacion(solicitud.ubicacion()));
        agregar(errores, "fotoUri", ValidacionesAlerta.validarFoto(solicitud.fotoUri()));
        agregar(errores, "idempotencyKey", validarClave(clave));
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        String descripcion = solicitud.descripcion().trim();
        String ubicacion = solicitud.ubicacion().trim();

        if (clave != null) {
            Optional<Alerta> previa = alertas.buscarPorClave(clave);
            if (previa.isPresent()) {
                return repetida(previa.get(), usuarioId, solicitud.tipo(), descripcion, ubicacion);
            }
        }

        long id;
        try {
            id = alertas.crear(usuarioId, solicitud.tipo(), descripcion, ubicacion, solicitud.fotoUri(), clave);
        } catch (DuplicateKeyException e) {
            // Otra solicitud con la misma clave llegó primero (la restricción UNIQUE de la base decide).
            if (clave == null) {
                throw e;
            }
            Alerta previa = alertas.buscarPorClave(clave).orElseThrow(() -> e);
            return repetida(previa, usuarioId, solicitud.tipo(), descripcion, ubicacion);
        }
        return AlertaResponse.desde(alertas.buscarPorId(id).orElseThrow(AlertaNoEncontradaException::new));
    }

    /**
     * Resultado de una solicitud repetida. No se compara la foto: puede cambiar después de crear
     * la alerta, cuando se sube la imagen.
     */
    private static AlertaResponse repetida(Alerta existente, long usuarioId, String tipo, String descripcion,
            String ubicacion) {
        boolean mismosDatos = existente.usuarioId() == usuarioId
                && existente.tipo().equals(tipo)
                && existente.descripcion().equals(descripcion)
                && existente.ubicacion().equals(ubicacion);
        if (!mismosDatos) {
            throw new ClaveReutilizadaException();
        }
        return AlertaResponse.desde(existente);
    }

    private static String validarClave(String clave) {
        if (clave == null) {
            return null;
        }
        if (!clave.matches(PATRON_CLAVE)) {
            return "La clave debe tener entre 8 y 64 caracteres (letras, números y guiones)";
        }
        return null;
    }

    public List<AlertaResponse> listar(long usuarioId, boolean esAdministrador) {
        List<Alerta> lista = esAdministrador ? alertas.listarTodas() : alertas.listarDeUsuario(usuarioId);
        return lista.stream().map(AlertaResponse::desde).toList();
    }

    public AlertaResponse obtener(long id, long usuarioId, boolean esAdministrador) {
        return AlertaResponse.desde(cargarConAcceso(id, usuarioId, esAdministrador));
    }

    public AlertaResponse cambiarEstado(long id, long usuarioId, boolean esAdministrador, String nuevoEstado) {
        Alerta alerta = cargarConAcceso(id, usuarioId, esAdministrador);
        if (!Alerta.ESTADO_ATENDIDA.equals(nuevoEstado) && !Alerta.ESTADO_CANCELADA.equals(nuevoEstado)) {
            throw new ValidacionException(Map.of("estado", "El estado debe ser ATENDIDA o CANCELADA"));
        }
        if (!Alerta.ESTADO_ACTIVA.equals(alerta.estado())) {
            throw new EstadoInvalidoException("Solo se puede cambiar una alerta que está ACTIVA");
        }
        if (Alerta.ESTADO_ATENDIDA.equals(nuevoEstado)) {
            if (!esAdministrador) {
                throw new AccesoDenegadoException("Solo un administrador puede marcar una alerta como atendida");
            }
            alertas.actualizarEstado(id, nuevoEstado, usuarioId, reloj.instant());
        } else {
            alertas.actualizarEstado(id, nuevoEstado, null, null);
        }
        return AlertaResponse.desde(alertas.buscarPorId(id).orElseThrow(AlertaNoEncontradaException::new));
    }

    public void eliminar(long id, long usuarioId, boolean esAdministrador) {
        cargarConAcceso(id, usuarioId, esAdministrador);
        alertas.eliminar(id);
    }

    /** Si la alerta es de otro vecino se responde como si no existiera, para no revelar su id. */
    private Alerta cargarConAcceso(long id, long usuarioId, boolean esAdministrador) {
        Alerta alerta = alertas.buscarPorId(id).orElseThrow(AlertaNoEncontradaException::new);
        if (!esAdministrador && alerta.usuarioId() != usuarioId) {
            throw new AlertaNoEncontradaException();
        }
        return alerta;
    }

    private static void agregar(Map<String, String> errores, String campo, String error) {
        if (error != null) {
            errores.put(campo, error);
        }
    }
}