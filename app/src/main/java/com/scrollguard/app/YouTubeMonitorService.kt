package com.scrollguard.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class YouTubeMonitorService : AccessibilityService() {
    private lateinit var prefs: PrefsManager
    private lateinit var overlay: OverlayController
    private var lastShortTimestamp = 0L
    private var lastVideoTitle = ""
    private var lastVideoTimestamp = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsManager(this)
        overlay = OverlayController(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        if (pkg != "com.google.android.youtube") {
            overlay.hide()
            return
        }

        val root = rootInActiveWindow ?: return
        val inShorts = hasNodeWithIdOrText(root, "reel_watch", "shorts")
        val inVideoPlayer = !inShorts && hasNodeWithIdOrText(root, "watch_player", "player_view")

        if (inShorts && prefs.isShortsLocked()) {
            kickOutOfYouTube("Daily YouTube Shorts limit reached.")
            return
        }

        if (inVideoPlayer && prefs.isVideosLocked()) {
            kickOutOfYouTube("Daily 10-video limit reached.")
            return
        }

        val now = System.currentTimeMillis()
        if (inShorts && event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            if (now - lastShortTimestamp > 1200L) {
                lastShortTimestamp = now
                val allowed = prefs.incrementShort()
                if (!allowed) {
                    kickOutOfYouTube("Daily YouTube Shorts limit reached.")
                    return
                }
            }
        } else if (inVideoPlayer && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val title = extractVideoTitle(root)
            if (title.isNotEmpty() && title != lastVideoTitle && now - lastVideoTimestamp > 3000L) {
                lastVideoTitle = title
                lastVideoTimestamp = now
                val allowed = prefs.incrementVideo()
                if (!allowed) {
                    kickOutOfYouTube("Daily 10-video limit reached.")
                    return
                }
            }
        }

        overlay.showOrUpdate(
            prefs.getShortsUsed(),
            prefs.getShortsLimit(),
            prefs.getVideosUsed(),
            prefs.getVideosLimit()
        )
    }

    private fun kickOutOfYouTube(reason: String) {
        overlay.hide()
        performGlobalAction(GLOBAL_ACTION_HOME)
        val intent = Intent(this, LockoutActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("reason", reason)
        }
        startActivity(intent)
    }

    private fun hasNodeWithIdOrText(node: AccessibilityNodeInfo?, vararg needles: String): Boolean {
        if (node == null) return false
        val id = node.viewIdResourceName?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        for (n in needles) {
            if (id.contains(n) || desc.contains(n)) return true
        }
        for (i in 0 until node.childCount) {
            if (hasNodeWithIdOrText(node.getChild(i), *needles)) return true
        }
        return false
    }

    private fun extractVideoTitle(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""
        val id = node.viewIdResourceName?.lowercase() ?: ""
        if (id.contains("title") && !node.text.isNullOrBlank()) {
            return node.text.toString()
        }
        for (i in 0 until node.childCount) {
            val found = extractVideoTitle(node.getChild(i))
            if (found.isNotEmpty()) return found
        }
        return ""
    }

    override fun onInterrupt() {
        overlay.hide()
    }
}
