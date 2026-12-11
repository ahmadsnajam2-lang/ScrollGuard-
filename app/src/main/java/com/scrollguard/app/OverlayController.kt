package com.scrollguard.app

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class OverlayController(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: View? = null

    fun showOrUpdate(shortsUsed: Int, shortsLimit: Int, videosUsed: Int, videosLimit: Int) {
        if (!Settings.canDrawOverlays(context)) return

        if (overlayView == null) {
            overlayView = LayoutInflater.from(context).inflate(R.layout.overlay_counter, null)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = 24
                y = 120
            }
            windowManager.addView(overlayView, params)
        }

        val textView = overlayView?.findViewById<TextView>(R.id.overlay_text)
        textView?.text = "Shorts: $shortsUsed/$shortsLimit • Videos: $videosUsed/$videosLimit"
    }

    fun hide() {
        overlayView?.let {
            runCatching { windowManager.removeView(it) }
            overlayView = null
        }
    }
}
