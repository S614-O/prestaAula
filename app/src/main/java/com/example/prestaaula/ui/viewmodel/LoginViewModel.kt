package com.example.prestaaula.ui.viewmodel

// Este ViewModel revisa el ingreso y los formularios de cuentas locales de demostración.
// Las claves nuevas se guardan cifradas como hash en DataStore; no reemplaza un servidor real.

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.prestaaula.PrestaAulaApplication
import com.example.prestaaula.data.CuentaLocalRepository
import com.example.prestaaula.model.Rol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LoginViewModel(private val cuentas: CuentaLocalRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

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

    fun limpiarFormulario() {
        validacionJob?.cancel()
        validacionJob = null
        _uiState.value = LoginUiState()
    }

    fun validarAcceso(rol: Rol) {
        if (_uiState.value.cargando) return

        val datos = _uiState.value
        val usuario = datos.usuario.trim().lowercase()
        val clave = datos.clave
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
            delay(400)
            try {
                val claveGuardada = cuentas.obtenerClave(rol, usuario)
                val acceso = if (claveGuardada != null) {
                    cuentas.claveCoincide(clave, claveGuardada)
                } else {
                    usuario == usuarioDemo(rol) && clave == "1234"
                }
                val nombrePerfil = if (acceso) cuentas.obtenerNombre(rol, usuario) ?: usuario else ""
                _uiState.value = _uiState.value.copy(
                    cargando = false,
                    accesoPermitido = acceso,
                    mensajeError = if (acceso) null else "Usuario o clave incorrectos. Revisa los campos marcados.",
                    errorUsuario = if (acceso) null else "Revisa el usuario",
                    errorClave = if (acceso) null else "Revisa la clave",
                    nombrePerfil = nombrePerfil
                )
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    cargando = false,
                    accesoPermitido = false,
                    mensajeError = "No se pudo comprobar el acceso local. Intenta nuevamente."
                )
            }
        }
    }

    // Registro local por perfil: los datos quedan guardados en DataStore.
    fun registrarCuenta(
        rol: Rol,
        nombre: String,
        usuario: String,
        clave: String,
        respuestaRecuperacion: String,
        alTerminar: (String?) -> Unit
    ) {
        val usuarioNormalizado = usuario.trim().lowercase()
        val error = when {
            nombre.trim().length < 2 -> "Escribe tu nombre completo."
            !Regex("^[a-z0-9._-]{3,30}$").matches(usuarioNormalizado) -> "El usuario debe tener 3 a 30 caracteres: letras, números, punto, guion o guion bajo."
            usuarioNormalizado == usuarioDemo(rol) -> "Ese usuario está reservado para la cuenta de demostración."
            clave.length < 4 -> "La clave debe tener al menos 4 caracteres."
            respuestaRecuperacion.trim().length < 3 -> "Escribe una respuesta de recuperación de al menos 3 caracteres."
            else -> null
        }
        if (error != null) {
            alTerminar(error)
            return
        }

        viewModelScope.launch {
            try {
                val creada = cuentas.registrarCuenta(
                    rol, nombre.trim(), usuarioNormalizado, clave, respuestaRecuperacion
                )
                alTerminar(if (creada) null else "Ese usuario ya está registrado para este perfil.")
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                alTerminar("No se pudo guardar la cuenta local. Intenta nuevamente.")
            }
        }
    }

    // La recuperación usa la respuesta registrada al crear la cuenta.
    fun recuperarClave(
        rol: Rol,
        usuario: String,
        respuestaRecuperacion: String,
        nuevaClave: String,
        alTerminar: (String?) -> Unit
    ) {
        val usuarioNormalizado = usuario.trim().lowercase()
        val error = when {
            usuarioNormalizado.isBlank() -> "Escribe el usuario de tu cuenta."
            usuarioNormalizado == usuarioDemo(rol) -> "Las cuentas de demostración mantienen la clave 1234."
            nuevaClave.length < 4 -> "La nueva clave debe tener al menos 4 caracteres."
            respuestaRecuperacion.trim().isBlank() -> "Escribe tu respuesta de recuperación."
            else -> null
        }
        if (error != null) {
            alTerminar(error)
            return
        }

        viewModelScope.launch {
            try {
                val recuperada = cuentas.recuperarClave(
                    rol, usuarioNormalizado, respuestaRecuperacion, nuevaClave
                )
                alTerminar(if (recuperada) null else "No coincide la respuesta o la cuenta no existe.")
            } catch (cancelado: CancellationException) {
                throw cancelado
            } catch (_: Exception) {
                alTerminar("No se pudo recuperar la clave. Intenta nuevamente.")
            }
        }
    }

    private fun usuarioDemo(rol: Rol): String = when (rol) {
        Rol.DOCENTE -> "docente"
        Rol.ENCARGADO_CRA -> "cra"
        Rol.ADMINISTRACION -> "utp"
        Rol.ADMINISTRADOR -> "admin"
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrestaAulaApplication
                LoginViewModel(CuentaLocalRepository(app))
            }
        }
    }
}
