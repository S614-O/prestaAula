package com.example.prestaaula.recursos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

// Notificación local para demostrar el uso de un recurso nativo de Android.
object NotificacionesPrestaAula {
    private const val CANAL_ID = "prestaaula_general"
    private const val NOTIFICACION_ID = 1001

    fun mostrarPrueba(context: Context) {
        val administrador = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Avisos de PrestaAula",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos y recordatorios del sistema de préstamos"
            }
            administrador.createNotificationChannel(canal)
        }

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PrestaAula")
            .setContentText("Las notificaciones están activadas correctamente.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICACION_ID, notificacion)
        } catch (_: SecurityException) {
            // Android puede bloquear la notificación si el permiso fue revocado.
        }
    }
}
