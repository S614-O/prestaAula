package com.example.prestaaula.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.prestaaula.model.Rol
import kotlinx.coroutines.flow.first
import java.security.MessageDigest

// Guarda cuentas de demostración por perfil usando DataStore.
// No sustituye un servicio de autenticación real ni debe usarse para producción.
private val Context.cuentasDataStore by preferencesDataStore(name = "presta_aula_cuentas")

class CuentaLocalRepository(private val context: Context) {

    suspend fun obtenerClave(rol: Rol, usuario: String): String? {
        val preferencias = context.cuentasDataStore.data.first()
        return preferencias[claveKey(rol, usuario)]
    }

    suspend fun obtenerNombre(rol: Rol, usuario: String): String? {
        val preferencias = context.cuentasDataStore.data.first()
        return preferencias[nombreKey(rol, usuario)]
    }

    suspend fun registrarCuenta(
        rol: Rol,
        nombre: String,
        usuario: String,
        clave: String,
        respuestaRecuperacion: String
    ): Boolean {
        var creada = false
        context.cuentasDataStore.edit { preferencias ->
            val claveKey = claveKey(rol, usuario)
            if (preferencias[claveKey] == null) {
                preferencias[nombreKey(rol, usuario)] = nombre.trim()
                preferencias[claveKey] = hash(clave)
                preferencias[recuperacionKey(rol, usuario)] = hash(respuestaRecuperacion.trim().lowercase())
                creada = true
            }
        }
        return creada
    }

    suspend fun recuperarClave(
        rol: Rol,
        usuario: String,
        respuestaRecuperacion: String,
        nuevaClave: String
    ): Boolean {
        var recuperada = false
        context.cuentasDataStore.edit { preferencias ->
            val respuestaGuardada = preferencias[recuperacionKey(rol, usuario)]
            if (respuestaGuardada != null && respuestaGuardada == hash(respuestaRecuperacion.trim().lowercase())) {
                preferencias[claveKey(rol, usuario)] = hash(nuevaClave)
                recuperada = true
            }
        }
        return recuperada
    }

    fun claveCoincide(claveIngresada: String, claveGuardada: String): Boolean =
        hash(claveIngresada) == claveGuardada

    private fun claveKey(rol: Rol, usuario: String) =
        stringPreferencesKey("clave_${rol.name}_${usuario.trim().lowercase()}")

    private fun nombreKey(rol: Rol, usuario: String) =
        stringPreferencesKey("nombre_${rol.name}_${usuario.trim().lowercase()}")

    private fun recuperacionKey(rol: Rol, usuario: String) =
        stringPreferencesKey("recuperacion_${rol.name}_${usuario.trim().lowercase()}")

    private fun hash(valor: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(valor.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { byte -> "%02x".format(byte) }
    }
}
