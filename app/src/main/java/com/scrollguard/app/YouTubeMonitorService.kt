package com.scrollguard.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class YouTubeMonitorService : AccessibilityService() {
    private lateinit var prefs: PrefsManager
    private lateinit var overlay: OverlayController
    private var lastShortTimestamp = 0L
    private var lastShortSignature = ""
    private var lastVideoTitle = ""
    private var lastVideoTimestamp = 0L

    private val IGNORED_LABELS = setOf(
        "home", "shorts", "subscriptions", "you", "library",
        "subscribe", "subscribed", "remix", "share", "comments",
        "comment", "like", "dislike", "search", "create", "more"
    )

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

        val root = rootInActiveWindow
        if (root == null) {
            overlay.showOrUpdate(
                prefs.getShortsUsed(),
                prefs.getShortsLimit(),
                prefs.getVideosUsed(),
                prefs.getVideosLimit()
            )
            return
        }

        val inShorts = isInShortsPlayer(root)
        val inVideoPlayer = !inShorts && hasNodeWithIdOrDesc(
            root,
            "next_gen_watch", "watch_player", "player_view",
            "player_fragment", "time_bar", "player_control_play_pause"
        )

        if (inShorts && prefs.isShortsLocked()) {
            kickOutOfYouTube("Daily YouTube Shorts limit reached.")
            return
        }

        if (inVideoPlayer && prefs.isVideosLocked()) {
            kickOutOfYouTube("Daily 10-video limit reached.")
            return
        }

        val now = System.currentTimeMillis()
        if (inShorts) {
            val sig = extractShortsSignature(root)
            val scrolled = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
            val changedShort = sig.isNotEmpty() && sig != lastShortSignature
            if ((scrolled || changedShort) && now - lastShortTimestamp > 1000L) {
                if (sig.isNotEmpty()) lastShortSignature = sig
                lastShortTimestamp = now
                val allowed = prefs.incrementShort()
                if (!allowed) {
                    kickOutOfYouTube("Daily YouTube Shorts limit reached.")
                    return
                }
            }
        } else if (inVideoPlayer) {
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

    private fun isInShortsPlayer(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val id = node.viewIdResourceName?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase()?.trim() ?: ""
        val text = node.text?.toString()?.lowercase()?.trim() ?: ""

        if (id.contains("reel_") || id.contains("shorts_")) return true
        if ((text == "shorts" || desc == "shorts") && node.isSelected) return true
        if (desc == "remix" || text == "remix" || desc.contains("remix this")) return true

        for (i in 0 until node.childCount) {
            if (isInShortsPlayer(node.getChild(i))) return true
        }
        return false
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

    private fun hasNodeWithIdOrDesc(node: AccessibilityNodeInfo?, vararg needles: String): Boolean {
        if (node == null) return false
        val id = node.viewIdResourceName?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        for (n in needles) {
            if (id.contains(n) || desc.contains(n)) return true
        }
        for (i in 0 until node.childCount) {
            if (hasNodeWithIdOrDesc(node.getChild(i), *needles)) return true
        }
        return false
    }

    private fun extractShortsSignature(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""
        val raw = (node.text?.toString() ?: node.contentDescription?.toString() ?: "").trim()
        val lower = raw.lowercase()
        if (raw.length >= 6 && !IGNORED_LABELS.contains(lower)) {
            if (raw.startsWith("@") || raw.length >= 14) {
                return raw.take(60)
            }
        }
        for (i in 0 until node.childCount) {
            val found = extractShortsSignature(node.getChild(i))
            if (found.isNotEmpty()) return found
        }
        return ""
    }

    private fun extractVideoTitle(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""
        val id = node.viewIdResourceName?.lowercase() ?: ""
        if ((id.contains("title") || id.contains("video_title")) && !node.text.isNullOrBlank()) {
            return node.text.toString().trim()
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
