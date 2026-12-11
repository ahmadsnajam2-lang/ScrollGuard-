package com.scrollguard.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: PrefsManager
    private lateinit var statusTv: TextView

    private val reqNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = PrefsManager(this)
        statusTv = findViewById(R.id.tv_status)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            reqNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        startForegroundService(Intent(this, MonitorForegroundService::class.java))
        NamazScheduler.scheduleAll(this)

        findViewById<Button>(R.id.btn_enable_accessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btn_enable_overlay).setOnClickListener {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        findViewById<Button>(R.id.btn_battery_opt).setOnClickListener {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            startActivity(intent)
        }

        findViewById<Button>(R.id.btn_test_notif).setOnClickListener {
            NamazNotificationHelper.showNamazNotification(this, "Zuhr")
        }

        findViewById<Button>(R.id.btn_scan_jainamaz).setOnClickListener {
            startActivity(Intent(this, CameraVerifyActivity::class.java).putExtra("prayer_name", "Zuhr"))
        }
    }

    override fun onResume() {
        super.onResume()
        val done = prefs.getPrayersDone().joinToString(", ").ifEmpty { "None yet" }
        statusTv.text = "Shorts: ${prefs.getShortsUsed()} / ${prefs.getShortsLimit()}\n" +
            "Videos: ${prefs.getVideosUsed()} / ${prefs.getVideosLimit()}\n" +
            "Namaz verified today: $done"
    }
}
