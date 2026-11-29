package com.example.prestaaula.data.local

// Entity de la tabla reservas Ademas de los datos de la solicitud guarda el estado del prestamo y la devolucion
// La idea de estos comentarios es explicar el codigo como apunte de clase


import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Esta tabla tiene una relacion con equipos: cada reserva debe apuntar a un equipo existente
@Entity(
    tableName = "reservas",
    // RESTRICT evita eliminar un equipo si ya hay reservas que lo referencian
    foreignKeys = [
        ForeignKey(
            entity = EquipoEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipoId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["equipoId"]), Index(value = ["fecha", "horario"])]
)
// Estos campos se guardan en SQLite incluidos los datos del cierre de la devolucion
data class ReservaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val equipoId: Long,
    // Se conserva el nombre como referencia historica aunque cambie el inventario
    val equipoNombre: String,
    val docente: String,
    val curso: String,
    val fecha: String,
    val horario: String,
    val estado: String = "RESERVADA",
    val estadoDevolucion: String? = null,
    val observacionesDevolucion: String? = null,
    val creadaEn: Long = System.currentTimeMillis(),
    val fechaDevolucion: Long? = null
)
