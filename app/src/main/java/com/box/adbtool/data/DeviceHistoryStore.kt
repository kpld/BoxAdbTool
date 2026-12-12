package com.box.adbtool.data

import android.content.Context

class DeviceHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getHistory(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, null)
        if (raw.isNullOrBlank()) {
            return listOf(DEFAULT_IP)
        }
        return raw.split(SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(DEFAULT_IP) }
    }

    fun getLastTarget(): String {
        return getHistory().firstOrNull() ?: DEFAULT_IP
    }

    fun saveTarget(target: String) {
        val cleaned = target.trim()
        if (cleaned.isEmpty()) return
        val updated = buildList {
            add(cleaned)
            getHistory().forEach { item ->
                if (item != cleaned && size < MAX_HISTORY) {
                    add(item)
                }
            }
        }
        prefs.edit().putString(KEY_HISTORY, updated.joinToString(SEPARATOR)).apply()
    }

    fun removeTarget(target: String) {
        val updated = getHistory().filter { it != target }
        prefs.edit().putString(KEY_HISTORY, updated.joinToString(SEPARATOR)).apply()
    }

    fun getLanguageCode(): String {
        return prefs.getString(KEY_LANGUAGE, "zh") ?: "zh"
    }

    fun saveLanguageCode(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
    }

    companion object {
        private const val PREFS_NAME = "box_adb_history"
        private const val KEY_HISTORY = "recent_targets"
        private const val KEY_LANGUAGE = "ui_language"
        private const val SEPARATOR = "|"
        private const val MAX_HISTORY = 10
        const val DEFAULT_IP = "192.168.0.159"
    }
}
