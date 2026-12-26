package com.example.walk2lose.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

object AppPreferences {
    private const val PREFS_NAME = "walk2lose_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"

    private var prefs: SharedPreferences? = null

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val storedMode = sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        _themeMode.value = ThemeMode.entries.firstOrNull { it.name == storedMode } ?: ThemeMode.SYSTEM
        _onboardingCompleted.value = sp.getBoolean(KEY_ONBOARDING_DONE, false)
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs?.edit()?.putString(KEY_THEME_MODE, mode.name)?.apply()
    }

    fun setOnboardingCompleted(done: Boolean) {
        _onboardingCompleted.value = done
        prefs?.edit()?.putBoolean(KEY_ONBOARDING_DONE, done)?.apply()
    }
}
