package com.kampuspazar.app.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu"),
}

/** Kullanıcının tema tercihini (Açık / Koyu / Sistem) SharedPreferences'ta kalıcı saklar. */
class ThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("kampuspazar_prefs", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(read())
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    private fun read(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.LIGHT.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _mode.value = mode
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
    }
}

