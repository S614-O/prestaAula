package com.example.prestaaula.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Room guarda tanto equipos registrados en el colegio como equipos recibidos desde EduForal.
@Entity(tableName = "equipos", indices = [Index(value = ["apiId"], unique = true), Index(value = ["codigo"], unique = true)])
data class EquipoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val estado: String = "DISPONIBLE",
    val creadoEn: Long = System.currentTimeMillis(),
    // Identificador de EduForal; queda null para los equipos registrados localmente.
    @ColumnInfo(defaultValue = "NULL") val apiId: Int? = null,
    @ColumnInfo(defaultValue = "'LOCAL'") val origen: String = "LOCAL",
    // Se conserva la columna antigua para no perder datos de instalaciones previas.
    @ColumnInfo(defaultValue = "0") val precio: Int = 0,
    @ColumnInfo(defaultValue = "NULL") val foto: ByteArray? = null,
    // Campos del catálogo v2 de EduForal.
    @ColumnInfo(defaultValue = "NULL") val codigo: String? = null,
    @ColumnInfo(defaultValue = "NULL") val ubicacion: String? = null,
    @ColumnInfo(defaultValue = "NULL") val disponibleApi: Boolean? = null,
    @ColumnInfo(defaultValue = "NULL") val estadoApi: String? = null,
    @ColumnInfo(defaultValue = "NULL") val imagenUrl: String? = null,
    // Cuando CRA modifica un estado en PrestaAula, una sincronización no lo pisa.
    @ColumnInfo(defaultValue = "0") val gestionLocal: Boolean = false,
    // false oculta el equipo del inventario sin borrar reservas históricas que lo referencian.
    @ColumnInfo(defaultValue = "1") val visibleInventario: Boolean = true
)
