package com.example.prestaaula.ui.viewmodel

// Este ViewModel conecta la opcion de tema con DataStore
// Tambien deja el valor listo para que Compose lo pueda observar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.prestaaula.PrestaAulaApplication
import com.example.prestaaula.ui.theme.ThemeMode
import com.example.prestaaula.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val preferencias: ThemePreferences) : ViewModel() {

    // stateIn convierte el Flow de DataStore en un estado que Compose puede leer
    val themeMode: StateFlow<ThemeMode> = preferencias.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM
    )

    // Se guarda el cambio sin bloquear la pantalla
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencias.setThemeMode(mode)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrestaAulaApplication
                SettingsViewModel(app.themePreferences)
            }
        }
    }
}
