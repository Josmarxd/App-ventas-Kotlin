package com.ghost.appventaskotlin

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.ghost.appventaskotlin.ui.payments.ControlCobrosActivity
import com.ghost.appventaskotlin.presentation.ventas.ProcesoVentaActivity
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "app_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 🆕 APLICAR TEMA GUARDADO ANTES DE setContentView
        applySavedTheme()

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Mensaje de bienvenida
        Toast.makeText(this, "Bienvenido a App Ventas Kotlin", Toast.LENGTH_SHORT).show()

        // Conectar botones
        val btnProductos = findViewById<MaterialButton>(R.id.btnProductos)
        val btnVentas = findViewById<MaterialButton>(R.id.btnVentas)
        val btnCobros = findViewById<MaterialButton>(R.id.btnCobros)

        // Navegación a Gestión de Productos
        btnProductos.setOnClickListener {
            val intent = Intent(this, ProductosActivity::class.java)
            startActivity(intent)
        }

        // Navegación a Registro de Ventas
        btnVentas.setOnClickListener {
            val intent = Intent(this, ProcesoVentaActivity::class.java)
            startActivity(intent)
        }

        // Navegación a Cobros
        btnCobros.setOnClickListener {
            val intent = Intent(this, ControlCobrosActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_toggle_theme -> {
                toggleTheme()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun applySavedTheme() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTheme = prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(savedTheme)
    }

    private fun toggleTheme() {
        val currentMode = AppCompatDelegate.getDefaultNightMode()
        val newMode = when (currentMode) {
            AppCompatDelegate.MODE_NIGHT_NO -> AppCompatDelegate.MODE_NIGHT_YES
            AppCompatDelegate.MODE_NIGHT_YES -> AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM -> {
                // 🆕 VERSIÓN COMPATIBLE CON API 29
                if (isNightModeActiveCompat()) {
                    AppCompatDelegate.MODE_NIGHT_NO
                } else {
                    AppCompatDelegate.MODE_NIGHT_YES
                }
            }
            else -> AppCompatDelegate.MODE_NIGHT_NO
        }

        // 🆕 GUARDAR LA PREFERENCIA
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_THEME_MODE, newMode).apply()

        // 🆕 APLICAR EL TEMA NUEVO
        AppCompatDelegate.setDefaultNightMode(newMode)

        // 🆕 REINICIAR LA ACTIVIDAD PARA APLICAR CAMBIOS
        recreate()

        val modeText = when (newMode) {
            AppCompatDelegate.MODE_NIGHT_NO -> "Modo Claro"
            AppCompatDelegate.MODE_NIGHT_YES -> "Modo Oscuro"
            else -> "Modo Sistema"
        }

        Toast.makeText(this, "Cambiado a: $modeText", Toast.LENGTH_SHORT).show()
    }

    // 🆕 MÉTODO COMPATIBLE PARA VERIFICAR MODO NOCHE
    private fun isNightModeActiveCompat(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Para API 30+ usar el método moderno
            resources.configuration.isNightModeActive
        } else {
            // Para API 29 y anteriores usar el método antiguo
            val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            currentNightMode == Configuration.UI_MODE_NIGHT_YES
        }
    }

    // 🆕 MÉTODO PARA OBTENER EL TEMA ACTUAL (útil para otras actividades)
    fun getCurrentThemeMode(): Int {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }
}