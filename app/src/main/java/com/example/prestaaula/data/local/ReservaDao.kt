package com.example.prestaaula.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface ReservaDao {
    // Primero salen las reservas mas nuevas Flow hace que la lista se mantenga observada
    @Query("SELECT * FROM reservas ORDER BY creadaEn DESC, id DESC")
    fun observarTodas(): Flow<List<ReservaEntity>>

    // Estas son las reservas que el CRA tiene que recibir de vuelta
    @Query("SELECT * FROM reservas WHERE estado = 'RETIRADA' ORDER BY creadaEn ASC")
    fun observarPendientesDevolucion(): Flow<List<ReservaEntity>>

    @Query("SELECT * FROM reservas WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Long): ReservaEntity?

    @Query("SELECT COUNT(*) FROM reservas WHERE equipoId = :equipoId")
    suspend fun contarPorEquipo(equipoId: Long): Int

    // Trae el historial completo para distinguir reservas vigentes de registros antiguos.
    @Query("SELECT * FROM reservas WHERE equipoId = :equipoId ORDER BY creadaEn DESC")
    suspend fun obtenerPorEquipo(equipoId: Long): List<ReservaEntity>

    // Revisa si ese equipo ya esta reservado en esa fecha y bloque
    @Query("SELECT EXISTS(SELECT 1 FROM reservas WHERE equipoId = :equipoId AND fecha = :fecha AND horario = :horario AND estado IN ('RESERVADA', 'RETIRADA'))")
    suspend fun existeConflicto(equipoId: Long, fecha: String, horario: String): Boolean

    // Inserta una reserva nueva en la base
    @Insert
    suspend fun insertar(reserva: ReservaEntity): Long

    // Sirve por ejemplo para cambiar de RESERVADA a RETIRADA
    @Query("UPDATE reservas SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: Long, estado: String)

    // Guarda el estado y las observaciones cuando el equipo vuelve al CRA
    @Query("UPDATE reservas SET estado = 'DEVUELTA', estadoDevolucion = :estadoDevolucion, observacionesDevolucion = :observaciones, fechaDevolucion = :fechaDevolucion WHERE id = :id")
    suspend fun registrarDevolucion(
        id: Long,
        estadoDevolucion: String,
        observaciones: String,
        fechaDevolucion: Long
    )
}
