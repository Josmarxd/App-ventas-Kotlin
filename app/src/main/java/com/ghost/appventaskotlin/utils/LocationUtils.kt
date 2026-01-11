package com.ghost.appventaskotlin.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

object LocationUtils {

    fun tienePermisoUbicacion(context: Context): Boolean {
        val tieneFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val tieneCoarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return tieneFineLocation || tieneCoarseLocation
    }

    // Versión simplificada que simula ubicación
    fun obtenerUbicacionSimulada(): Pair<Double, Double> {
        // Coordenadas simuladas de Ciudad de México
        return Pair(19.432608, -99.133209)
    }
}