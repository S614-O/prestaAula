package com.example.prestaaula.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Las categorías se administran localmente y quedan disponibles para todo el equipo CRA.
@Entity(tableName = "categorias")
data class CategoriaEntity(
    @PrimaryKey val nombre: String,
    val activa: Boolean = true,
    val creadaEn: Long = System.currentTimeMillis()
)
