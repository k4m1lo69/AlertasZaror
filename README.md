# Alertas Zaror

App Android para la gestión de alarmas comunitarias de la Junta de Vecinos Población Zaror (Cerrillos), con dos microservicios Spring Boot (autenticación y alertas) y base de datos Oracle. Evaluación Final Transversal, DSY1105 Desarrollo de Aplicaciones Móviles, DUOC UC.

## Integrantes
- Camilo Andrés Contreras Silva

## Arquitectura
- **App Android** (Kotlin, Jetpack Compose) con MVVM: `data` (Room, repositorios, Retrofit), `domain` (validaciones, roles y permisos), `viewmodel` y `ui`.
- **Microservicios** (`backend/`, Spring Boot 4.1.2 y Java 17): `auth-service` (puerto 8081: registro, inicio de sesión, perfil y administración de usuarios; emite el JWT) y `alertas-service` (puerto 8082: alertas y fotos; valida el mismo JWT). Ambos usan Spring Security y JWT y comparten la base Oracle y la clave `JWT_SECRET`; `alertas-service` hace un JOIN de solo lectura con `USUARIOS` para mostrar el nombre del vecino.
- **Persistencia local** con Room (copia de las alertas y contactos) y DataStore (sesión y token).
- **API externa**: Open-Meteo para mostrar el clima en la pantalla de nueva alerta.

## Roles y permisos
| Rol | Ver alertas | Marcar atendida | Administrar usuarios | Eliminar alertas |
|---|---|---|---|---|
| Vecino | Solo las propias | No | No | No |
| Coordinador de cuadra | Todas | Sí | No | No |
| Directiva | Todas (solo lectura) | No | No | No |
| Administrador | Todas | Sí | Sí | Sí |

El rol viaja en el token JWT. Un cambio de rol se aplica la próxima vez que la persona inicia sesión.

## Funcionalidades
- Registro e inicio de sesión. Las cuentas nuevas quedan pendientes hasta que un administrador las apruebe y les asigne cuadra.
- Alertas comunitarias con formulario validado, foto opcional, ubicación y clima actual.
- Reporte de fallas del sistema de alarmas.
- Historial con cambio de estado (Activa, Atendida, Cancelada) y eliminación con confirmación.
- Contactos de confianza por usuario.
- **Mi cuenta**: editar nombre y dirección, y cambiar la contraseña.
- **Administrar vecinos**: aprobar o rechazar solicitudes, asignar cuadra, cambiar el rol y restablecer contraseñas.
- **Recuperación de contraseña** asistida: la persona pide a un administrador que la restablezca. El administrador recibe una clave temporal, se la entrega en persona y la persona la cambia desde «Mi cuenta». No hay envío por correo ni SMS.
- Validaciones por campo con mensajes de error y animaciones entre pantallas.
- Datos ficticios, solo con fines académicos.

## Recursos nativos
- Ubicación del dispositivo (GPS) para completar la dirección de la alerta.
- Selector de imágenes de la galería para adjuntar evidencia.
- Vibración del dispositivo.

## Endpoints principales (microservicios)
- auth-service (8081), `/api/auth`: registro, inicio de sesión, `GET /api/auth/yo`, `PATCH /api/auth/perfil`, `POST /api/auth/cambiar-clave`.
- auth-service (8081), `/api/admin` (solo administrador): `GET /usuarios?estado=`, `GET /cuadras`, `POST /usuarios/{id}/aprobar`, `POST /usuarios/{id}/rechazar`, `PATCH /usuarios/{id}/rol`, `POST /usuarios/{id}/restablecer-clave`.
- alertas-service (8082), `/api/alertas`: crear (con el encabezado opcional `Idempotency-Key`), listar, `PATCH /{id}/estado`, `DELETE /{id}` y `POST|GET /{id}/foto`.
- `GET /api/salud` en ambos servicios; `GET /api/salud/bd` (estado de la base de datos, solo administrador) en auth-service.

**Endpoints externos (consumidos con Retrofit):**
- Open-Meteo (clima actual): `GET https://api.open-meteo.com/v1/forecast`, con latitud, longitud y variables actuales.
- Nominatim de OpenStreetMap (dirección a partir de coordenadas): `GET https://nominatim.openstreetmap.org/reverse`, con `lat` y `lon`.

## Requisitos
Android Studio reciente (Android Gradle Plugin 9.4.1 y Gradle 9.6.0), JDK 21, Android SDK 36 y conexión a internet en la primera sincronización. El backend necesita acceso a la base Oracle con su wallet.

## Cómo ejecutar
1. Clonar: `git clone https://github.com/k4m1lo69/AlertasZaror.git`
2. **Base de datos**: ejecutar los scripts de `backend/db/` en orden numérico.
3. **Microservicios** (dos terminales de PowerShell, cada una desde la carpeta `backend`): definir en cada una `DB_ALIAS`, `DB_WALLET_DIR`, `DB_USER`, `DB_PASSWORD` y `JWT_SECRET` (la misma en ambas) y ejecutar `.\mvnw.cmd -pl auth-service spring-boot:run` en una y `.\mvnw.cmd -pl alertas-service spring-boot:run` en la otra. Comprobar con `GET http://localhost:8081/api/salud` y `GET http://localhost:8082/api/salud`.
   > Nota: en Windows, DB_WALLET_DIR debe usar barras normales (/), por ejemplo C:/Users/usuario/Downloads/Wallet_DuocUc2. Con \ el driver de Oracle falla con ORA-12261.
4. **App** (celular físico o emulador): abrir la raíz en Android Studio, esperar el Gradle Sync y conectar el celular por USB con la depuración USB activada. La app usa `http://localhost:8081/` (auth-service) y `http://localhost:8082/` (alertas-service), por lo que, con los dos servicios corriendo, se deben abrir los túneles USB con `adb reverse tcp:8081 tcp:8081` y `adb reverse tcp:8082 tcp:8082` (adb está en `%LOCALAPPDATA%\Android\Sdk\platform-tools`). Comprobar el dispositivo con `adb devices` y repetir los comandos si se reconecta el cable. Luego ejecutar la app.

## Pruebas y cobertura
- Backend: `cd backend` y luego `.\mvnw.cmd test` (corre las pruebas de los dos servicios). Las pruebas de integración con Oracle se omiten si no hay variables de base de datos.
- App: `.\gradlew.bat testDebugUnitTest`
- Reporte de cobertura de la app: `.\gradlew.bat testDebugUnitTest createDebugUnitTestCoverageReport`. El HTML queda en `app/build/reports/coverage/test/debug/index.html`. La cobertura de lógica se mide sobre ViewModel, repositorios y dominio. Las pantallas Compose y el código generado por Room no se cubren con pruebas unitarias.

## APK firmado
- Keystore de este proyecto: `app/zaror-release.jks` (alias `zaror`). Fue creado solo para este curso y no se usa para publicar; por eso su configuración va versionada.
- La configuración de firma está en `keystore.properties` (raíz del proyecto, versionado) con las claves `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Con eso `assembleRelease` firma sin pasos extra.
- Generar el APK: `.\gradlew.bat assembleRelease`. Queda en `app/build/outputs/apk/release/`.

## Solución de problemas
Si Gradle indica que no encuentra el SDK, falta el archivo `local.properties`, que es específico de cada equipo y no se versiona. Android Studio lo crea al abrir el proyecto. Si no, créalo en la raíz con `sdk.dir=C\:\\Users\\USUARIO\\AppData\\Local\\Android\\Sdk`.

## Idempotencia al crear alertas
`POST /api/alertas` acepta el encabezado `Idempotency-Key`. La app genera una clave por alerta y la reutiliza en los reintentos; el servidor la guarda en `ALERTAS.CLAVE_IDEMPOTENCIA`, que tiene restricción `UNIQUE`. Repetir la solicitud con la misma clave y los mismos datos devuelve la alerta ya creada; con datos distintos responde 409. La migración está en `backend/db/04_idempotencia.sql` (antes crea un respaldo de la tabla): una base ya instalada debe ejecutarla antes de iniciar el backend.

## Respaldo y restauración de la base de datos (Oracle)
Los usuarios, alertas y contactos solo viven en Oracle: Git guarda el código, no los datos.

Antes de cambiar el esquema (por ejemplo `04_idempotencia.sql`) se copia la tabla afectada:

```sql
CREATE TABLE ALERTAS_RESPALDO_PREVIO AS SELECT * FROM ALERTAS;
```

Para comprobar que una copia se puede restaurar, se vuelca en una tabla vacía y se compara con el original sin reemplazar nada:

```sql
CREATE TABLE TABLA_RESTAURADA AS SELECT * FROM TABLA_ORIGINAL WHERE 1 = 0;
INSERT INTO TABLA_RESTAURADA SELECT * FROM TABLA_RESPALDO;
SELECT COUNT(*) FROM (SELECT * FROM TABLA_ORIGINAL MINUS SELECT * FROM TABLA_RESTAURADA);
```

Si la última consulta devuelve 0, la copia es fiel. Prueba realizada el 7 de diciembre de 2026 con `USUARIOS` (4 filas): la copia y la restauración quedaron con 4 filas y 0 diferencias.

Limitaciones: estas copias están en la misma base, así que no cubren la pérdida de la base completa (regla 3-2-1). Para eso falta exportar las tablas (Data Pump o la exportación de SQL Developer) a un archivo guardado fuera del servidor y revisar los respaldos automáticos de la base en la consola de Oracle Cloud. Ninguna de las dos cosas está configurada ni probada todavía en este proyecto.

## Seguimiento del trabajo
Planificación y seguimiento con GitHub (no se usó Trello): historial de commits, ramas por funcionalidad y Pull Requests, visibles en https://github.com/k4m1lo69/AlertasZaror/pulls y en la pestaña Commits.

## Evidencia de trabajo individual
El proyecto se inició en equipo y la Evaluación Final Transversal se entrega de forma individual. Los compañeros de la etapa inicial (Diego Alejandro González, Emanuel Orellana, Mika y revargasg) ya no participan del proyecto. La autoría por persona se comprueba con:

```
git shortlog -sn HEAD
```

El archivo `.mailmap` unifica las dos identidades de Git de Camilo Andrés Contreras Silva (`K4m1lo69` y `Camilo Contreras`) en una sola.

## Despliegue y base de datos de esta entrega

### Base de datos: H2 (Oracle queda fuera de esta entrega)

El proyecto está configurado por defecto para Oracle Autonomous Database. Para esta entrega
Oracle quedó fuera porque el crédito de la cuenta se agotó, y la persistencia no forma parte
de lo evaluado. Por eso se agregó un perfil `h2`:

- Base de datos en archivo, compartida por `auth-service` y `alertas-service`.
- Se crea sola al iniciar y siembra las cuadras y un usuario administrador.
- La configuración de Oracle no se eliminó: se usa al arrancar sin el perfil `h2`.

Variables de entorno (perfil `h2`):

| Variable | Descripción |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `h2` |
| `JWT_SECRET` | Clave de firma de los tokens, compartida por ambos servicios |
| `H2_DIR` | Carpeta donde se guarda el archivo de la base |
| `ADMIN_TELEFONO` | Teléfono del administrador inicial |
| `ADMIN_CLAVE` | Clave del administrador inicial |

### Arquitectura desplegada

| Servicio | Puerto | Salud |
|---|---|---|
| `auth-service` | 8081 | `http://52.70.12.24:8081/api/salud` |
| `alertas-service` | 8082 | `http://52.70.12.24:8082/api/salud` |

Ambos corren en una instancia EC2 (`alertas-zaror`, t3.small, Amazon Linux 2023) en
us-east-1 (Virginia), con Elastic IP fija `52.70.12.24`. Los servicios se ejecutan con
`systemd`, arrancan solos y se reinician si fallan.

### Cómo desplegar

1. Compilar: `cd backend && ./mvnw clean package`
2. Copiar los `.jar` a la instancia:
   `scp -i alertas-key.pem <servicio>/target/*.jar ec2-user@52.70.12.24:~/`
3. En la instancia, crear un archivo de entorno protegido (`chmod 600`) con las variables
   de la tabla anterior.
4. Crear una unidad `systemd` por servicio que use ese archivo (`EnvironmentFile=`) y
   `Restart=on-failure`, luego `sudo systemctl enable --now <servicio>`.
5. Verificar los endpoints de salud.

Requisitos de la instancia: Java 21 y 1 GB de swap. El grupo de seguridad `alertas-sg`
permite SSH solo desde la IP del desarrollador y abre los puertos 8081 y 8082.

### Nota de seguridad

La app Android se comunica con el backend por **HTTP sin cifrar** hacia una IP pública.
Es aceptable para un proyecto académico, pero en producción se debería usar HTTPS con un
dominio y certificado, y restringir el acceso a los puertos. Por eso el manifest de la app habilita tráfico HTTP (`usesCleartextTraffic`), sin restringirlo a un host; en producción se limitaría con un `network_security_config`.

### Limitaciones conocidas

- La base H2 es un archivo local de la instancia: si la instancia se elimina, se pierden
  los datos.
- El Learner Lab detiene los recursos al terminar la sesión; hay que verificar que la
  instancia y los servicios vuelvan a levantar.