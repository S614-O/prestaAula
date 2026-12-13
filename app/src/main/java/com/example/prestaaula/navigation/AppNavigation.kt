package com.example.prestaaula.navigation

// Aqui observamos los estados y conectamos las acciones de las pantallas con sus ViewModels

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import com.example.prestaaula.ui.theme.ThemeMode
import com.example.prestaaula.ui.viewmodel.LoginViewModel
import com.example.prestaaula.ui.viewmodel.PrestaAulaViewModel

@Composable
fun AppNavigation(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    // Este ViewModel contiene los datos de equipos y reservas que usa la app
    val viewModel: PrestaAulaViewModel = viewModel(factory = PrestaAulaViewModel.Factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Este otro ViewModel revisa el acceso segun el rol elegido
    val loginViewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
    val loginUiState by loginViewModel.uiState.collectAsStateWithLifecycle()

    NavGraph(
        uiState = uiState,
        loginUiState = loginUiState,
        onActualizarUsuarioLogin = loginViewModel::actualizarUsuario,
        onActualizarClaveLogin = loginViewModel::actualizarClave,
        // Esta funcion inicia la corrutina que revisa usuario y clave
        onValidarAcceso = loginViewModel::validarAcceso,
        onRegistrarCuenta = { rol, nombre, usuario, clave, respuesta, terminar ->
            loginViewModel.registrarCuenta(rol, nombre, usuario, clave, respuesta, terminar)
        },
        onRecuperarClave = { rol, usuario, respuesta, nuevaClave, terminar ->
            loginViewModel.recuperarClave(rol, usuario, respuesta, nuevaClave, terminar)
        },
        onLimpiarLogin = loginViewModel::limpiarFormulario,
        onIniciarFormularioReserva = viewModel::iniciarFormularioReserva,
        onActualizarDocente = viewModel::actualizarDocente,
        onActualizarCurso = viewModel::actualizarCurso,
        onSeleccionarFecha = viewModel::seleccionarFecha,
        onActualizarHorario = viewModel::actualizarHorario,
        onCrearReserva = viewModel::crearReserva,
        onIniciarFormularioEquipo = viewModel::iniciarFormularioEquipo,
        onNombreEquipoChange = viewModel::actualizarNombreEquipo,
        onDescripcionEquipoChange = viewModel::actualizarDescripcionEquipo,
        onCategoriaEquipoChange = viewModel::actualizarCategoriaEquipo,
        onUbicacionEquipoChange = viewModel::actualizarUbicacionEquipo,
        onEstadoInicialEquipoChange = viewModel::actualizarEstadoInicialEquipo,
        onImagenUrlEquipoChange = viewModel::actualizarImagenUrlEquipo,
        onEstadoDevolucionChange = viewModel::actualizarEstadoDevolucion,
        onObservacionesDevolucionChange = viewModel::actualizarObservacionesDevolucion,
        onAgregarEquipo = { foto, alTerminar -> viewModel.agregarEquipo(foto, alTerminar) },
        onConfirmarRetiro = viewModel::confirmarRetiro,
        onCancelarReserva = viewModel::cancelarReserva,
        onRegistrarDevolucion = viewModel::registrarDevolucion,
        onSincronizarInventario = viewModel::sincronizarInventario,
        onEliminarEquipo = viewModel::eliminarEquipo,
        onAgregarCategoria = viewModel::agregarCategoria,
        onEliminarCategoria = viewModel::eliminarCategoria,
        onLimpiarMensajes = viewModel::limpiarMensajes,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange
    )
}
