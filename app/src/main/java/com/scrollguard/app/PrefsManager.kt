package com.scrollguard.app

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("scrollguard_prefs", Context.MODE_PRIVATE)

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun resetIfNewDay() {
        val today = todayKey()
        val savedDate = prefs.getString("date", "")
        if (savedDate != today) {
            prefs.edit()
                .putString("date", today)
                .putInt("shorts_used", 0)
                .putInt("videos_used", 0)
                .putInt("bonus_scrolls", 0)
                .putStringSet("prayers_done", emptySet())
                .apply()
        }
    }

    fun getShortsUsed(): Int {
        resetIfNewDay()
        return prefs.getInt("shorts_used", 0)
    }

    fun getShortsLimit(): Int {
        resetIfNewDay()
        return 100 + prefs.getInt("bonus_scrolls", 0)
    }

    fun getVideosUsed(): Int {
        resetIfNewDay()
        return prefs.getInt("videos_used", 0)
    }

    fun getVideosLimit(): Int = 10

    fun incrementShort(): Boolean {
        resetIfNewDay()
        val next = getShortsUsed() + 1
        prefs.edit().putInt("shorts_used", next).apply()
        return next <= getShortsLimit()
    }

    fun incrementVideo(): Boolean {
        resetIfNewDay()
        val next = getVideosUsed() + 1
        prefs.edit().putInt("videos_used", next).apply()
        return next <= getVideosLimit()
    }

    fun isShortsLocked(): Boolean = getShortsUsed() >= getShortsLimit()

    fun isVideosLocked(): Boolean = getVideosUsed() >= getVideosLimit()

    fun awardNamazBonus(prayerName: String, bonus: Int = 25): Boolean {
        resetIfNewDay()
        val done = prefs.getStringSet("prayers_done", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (done.contains(prayerName)) return false
        done.add(prayerName)
        val currentBonus = prefs.getInt("bonus_scrolls", 0)
        prefs.edit()
            .putStringSet("prayers_done", done)
            .putInt("bonus_scrolls", currentBonus + bonus)
            .apply()
        return true
    }

    fun getPrayersDone(): Set<String> {
        resetIfNewDay()
        return prefs.getStringSet("prayers_done", emptySet()) ?: emptySet()
    }
}
