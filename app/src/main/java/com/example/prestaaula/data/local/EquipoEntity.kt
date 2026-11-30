package com.example.prestaaula.data.local

// Entity de Room para la tabla equipos Cada objeto representa una fila guardada en SQLite
// La idea de estos comentarios es explicar el codigo como apunte de clase


import androidx.room.Entity
import androidx.room.PrimaryKey

// Soto: tableName es el nombre de la tabla que veremos dentro de SQLite
@Entity(tableName = "equipos")
// Cada propiedad se guarda como una columna excepto las que Room ignore (aqui no hay)
data class EquipoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val estado: String = "DISPONIBLE",
    val creadoEn: Long = System.currentTimeMillis()
)
