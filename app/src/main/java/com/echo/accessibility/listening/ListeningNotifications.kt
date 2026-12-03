package com.echo.accessibility.listening

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.echo.accessibility.MainActivity
import com.echo.accessibility.R
import com.echo.accessibility.audio.SoundCategory

internal class ListeningNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val openEcho = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )

    fun createChannels() {
        manager.createNotificationChannel(
            NotificationChannel(SESSION_CHANNEL, "Listening session", NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(ALERT_CHANNEL, "Sound alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            },
        )
    }

    fun session(active: Boolean): Notification {
        val stop = PendingIntent.getService(
            context,
            0,
            Intent(context, ListeningService::class.java).setAction(ListeningService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, SESSION_CHANNEL)
            .setSmallIcon(R.drawable.ic_sound_notification)
            .setContentTitle(if (active) "Echo is listening" else "Echo is starting")
            .setContentText("Tap Stop to turn off the microphone.")
            .setContentIntent(openEcho)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Stop", stop)
            .build()
    }

    fun updateSession() {
        if (hasNotificationPermission(context)) post(SESSION_ID, session(active = true))
    }

    fun deliverAlert(category: SoundCategory): Boolean {
        if (!alertsAvailable(context)) return false
        val alert = NotificationCompat.Builder(context, ALERT_CHANNEL)
            .setSmallIcon(R.drawable.ic_sound_notification)
            .setContentTitle(category.alertTitle)
            .setContentIntent(openEcho)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()

        return post(ALERT_ID, alert, category.key)
    }

    @SuppressLint("MissingPermission") // Callers check notification permission before posting.
    private fun post(id: Int, notification: Notification, tag: String? = null): Boolean = try {
        manager.notify(tag, id, notification)
        true
    } catch (_: SecurityException) {
        false
    }

    companion object {
        const val SESSION_ID = 1
        private const val ALERT_ID = 2
        private const val SESSION_CHANNEL = "listening"
        private const val ALERT_CHANNEL = "sounds"

        fun alertsAvailable(context: Context): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            return hasNotificationPermission(context) && manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(ALERT_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
        }

        private fun hasNotificationPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }
}
