package com.scrollguard.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NamazAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prayer = intent?.getStringExtra("prayer_name") ?: "Namaz"
        NamazNotificationHelper.showNamazNotification(context, prayer)
    }
}
