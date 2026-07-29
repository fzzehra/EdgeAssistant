package com.example.edgeassistant

import android.content.Context

object SettingsStore {
    private const val PREFS = "edge_assistant_settings"
    private const val KEY_USERNAME = "username"
    private const val KEY_DARK_MODE = "dark_mode" // "system", "light", "dark"
    private const val KEY_ACCENT = "accent_color"
    private const val KEY_HAS_SEEN_INTRO = "has_seen_intro"

    fun getUsername(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USERNAME, null)
    }

    fun setUsername(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_USERNAME, name).apply()
    }

    fun getDarkMode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DARK_MODE, "system") ?: "system"
    }

    fun setDarkMode(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_DARK_MODE, mode).apply()
    }

    fun getAccentColor(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_ACCENT, 0xFF6650A4)
    }

    fun setAccentColor(context: Context, colorValue: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_ACCENT, colorValue).apply()
    }

    fun hasSeenIntro(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HAS_SEEN_INTRO, false)
    }

    fun setHasSeenIntro(context: Context, seen: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_HAS_SEEN_INTRO, seen).apply()
    }
}