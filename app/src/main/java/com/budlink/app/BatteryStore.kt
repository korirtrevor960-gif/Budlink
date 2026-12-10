package com.budlink.app

import android.content.Context

/** Remembers the last battery level seen for each device, so the widget can show it too. */
object BatteryStore {
    private const val MAX_AGE_MS = 30 * 60 * 1000L

    private fun prefs(c: Context) = c.getSharedPreferences("battery", Context.MODE_PRIVATE)

    fun save(c: Context, address: String, level: Int) {
        prefs(c).edit().putString(address, "$level|${System.currentTimeMillis()}").apply()
    }

    fun recent(c: Context, address: String): Int? {
        val parts = prefs(c).getString(address, null)?.split("|") ?: return null
        val level = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val at = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return if (System.currentTimeMillis() - at <= MAX_AGE_MS) level else null
    }
}
