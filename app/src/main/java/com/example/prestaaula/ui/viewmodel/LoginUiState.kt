package com.example.prestaaula.ui.viewmodel

// Este estado guarda lo que se escribe en la pantalla de acceso
// Tambien avisa cuando estamos revisando los datos o si el acceso fue correcto

data class LoginUiState(
    val usuario: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val accesoPermitido: Boolean = false,
    val mensajeError: String? = null,
    // Indicadores sencillos para marcar los campos que necesitan correccion
    val errorUsuario: String? = null,
    val errorClave: String? = null,
    val nombrePerfil: String = ""
)
