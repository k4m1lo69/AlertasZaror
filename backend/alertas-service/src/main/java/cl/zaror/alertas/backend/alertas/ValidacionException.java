package cl.zaror.alertas.backend.alertas;

import java.util.Map;

/** Datos de entrada invalidos en el servicio de alertas. */
public class ValidacionException extends RuntimeException {

    private final transient Map<String, String> errores;

    public ValidacionException(Map<String, String> errores) {
        super("Datos inv\u00e1lidos");
        this.errores = errores;
    }

    public Map<String, String> errores() {
        return errores;
    }
}