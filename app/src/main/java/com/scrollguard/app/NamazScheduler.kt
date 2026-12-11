package com.scrollguard.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object NamazScheduler {
    private val PRAYER_TIMES = listOf(
        Triple("Fajr", 5, 15),
        Triple("Zuhr", 12, 45),
        Triple("Asr", 16, 15),
        Triple("Maghrib", 18, 0),
        Triple("Isha", 19, 30)
    )

    fun scheduleAll(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        for ((name, hour, minute) in PRAYER_TIMES) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val intent = Intent(context, NamazAlarmReceiver::class.java).apply {
                putExtra("prayer_name", name)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                name.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pending
            )
        }
    }
}
