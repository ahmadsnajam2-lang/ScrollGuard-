package com.scrollguard.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

object NamazNotificationHelper {
    private const val CHANNEL_ID = "namaz_rewards"

    fun showNamazNotification(context: Context, prayerName: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Namaz Scroll Rewards", NotificationManager.IMPORTANCE_HIGH)
        )

        val camIntent = Intent(context, CameraVerifyActivity::class.java).apply {
            putExtra("prayer_name", prayerName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val camPending = PendingIntent.getActivity(
            context,
            prayerName.hashCode(),
            camIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("Time for $prayerName Namaz")
            .setContentText("Prayed $prayerName? Tap to scan your Jai Namaz & get +25 scrolls!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(camPending)
            .addAction(android.R.drawable.ic_menu_camera, "Scan Jai Namaz (+25)", camPending)
            .build()

        nm.notify(200 + prayerName.hashCode(), notif)
    }
}
