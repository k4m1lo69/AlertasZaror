package cl.zaror.alertas.backend.auth;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Solo con el perfil h2: crea el esquema al arrancar y siembra un administrador inicial.
 * El telefono y la clave vienen de las variables de entorno ADMIN_TELEFONO y ADMIN_CLAVE,
 * asi que ninguna clave queda en el repositorio.
 */
@Component
@Profile("h2")
public class InicializadorH2 implements InitializingBean {

    private static final Logger LOG = LoggerFactory.getLogger(InicializadorH2.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final String telefono;
    private final String clave;
    private final String nombre;

    public InicializadorH2(
            DataSource dataSource,
            JdbcTemplate jdbc,
            PasswordEncoder encoder,
            @Value("${ADMIN_TELEFONO:}") String telefono,
            @Value("${ADMIN_CLAVE:}") String clave,
            @Value("${ADMIN_NOMBRE:Administrador}") String nombre) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.telefono = telefono;
        this.clave = clave;
        this.nombre = nombre;
    }

    @Override
    public void afterPropertiesSet() {
        new ResourceDatabasePopulator(new ClassPathResource("h2/schema.sql")).execute(dataSource);
        LOG.info("Esquema H2 listo");

        if (telefono.isBlank() || clave.isBlank()) {
            LOG.warn("No hay ADMIN_TELEFONO y ADMIN_CLAVE: no se crea el administrador inicial");
            return;
        }
        Integer existe = jdbc.queryForObject(
                "SELECT COUNT(*) FROM USUARIOS WHERE TELEFONO = ?", Integer.class, telefono);
        if (existe != null && existe > 0) {
            LOG.info("El administrador inicial ya existe");
            return;
        }
        jdbc.update(
                "INSERT INTO USUARIOS (NOMBRE, TELEFONO, DIRECCION, CLAVE_HASH, ROL, ESTADO) "
                        + "VALUES (?, ?, ?, ?, 'ADMINISTRADOR', 'APROBADO')",
                nombre, telefono, "Junta de Vecinos", encoder.encode(clave));
        LOG.info("Administrador inicial creado");
    }
}