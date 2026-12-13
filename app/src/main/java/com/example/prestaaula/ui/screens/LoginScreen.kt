package com.example.prestaaula.ui.screens
// Esta pantalla sirve para entrar segun el rol que se eligio en el inicio
// Los usuarios y claves son de prueba porque todavia no tenemos servidor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.prestaaula.model.Rol
import com.example.prestaaula.ui.viewmodel.LoginUiState

@Composable
fun LoginScreen(
    rol: Rol,
    uiState: LoginUiState,
    onUsuarioChange: (String) -> Unit,
    onClaveChange: (String) -> Unit,
    onIngresar: () -> Unit,
    onVolver: () -> Unit,
    onRegistrarCuenta: (String, String, String, String, (String?) -> Unit) -> Unit,
    onRecuperarClave: (String, String, String, (String?) -> Unit) -> Unit
) {
    var dialogCuenta by remember { mutableStateOf("") }
    var mensajeCuenta by remember { mutableStateOf<String?>(null) }
    var nombreRegistro by remember { mutableStateOf("") }
    var usuarioRegistro by remember { mutableStateOf("") }
    var claveRegistro by remember { mutableStateOf("") }
    var respuestaRegistro by remember { mutableStateOf("") }
    var usuarioRecuperacion by remember { mutableStateOf("") }
    var respuestaRecuperacion by remember { mutableStateOf("") }
    var claveNueva by remember { mutableStateOf("") }
    var procesandoCuenta by remember { mutableStateOf(false) }

    val usuarioDemo = when (rol) {
        Rol.DOCENTE -> "docente"
        Rol.ENCARGADO_CRA -> "cra"
        Rol.ADMINISTRACION -> "utp"
        Rol.ADMINISTRADOR -> "admin"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                TextButton(onClick = onVolver) {
                    Text("‹ Volver")
                }
            }

            Spacer(Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "PRESTAAULA  ·  ACCESO",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        rol.titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        rol.descripcion,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "Ingresa tus datos",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.usuario,
                onValueChange = onUsuarioChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !uiState.cargando,
                label = { Text("Usuario") },
                placeholder = { Text("Escribe tu usuario") },
                isError = uiState.errorUsuario != null,
                supportingText = {
                    uiState.errorUsuario?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                trailingIcon = {
                    if (uiState.errorUsuario != null) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Revisar usuario",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.clave,
                onValueChange = onClaveChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !uiState.cargando,
                label = { Text("Clave") },
                placeholder = { Text("Escribe tu clave") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = uiState.errorClave != null,
                supportingText = {
                    uiState.errorClave?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                trailingIcon = {
                    if (uiState.errorClave != null) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Revisar clave",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )

            if (uiState.mensajeError != null) {
                Spacer(Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        uiState.mensajeError,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onIngresar,
                modifier = Modifier.fillMaxWidth(),
                // Dejamos pulsar el boton aunque falte algo para mostrar el error en el campo
                enabled = !uiState.cargando
            ) {
                if (uiState.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Revisando datos...")
                } else {
                    Text("Ingresar")
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = {
                    mensajeCuenta = null
                    dialogCuenta = "registro"
                }, enabled = !procesandoCuenta) {
                    Text("Crear cuenta")
                }
                TextButton(onClick = {
                    mensajeCuenta = null
                    dialogCuenta = "recuperacion"
                }, enabled = !procesandoCuenta) {
                    Text("Recuperar clave")
                }
            }
            mensajeCuenta?.let { mensaje ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text(mensaje, modifier = Modifier.padding(12.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Dejamos visibles las credenciales para poder probar la aplicacion
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "Datos para probar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Usuario: $usuarioDemo", style = MaterialTheme.typography.bodyMedium)
                    Text("Clave: 1234", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Acceso de demostración para el proyecto",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    if (dialogCuenta == "registro") {
        AlertDialog(
            onDismissRequest = { if (!procesandoCuenta) dialogCuenta = "" },
            title = { Text("Crear cuenta local · ${rol.titulo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nombreRegistro, onValueChange = { nombreRegistro = it }, label = { Text("Nombre completo") }, singleLine = true, enabled = !procesandoCuenta)
                    OutlinedTextField(value = usuarioRegistro, onValueChange = { usuarioRegistro = it }, label = { Text("Nuevo usuario") }, singleLine = true, enabled = !procesandoCuenta)
                    OutlinedTextField(value = claveRegistro, onValueChange = { claveRegistro = it }, label = { Text("Nueva clave") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), enabled = !procesandoCuenta)
                    OutlinedTextField(value = respuestaRegistro, onValueChange = { respuestaRegistro = it }, label = { Text("Palabra de recuperación") }, singleLine = true, enabled = !procesandoCuenta)
                    Text("La cuenta se guarda en este dispositivo y queda asociada al perfil elegido.", style = MaterialTheme.typography.bodySmall)
                    mensajeCuenta?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !procesandoCuenta, onClick = {
                    procesandoCuenta = true
                    onRegistrarCuenta(nombreRegistro, usuarioRegistro, claveRegistro, respuestaRegistro) { error ->
                        procesandoCuenta = false
                        if (error == null) {
                            dialogCuenta = ""
                            nombreRegistro = ""
                            usuarioRegistro = ""
                            claveRegistro = ""
                            respuestaRegistro = ""
                            mensajeCuenta = "Cuenta creada. Ya puedes ingresar con tu nuevo usuario."
                        } else mensajeCuenta = error
                    }
                }) { Text(if (procesandoCuenta) "Guardando..." else "Crear") }
            },
            dismissButton = {
                TextButton(enabled = !procesandoCuenta, onClick = { dialogCuenta = "" }) { Text("Cancelar") }
            }
        )
    }

    if (dialogCuenta == "recuperacion") {
        AlertDialog(
            onDismissRequest = { if (!procesandoCuenta) dialogCuenta = "" },
            title = { Text("Recuperar clave · ${rol.titulo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = usuarioRecuperacion, onValueChange = { usuarioRecuperacion = it }, label = { Text("Usuario") }, singleLine = true, enabled = !procesandoCuenta)
                    OutlinedTextField(value = respuestaRecuperacion, onValueChange = { respuestaRecuperacion = it }, label = { Text("Palabra de recuperación") }, singleLine = true, enabled = !procesandoCuenta)
                    OutlinedTextField(value = claveNueva, onValueChange = { claveNueva = it }, label = { Text("Nueva clave") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), enabled = !procesandoCuenta)
                    Text("Recuperación local de demostración; no envía correos.", style = MaterialTheme.typography.bodySmall)
                    mensajeCuenta?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !procesandoCuenta, onClick = {
                    procesandoCuenta = true
                    onRecuperarClave(usuarioRecuperacion, respuestaRecuperacion, claveNueva) { error ->
                        procesandoCuenta = false
                        if (error == null) {
                            dialogCuenta = ""
                            usuarioRecuperacion = ""
                            respuestaRecuperacion = ""
                            claveNueva = ""
                            mensajeCuenta = "Clave actualizada. Ya puedes ingresar."
                        } else mensajeCuenta = error
                    }
                }) { Text(if (procesandoCuenta) "Validando..." else "Actualizar clave") }
            },
            dismissButton = {
                TextButton(enabled = !procesandoCuenta, onClick = { dialogCuenta = "" }) { Text("Cancelar") }
            }
        )
    }
}
