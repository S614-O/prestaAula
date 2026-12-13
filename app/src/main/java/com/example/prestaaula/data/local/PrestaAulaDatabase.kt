package com.example.prestaaula.data.local

// Configuracion de Room Junta las tablas y entrega los DAO para consultar la base de datos
// La idea de estos comentarios es explicar el codigo como apunte de clase


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// En esta lista registramos todas las tablas que forman parte de la base
@Database(
    entities = [EquipoEntity::class, ReservaEntity::class, CategoriaEntity::class],
    version = 8,
    exportSchema = false
)
// Room genera por detras la implementacion real de esta clase abstracta
abstract class PrestaAulaDatabase : RoomDatabase() {
    abstract fun equipoDao(): EquipoDao
    abstract fun reservaDao(): ReservaDao
    abstract fun categoriaDao(): CategoriaDao

    // Este bloque permite tener una sola instancia de la base durante el uso de la app
    companion object {
        // Agregamos los campos de sincronización sin borrar los datos que ya tenía Room.
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE equipos ADD COLUMN apiId INTEGER DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN origen TEXT NOT NULL DEFAULT 'LOCAL'")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_equipos_apiId ON equipos(apiId)")
            }
        }

        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE equipos ADD COLUMN precio INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE equipos ADD COLUMN foto BLOB DEFAULT NULL")
            }
        }

        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE equipos ADD COLUMN codigo TEXT DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN ubicacion TEXT DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN disponibleApi INTEGER DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN estadoApi TEXT DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN imagenUrl TEXT DEFAULT NULL")
                database.execSQL("ALTER TABLE equipos ADD COLUMN gestionLocal INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRACION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // El código identifica cada dispositivo y no debe repetirse en el CRA.
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_equipos_codigo ON equipos(codigo)")
            }
        }

        private val MIGRACION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS categorias (nombre TEXT NOT NULL PRIMARY KEY, activa INTEGER NOT NULL, creadaEn INTEGER NOT NULL)"
                )
                val iniciales = listOf("Computación", "Proyección", "Tablets", "Audio", "Video", "Accesorios", "Robótica")
                iniciales.forEach { nombre ->
                    database.execSQL(
                        "INSERT OR IGNORE INTO categorias (nombre, activa, creadaEn) VALUES (?, 1, ?)",
                        arrayOf<Any?>(nombre, System.currentTimeMillis())
                    )
                }
            }
        }

        private val MIGRACION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Los equipos eliminados con historial se ocultan, no se borran físicamente.
                database.execSQL("ALTER TABLE equipos ADD COLUMN visibleInventario INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var instancia: PrestaAulaDatabase? = null

        // synchronized evita que dos partes creen la base al mismo tiempo
        fun obtener(context: Context): PrestaAulaDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrestaAulaDatabase::class.java,
                    "prestaaula.db"
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8).build().also { instancia = it }
            }
    }
}
