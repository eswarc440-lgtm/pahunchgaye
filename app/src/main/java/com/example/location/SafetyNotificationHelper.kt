package com.example.location

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SafetyNotificationHelper {
    private const val CHANNEL_ALERTS = "pahunch_alerts"
    private const val CHANNEL_STATUS = "pahunch_status"
    private const val NOTIF_ID_ESCALATION = 1001
    private const val NOTIF_ID_ARRIVAL = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.notif_channel_alerts),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "High-priority overdue check-in alerts for monitored journeys"
                enableVibration(true)
            }
            val statusChannel = NotificationChannel(
                CHANNEL_STATUS,
                context.getString(R.string.notif_channel_status),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Safe arrival confirmations and geofence updates"
            }
            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(statusChannel)
        }
    }

    private fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showOverdueEscalation(
        context: Context,
        travelerName: String,
        destination: String,
        contactEmail: String,
        vibrate: Boolean,
    ) {
        ensureChannels(context)
        if (vibrate) {
            triggerAlertVibration(context)
        }
        if (!canNotify(context)) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Overdue Check-In Alert!")
            .setContentText("$travelerName hasn't confirmed arrival at $destination. Tap to alert $contactEmail.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "ETA expired for $travelerName heading to $destination. " +
                        "Open Pahunch Gaye? to confirm safe arrival or dispatch alert to $contactEmail."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_ESCALATION, notification)
    }

    fun showSafeArrival(
        context: Context,
        destination: String,
        byGeofence: Boolean,
    ) {
        ensureChannels(context)
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_ESCALATION)
        if (!canNotify(context)) return

        val title = if (byGeofence) "Geofence Auto-Arrival Confirmed" else "Pahunch gaye!"
        val text = if (byGeofence) {
            "Entered 500 m radius of $destination. Safety alerts cancelled."
        } else {
            "Safe arrival at $destination recorded. Safety alerts cancelled."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_ARRIVAL, notification)
    }

    fun cancelEscalation(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_ESCALATION)
    }

    private fun triggerAlertVibration(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(450)
            }
        } catch (_: Exception) {
            // Safe ignore on emulators without vibrator
        }
    }
}
