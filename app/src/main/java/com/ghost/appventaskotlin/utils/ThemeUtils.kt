package com.ghost.appventaskotlin.utils

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

object ThemeUtils {

    private const val PREFS_NAME = "app_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    /**
     * Aplica el tema guardado a una actividad
     */
    fun applyTheme(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTheme = prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(savedTheme)
    }

    /**
     * Guarda la preferencia de tema
     */
    fun saveTheme(context: Context, mode: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply()
    }

    /**
     * Obtiene el tema actual
     */
    fun getCurrentTheme(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    /**
     * Alterna entre claro y oscuro
     */
    fun toggleTheme(context: Context): Int {
        val currentMode = getCurrentTheme(context)
        val newMode = when (currentMode) {
            AppCompatDelegate.MODE_NIGHT_NO -> AppCompatDelegate.MODE_NIGHT_YES
            AppCompatDelegate.MODE_NIGHT_YES -> AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> {
                // Alternar basado en el modo actual del sistema
                if (isNightModeActiveCompat(context)) {
                    AppCompatDelegate.MODE_NIGHT_NO
                } else {
                    AppCompatDelegate.MODE_NIGHT_YES
                }
            }
            else -> AppCompatDelegate.MODE_NIGHT_NO
        }

        saveTheme(context, newMode)
        AppCompatDelegate.setDefaultNightMode(newMode)
        return newMode
    }

    /**
     * Verifica si está activo el modo noche (compatible con API 29)
     */
    private fun isNightModeActiveCompat(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Para API 30+
            context.resources.configuration.isNightModeActive
        } else {
            // Para API 29 y anteriores
            val currentNightMode = context.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK
            currentNightMode == Configuration.UI_MODE_NIGHT_YES
        }
    }

    /**
     * Obtiene el nombre del tema actual
     */
    fun getThemeName(context: Context): String {
        return when (getCurrentTheme(context)) {
            AppCompatDelegate.MODE_NIGHT_NO -> "Claro"
            AppCompatDelegate.MODE_NIGHT_YES -> "Oscuro"
            else -> "Sistema"
        }
    }
}