package cl.zaror.alertas.data

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationInstrumentedTest {

    @Test
    fun debeMigrarDesdeVersionUnoHastaCincoConservandoLasAlertas() {
        migrarYVerificar(1)
    }

    @Test
    fun debeMigrarDesdeVersionDosHastaCincoConservandoUsuariosYAlertas() {
        migrarYVerificar(2)
    }

    @Test
    fun debeMigrarDesdeVersionTresHastaCincoConservandoUsuariosYAlertas() {
        migrarYVerificar(3)
    }

    @Test
    fun debeMigrarDesdeVersionCuatroHastaCincoConservandoTodosLosDatos() {
        migrarYVerificar(4)
    }

    private fun migrarYVerificar(versionInicial: Int) {
        // Este contexto pertenece al APK de pruebas, no al almacenamiento
        // habitual de la aplicación.
        val context = InstrumentationRegistry.getInstrumentation().context
        val nombreBase = "alertas_zaror.db"
        val archivo = context.getDatabasePath(nombreBase)
        var baseMigrada: AppDatabase? = null

        try {
            context.deleteDatabase(nombreBase)
            val directorio = requireNotNull(archivo.parentFile) {
                "No se pudo obtener el directorio de la base de datos."
            }

            if (!directorio.exists()) {
                val creado = directorio.mkdirs()
                check(creado || directorio.isDirectory) {
                    "No se pudo crear el directorio de bases de datos: ${directorio.absolutePath}"
                }
            }

            check(directorio.isDirectory) {
                "La ruta de bases de datos no es un directorio: ${directorio.absolutePath}"
            }

            crearBaseAntigua(context, nombreBase, versionInicial)

            baseMigrada = AppDatabase.obtener(context)
            val db = baseMigrada.openHelper.writableDatabase

            assertEquals(5, db.version)

            db.query(
                """
                SELECT tipo, descripcion, ubicacion, reportadaPor, usuarioId
                FROM alertas
                WHERE id = 1
                """.trimIndent()
            ).use { cursor ->
                assertTrue("La alerta original debe conservarse", cursor.moveToFirst())
                assertEquals("Emergencia", cursor.getString(0))
                assertEquals("Alerta de prueba", cursor.getString(1))
                assertEquals("Calle de prueba", cursor.getString(2))
                assertEquals("Usuario de prueba", cursor.getString(3))

                val usuarioIdEsperado = if (versionInicial >= 3) 7 else 0
                assertEquals(usuarioIdEsperado, cursor.getInt(4))
            }

            assertTrue(existeTabla(db, "usuarios"))
            assertTrue(existeTabla(db, "contactos"))

            if (versionInicial >= 2) {
                db.query(
                    """
                    SELECT nombre, telefono, direccion, claveHash, sal
                    FROM usuarios WHERE id = 7
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue("El usuario debe conservarse", cursor.moveToFirst())
                    assertEquals("Usuario de prueba", cursor.getString(0))
                    assertEquals("912345678", cursor.getString(1))
                    assertEquals("Dirección de prueba", cursor.getString(2))
                    assertEquals("hash-de-prueba", cursor.getString(3))
                    assertEquals("sal-de-prueba", cursor.getString(4))
                }
            } else {
                assertEquals(0, contarRegistros(db, "usuarios"))
            }

            if (versionInicial >= 4) {
                db.query(
                    """
                    SELECT usuarioId, nombre, telefono
                    FROM contactos WHERE id = 9
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue("El contacto debe conservarse", cursor.moveToFirst())
                    assertEquals(7, cursor.getInt(0))
                    assertEquals("Contacto de prueba", cursor.getString(1))
                    assertEquals("987654321", cursor.getString(2))
                }
            } else {
                assertEquals(0, contarRegistros(db, "contactos"))
            }

            val columnasUsuarios = obtenerColumnas(db, "usuarios")
            assertTrue(columnasUsuarios.contains("versionHash"))
            assertTrue(columnasUsuarios.contains("intentosFallidos"))
            assertTrue(columnasUsuarios.contains("bloqueadoHasta"))

            val valoresPredeterminados =
                obtenerValoresPredeterminados(db, "usuarios")

            assertEquals("1", valoresPredeterminados["versionHash"])
            assertEquals("0", valoresPredeterminados["intentosFallidos"])
            assertEquals("0", valoresPredeterminados["bloqueadoHasta"])

            assertTrue(
                tieneIndiceUnico(db, "usuarios", "index_usuarios_telefono")
            )
            assertTrue(
                tieneIndiceUnico(
                    db,
                    "contactos",
                    "index_contactos_usuarioId_telefono"
                )
            )
        } finally {
            try {
                baseMigrada?.close()
            } finally {
                try {
                    reiniciarSingleton()
                } finally {
                    context.deleteDatabase(nombreBase)
                }
            }
        }
    }

    private fun crearBaseAntigua(context: android.content.Context, nombreBase: String, version: Int) {
        val baseAntigua = context.openOrCreateDatabase(nombreBase, android.content.Context.MODE_PRIVATE, null)

        baseAntigua.use { db ->
            val columnaUsuarioId = if (version >= 3) {
                ", `usuarioId` INTEGER NOT NULL DEFAULT 0"
            } else {
                ""
            }

            db.execSQL(
                """
                CREATE TABLE `alertas` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tipo` TEXT NOT NULL,
                    `descripcion` TEXT NOT NULL,
                    `ubicacion` TEXT NOT NULL,
                    `fotoUri` TEXT,
                    `estado` TEXT NOT NULL,
                    `fechaHora` INTEGER NOT NULL,
                    `reportadaPor` TEXT NOT NULL
                    $columnaUsuarioId
                )
                """.trimIndent()
            )

            if (version >= 2) {
                db.execSQL(
                    """
                    CREATE TABLE `usuarios` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `telefono` TEXT NOT NULL,
                        `direccion` TEXT NOT NULL,
                        `claveHash` TEXT NOT NULL,
                        `sal` TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX `index_usuarios_telefono`
                    ON `usuarios` (`telefono`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO usuarios
                    (id, nombre, telefono, direccion, claveHash, sal)
                    VALUES (
                        7, 'Usuario de prueba', '912345678',
                        'Dirección de prueba', 'hash-de-prueba', 'sal-de-prueba'
                    )
                    """.trimIndent()
                )
            }

            if (version >= 4) {
                db.execSQL(
                    """
                    CREATE TABLE `contactos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `usuarioId` INTEGER NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `telefono` TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX `index_contactos_usuarioId_telefono`
                    ON `contactos` (`usuarioId`, `telefono`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO contactos
                    (id, usuarioId, nombre, telefono)
                    VALUES (9, 7, 'Contacto de prueba', '987654321')
                    """.trimIndent()
                )
            }

            val columnasAlerta = if (version >= 3) {
                """
                tipo, descripcion, ubicacion, fotoUri, estado,
                fechaHora, reportadaPor, usuarioId
                """.trimIndent().replace("\n", "")
            } else {
                """
                tipo, descripcion, ubicacion, fotoUri, estado,
                fechaHora, reportadaPor
                """.trimIndent().replace("\n", "")
            }

            val valoresAlerta = if (version >= 3) {
                """
                'Emergencia', 'Alerta de prueba', 'Calle de prueba',
                NULL, 'Activa', 1765000000000, 'Usuario de prueba', 7
                """.trimIndent().replace("\n", "")
            } else {
                """
                'Emergencia', 'Alerta de prueba', 'Calle de prueba',
                NULL, 'Activa', 1765000000000, 'Usuario de prueba'
                """.trimIndent().replace("\n", "")
            }

            db.execSQL(
                "INSERT INTO alertas ($columnasAlerta) VALUES ($valoresAlerta)"
            )

            db.version = version
        }
    }

    private fun reiniciarSingleton() {
        val campoDirecto = AppDatabase::class.java.declaredFields
            .firstOrNull { it.name == "INSTANCE" }

        if (campoDirecto != null) {
            campoDirecto.isAccessible = true
            campoDirecto.set(null, null)
            return
        }

        val campoCompanion =
            AppDatabase::class.java.getDeclaredField("Companion")
        campoCompanion.isAccessible = true

        val companion = campoCompanion.get(null)
        val campoInstancia =
            companion.javaClass.getDeclaredField("INSTANCE")

        campoInstancia.isAccessible = true
        campoInstancia.set(companion, null)
    }

    private fun existeTabla(
        db: SupportSQLiteDatabase,
        nombre: String
    ): Boolean {
        db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(nombre)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun contarRegistros(
        db: SupportSQLiteDatabase,
        tabla: String
    ): Int {
        db.query("SELECT COUNT(*) FROM `$tabla`").use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }

    private fun obtenerColumnas(
        db: SupportSQLiteDatabase,
        tabla: String
    ): Set<String> {
        val columnas = mutableSetOf<String>()

        db.query("PRAGMA table_info(`$tabla`)").use { cursor ->
            while (cursor.moveToNext()) {
                columnas.add(
                    cursor.getString(cursor.getColumnIndexOrThrow("name"))
                )
            }
        }

        return columnas
    }

    private fun obtenerValoresPredeterminados(
        db: SupportSQLiteDatabase,
        tabla: String
    ): Map<String, String?> {
        val valores = mutableMapOf<String, String?>()

        db.query("PRAGMA table_info(`$tabla`)").use { cursor ->
            while (cursor.moveToNext()) {
                val nombre =
                    cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val indice = cursor.getColumnIndexOrThrow("dflt_value")
                valores[nombre] = cursor.getString(indice)
            }
        }

        return valores
    }

    private fun tieneIndiceUnico(
        db: SupportSQLiteDatabase,
        tabla: String,
        nombreIndice: String
    ): Boolean {
        db.query("PRAGMA index_list(`$tabla`)").use { cursor ->
            while (cursor.moveToNext()) {
                val nombre =
                    cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val esUnico =
                    cursor.getInt(cursor.getColumnIndexOrThrow("unique")) == 1

                if (nombre == nombreIndice && esUnico) {
                    return true
                }
            }
        }

        return false
    }
}
