package com.example.prestaaula.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EquipoDao {
    // La vista de inventario utiliza la misma tabla para equipos locales y EduForal.
    @Query("SELECT * FROM equipos WHERE visibleInventario = 1 ORDER BY categoria COLLATE NOCASE, nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<EquipoEntity>>

    @Query("SELECT * FROM equipos WHERE origen = 'EDUFORAL' AND visibleInventario = 1 ORDER BY categoria COLLATE NOCASE, nombre COLLATE NOCASE")
    fun observarEquiposRemotos(): Flow<List<EquipoEntity>>

    @Query("SELECT * FROM equipos WHERE apiId = :apiId LIMIT 1")
    suspend fun obtenerPorApiId(apiId: Int): EquipoEntity?

    @Query("SELECT * FROM equipos WHERE codigo IS NOT NULL AND UPPER(codigo) = UPPER(:codigo) LIMIT 1")
    suspend fun obtenerPorCodigo(codigo: String): EquipoEntity?

    // Limpia únicamente restos del catálogo anterior de productos; nunca borra equipos con reservas.
    @Query("DELETE FROM equipos WHERE origen = 'EDUFORAL' AND estado = 'CATALOGO' AND NOT EXISTS (SELECT 1 FROM reservas WHERE reservas.equipoId = equipos.id)")
    suspend fun eliminarProductosAntiguosSinReservas()

    // Actualiza la fotografía remota sin borrar la fila ni modificar reservas que la referencian.
    // Si CRA ya cambió el estado desde PrestaAula, se conserva ese estado local.
    @Query("""
        UPDATE equipos SET
            nombre = :nombre,
            descripcion = :descripcion,
            categoria = :categoria,
            estado = CASE WHEN gestionLocal = 0 THEN :estado ELSE estado END,
            codigo = :codigo,
            ubicacion = :ubicacion,
            disponibleApi = :disponibleApi,
            estadoApi = :estadoApi,
            imagenUrl = :imagenUrl,
            creadoEn = :actualizadoEn
        WHERE apiId = :apiId
    """)
    suspend fun actualizarEquipoRemoto(
        apiId: Int,
        nombre: String,
        descripcion: String,
        categoria: String,
        estado: String,
        codigo: String,
        ubicacion: String?,
        disponibleApi: Boolean,
        estadoApi: String,
        imagenUrl: String?,
        actualizadoEn: Long
    )

    @Query("SELECT * FROM equipos WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Long): EquipoEntity?

    // El siguiente código CRA se calcula desde el mayor número guardado en Room.
    @Query("SELECT MAX(CAST(SUBSTR(codigo, 5) AS INTEGER)) FROM equipos WHERE codigo LIKE 'CRA-%'")
    suspend fun obtenerMayorNumeroCodigoCra(): Int?

    @Query("SELECT COUNT(*) FROM equipos WHERE visibleInventario = 1 AND categoria = :categoria COLLATE NOCASE")
    suspend fun contarPorCategoria(categoria: String): Int

    @Query("DELETE FROM equipos WHERE id = :id")
    suspend fun eliminarPorId(id: Long): Int

    // Si hay reservas históricas, ocultamos el equipo para conservar la relación y el historial.
    @Query("UPDATE equipos SET visibleInventario = 0 WHERE id = :id")
    suspend fun ocultarPorId(id: Long): Int

    @Insert
    suspend fun insertar(equipo: EquipoEntity): Long

    // Los estados modificados por el flujo de retiro/devolución quedan marcados como locales.
    @Query("UPDATE equipos SET estado = :estado, gestionLocal = 1 WHERE id = :id")
    suspend fun actualizarEstado(id: Long, estado: String)

    @Query("SELECT COUNT(*) FROM equipos WHERE visibleInventario = 1 AND estado = 'MANTENCION'")
    fun contarEnMantencion(): Flow<Int>
}
