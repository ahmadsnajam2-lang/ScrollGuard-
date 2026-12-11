package com.scrollguard.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class CameraVerifyActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var previewView: PreviewView
    private lateinit var feedbackText: TextView
    private var prayerName = "Namaz"

    private val requestCam = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_verify)
        prayerName = intent.getStringExtra("prayer_name") ?: "Namaz"
        previewView = findViewById(R.id.preview_view)
        feedbackText = findViewById(R.id.tv_scan_feedback)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            requestCam.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(executor, JaiNamazAnalyzer(
                        onFeedback = { msg -> runOnUiThread { feedbackText.text = msg } },
                        onVerified = {
                            runOnUiThread {
                                val awarded = PrefsManager(this).awardNamazBonus(prayerName, 25)
                                val toastMsg = if (awarded) {
                                    "$prayerName verified! +25 Shorts unlocked."
                                } else {
                                    "$prayerName already claimed today."
                                }
                                Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show()
                                finish()
                            }
                        }
                    ))
                }
            provider.unbindAll()
            provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
