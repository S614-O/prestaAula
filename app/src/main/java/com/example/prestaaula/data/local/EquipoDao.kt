package com.example.prestaaula.data.local



import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Room lee estas anotaciones y genera el codigo que ejecuta las consultas
@Dao
interface EquipoDao {
    // Lista el inventario ordenado por categoria y nombre
    @Query("SELECT * FROM equipos ORDER BY categoria COLLATE NOCASE, nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<EquipoEntity>>

    // Busca un solo equipo por su identificador
    @Query("SELECT * FROM equipos WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Long): EquipoEntity?

    // Room crea la sentencia INSERT por nosotros
    @Insert
    suspend fun insertar(equipo: EquipoEntity): Long

    // Cambia el estado sin tener que borrar y volver a crear el equipo
    @Query("UPDATE equipos SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: Long, estado: String)

    // Cuenta cuantos equipos estan en mantencion
    @Query("SELECT COUNT(*) FROM equipos WHERE estado = 'MANTENCION'")
    fun contarEnMantencion(): Flow<Int>
}
