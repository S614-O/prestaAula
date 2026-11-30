package com.example.prestaaula.data.local

// Configuracion de Room Junta las tablas y entrega los DAO para consultar la base de datos
// La idea de estos comentarios es explicar el codigo como apunte de clase


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// En esta lista registramos todas las tablas que forman parte de la base
@Database(
    entities = [EquipoEntity::class, ReservaEntity::class],
    version = 1,
    exportSchema = false
)
// Room genera por detras la implementacion real de esta clase abstracta
abstract class PrestaAulaDatabase : RoomDatabase() {
    abstract fun equipoDao(): EquipoDao
    abstract fun reservaDao(): ReservaDao

    // Este bloque permite tener una sola instancia de la base durante el uso de la app
    companion object {
        @Volatile
        private var instancia: PrestaAulaDatabase? = null

        // synchronized evita que dos partes creen la base al mismo tiempo
        fun obtener(context: Context): PrestaAulaDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrestaAulaDatabase::class.java,
                    "prestaaula.db"
                ).build().also { instancia = it }
            }
    }
}
