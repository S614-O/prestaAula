package com.example.prestaaula.ui.viewmodel

// Este ViewModel revisa los datos del acceso
// Por ahora usamos usuarios y claves de prueba dentro del codigo
// La corrutina simula una revision que tarda un poquito para mostrar el estado de carga

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.prestaaula.model.Rol
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LoginViewModel : ViewModel() {

    // El estado privado se cambia solo desde este ViewModel
    private val _uiState = MutableStateFlow(LoginUiState())

    // La pantalla puede observar el estado pero no cambiarlo directamente
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Guardamos la tarea para poder cancelarla si se sale del login
    private var validacionJob: Job? = null

    fun actualizarUsuario(valor: String) {
        _uiState.value = _uiState.value.copy(
            usuario = valor,
            mensajeError = null,
            accesoPermitido = false,
            errorUsuario = null
        )
    }

    fun actualizarClave(valor: String) {
        _uiState.value = _uiState.value.copy(
            clave = valor,
            mensajeError = null,
            accesoPermitido = false,
            errorClave = null
        )
    }

    // Limpiamos el formulario cada vez que se elige un rol nuevo
    fun limpiarFormulario() {
        validacionJob?.cancel()
        validacionJob = null
        _uiState.value = LoginUiState()
    }

    // Usamos una corrutina para simular que el sistema esta revisando los datos
    // El delay es solo de demostracion porque todavia no hay servidor de usuarios
    fun validarAcceso(rol: Rol) {
        // Evitamos iniciar dos validaciones si se toca el boton varias veces
        if (_uiState.value.cargando) return

        val datos = _uiState.value
        val usuario = datos.usuario.trim().lowercase()
        val clave = datos.clave

        // Primero mostramos un mensaje en cada campo que venga vacio
        val errorUsuario = if (usuario.isBlank()) "Escribe tu usuario" else null
        val errorClave = if (clave.isBlank()) "Escribe tu clave" else null
        if (errorUsuario != null || errorClave != null) {
            _uiState.value = datos.copy(
                cargando = false,
                accesoPermitido = false,
                mensajeError = "Completa los campos marcados para continuar",
                errorUsuario = errorUsuario,
                errorClave = errorClave
            )
            return
        }

        _uiState.value = datos.copy(
            cargando = true,
            accesoPermitido = false,
            mensajeError = null,
            errorUsuario = null,
            errorClave = null
        )

        validacionJob?.cancel()
        validacionJob = viewModelScope.launch {
            // Esperamos medio segundo para que se alcance a ver el indicador de carga
            delay(600)

            // Comparamos el rol y los datos usando if como ejercicio de clase
            val accesoPermitido: Boolean

            if (rol == Rol.DOCENTE) {
                accesoPermitido = usuario == "docente" && clave == "1234"
            } else if (rol == Rol.ENCARGADO_CRA) {
                accesoPermitido = usuario == "cra" && clave == "1234"
            } else if (rol == Rol.ADMINISTRACION) {
                accesoPermitido = usuario == "utp" && clave == "1234"
            } else {
                accesoPermitido = false
            }

            // Al terminar actualizamos el estado para que la pantalla pueda reaccionar
            _uiState.value = _uiState.value.copy(
                cargando = false,
                accesoPermitido = accesoPermitido,
                mensajeError = if (accesoPermitido) null
                else "Usuario o clave incorrectos. Revisa los campos marcados.",
                errorUsuario = if (accesoPermitido) null else "Revisa el usuario",
                errorClave = if (accesoPermitido) null else "Revisa la clave"
            )
        }
    }
}
