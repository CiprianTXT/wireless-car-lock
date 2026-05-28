package com.cipriantxt.carlockapp.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cipriantxt.carlockapp.R

private const val CHANNEL_ID = "overheat_alerts"
private const val NOTIFICATION_ID = 1001

class NotificationHelper(private val context: Context) {

    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Overheat Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when car temperature exceeds the threshold"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showOverheatAlert(currentTemp: Float, threshold: Float) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_settings_24dp)
            .setContentTitle(context.getString(R.string.overheat_notification_title))
            .setContentText(
                context.getString(R.string.overheat_notification_desc, currentTemp, threshold)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
