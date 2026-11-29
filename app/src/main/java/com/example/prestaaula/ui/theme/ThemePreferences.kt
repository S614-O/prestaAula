package com.example.prestaaula.ui.theme

// DataStore guarda si la app se quiere ver clara oscura o igual que el telefono
// Asi no tenemos que elegir el tema cada vez que abrimos la app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themeDataStore by preferencesDataStore(name = "presta_aula_theme")

class ThemePreferences(private val context: Context) {

    // Leemos el valor guardado y si no hay nada usamos el modo del sistema
    val themeMode: Flow<ThemeMode> = context.themeDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences())
            else throw error
        }
        .map { preferences ->
            val guardado = preferences[THEME_MODE_KEY]
            guardado?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM
        }

    // Guardamos la opcion que la persona eligio en el menu
    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.name
        }
    }

    companion object {
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    }
}
