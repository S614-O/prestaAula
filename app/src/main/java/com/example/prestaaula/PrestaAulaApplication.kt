package com.example.prestaaula

// Guarda objetos que necesita toda la app El repositorio se crea solo la primera vez y despues se reutiliza



import android.app.Application
import com.example.prestaaula.data.PrestaAulaRepository
import com.example.prestaaula.data.local.PrestaAulaDatabase
import com.example.prestaaula.ui.theme.ThemePreferences

// esta clase vive durante la ejecucion de la app y comparte el repositorio
class PrestaAulaApplication : Application() {
    // lazy significa que se crea cuando se necesita no antes
    val repositorio: PrestaAulaRepository by lazy {
        PrestaAulaRepository(PrestaAulaDatabase.obtener(this), this)
    }

    // Esta clase comparte las preferencias de apariencia con toda la app
    val themePreferences: ThemePreferences by lazy {
        ThemePreferences(this)
    }
}
