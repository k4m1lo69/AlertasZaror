# Microservicios de Alertas Zaror

El backend son dos servicios Spring Boot (Java 17, Maven) que comparten la base Oracle Autonomous (esquema en `db/`) y la clave `JWT_SECRET`:

| Servicio | Carpeta | Puerto | Responsabilidad |
|---|---|---|---|
| auth-service | `auth-service/` | 8081 | Registro, login, perfil, cambio de clave y administración de usuarios. Es el único que emite el JWT. |
| alertas-service | `alertas-service/` | 8082 | Alertas y fotografías. Solo valida el JWT; no emite tokens. |

Decisión de diseño: los dos servicios usan la misma base de datos para no superar las pocas conexiones de la Autonomous gratuita (cada uno con un pool chico). `alertas-service` solo lee `USUARIOS` (JOIN de lectura para mostrar el nombre del vecino) y nunca la modifica.

## Variables de entorno

No se guardan en Git. Se declaran en la terminal antes de ejecutar cada servicio:

| Variable | Contenido |
|---|---|
| `DB_ALIAS` | Alias del `tnsnames.ora`, por ejemplo `duocuc2_high` |
| `DB_WALLET_DIR` | Carpeta del wallet, con barras normales (`C:/ruta/wallet`) |
| `DB_USER` / `DB_PASSWORD` | Usuario de la aplicación y su clave (no `ADMIN`) |
| `JWT_SECRET` | Clave para firmar y validar los tokens, mínimo 32 caracteres. Debe ser la misma en los dos servicios |

Para generar una `JWT_SECRET` en PowerShell:

```powershell
$b = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
$env:JWT_SECRET = [Convert]::ToBase64String($b)
```

## Ejecutar y probar

Cada servicio en su propia terminal, desde la carpeta `backend`:

```powershell
.\mvnw.cmd -pl auth-service spring-boot:run
.\mvnw.cmd -pl alertas-service spring-boot:run
```

Pruebas de los dos servicios:

```powershell
.\mvnw.cmd test
.\mvnw.cmd test "-Doracle.integration=true"
```

La segunda incluye las pruebas contra la base real y requiere todas las variables.

## Endpoints de auth-service (8081)

| Método y ruta | Acceso | Descripción |
|---|---|---|
| `GET /api/salud` | público | Estado del servicio |
| `GET /api/salud/bd` | administrador | Estado de la conexión a Oracle |
| `POST /api/auth/registro` | público | Crea un vecino `PENDIENTE` |
| `POST /api/auth/login` | público | Devuelve un token JWT si la cuenta está `APROBADA` |
| `GET /api/auth/yo` | token | Datos del usuario del token |
| `PATCH /api/auth/perfil` | token | Modifica nombre y dirección |
| `POST /api/auth/cambiar-clave` | token | Cambia la clave del usuario |
| `GET /api/admin/usuarios`, `GET /api/admin/cuadras` | administrador | Lista usuarios por estado y cuadras |
| `POST /api/admin/usuarios/{id}/aprobar`, `/rechazar`, `/restablecer-clave` | administrador | Gestión de cuentas |
| `PATCH /api/admin/usuarios/{id}/rol` | administrador | Cambia el rol |

## Endpoints de alertas-service (8082)

| Método y ruta | Acceso | Descripción |
|---|---|---|
| `GET /api/salud` | público | Estado del servicio |
| `POST /api/alertas` | token | Crea una alerta (encabezado `Idempotency-Key` para reintentos) |
| `GET /api/alertas`, `GET /api/alertas/{id}` | token | Lista o consulta alertas según el rol |
| `PATCH /api/alertas/{id}/estado` | token | Cambia el estado (`ATENDIDA` o `CANCELADA`) según el rol |
| `DELETE /api/alertas/{id}` | administrador | Elimina una alerta |
| `POST /api/alertas/{id}/foto`, `GET /api/alertas/{id}/foto` | token | Sube o descarga la fotografía |

Los tokens duran 2 horas. Tras 5 intentos fallidos de login, la cuenta se bloquea 5 minutos.