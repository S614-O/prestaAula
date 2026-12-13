package com.example.prestaaula.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {
    @Query("SELECT nombre FROM categorias WHERE activa = 1 ORDER BY nombre COLLATE NOCASE")
    fun observarActivas(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM categorias")
    suspend fun contarTodas(): Int

    @Query("SELECT nombre FROM categorias WHERE activa = 1 ORDER BY nombre COLLATE NOCASE")
    suspend fun obtenerNombresActivos(): List<String>

    @Query("SELECT * FROM categorias WHERE nombre = :nombre COLLATE NOCASE LIMIT 1")
    suspend fun obtenerPorNombre(nombre: String): CategoriaEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSiNoExiste(categoria: CategoriaEntity)

    @Query("UPDATE categorias SET activa = 1 WHERE nombre = :nombre COLLATE NOCASE")
    suspend fun activar(nombre: String)

    @Query("UPDATE categorias SET activa = 0 WHERE nombre = :nombre COLLATE NOCASE")
    suspend fun desactivar(nombre: String): Int
}
