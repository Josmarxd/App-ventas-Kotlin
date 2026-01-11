package com.ghost.appventaskotlin.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class LocationService(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    companion object {
        const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    /**
     * Verifica si los permisos de ubicación están otorgados
     */
    fun verificarPermisos(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Solicita permisos de ubicación
     */
    fun solicitarPermisos(activity: Activity) {
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }

    /**
     * Obtiene la ubicación actual del dispositivo
     * 🆕 CON VERIFICACIÓN DE PERMISOS EXPLÍCITA
     */
    fun obtenerUbicacionActual(
        onSuccess: (Location) -> Unit,
        onFailure: (String) -> Unit
    ) {
        // 🆕 VERIFICACIÓN EXPLÍCITA ANTES DE USAR LA API
        if (!verificarPermisos()) {
            onFailure("Permisos de ubicación no otorgados")
            return
        }

        try {
            // 🆕 SUPPRESS WARNING PORQUE YA VERIFICAMOS ARRIBA
            @Suppress("MissingPermission")
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { location: Location? ->
                if (location != null) {
                    onSuccess(location)
                } else {
                    onFailure("No se pudo obtener la ubicación")
                }
            }.addOnFailureListener { exception ->
                onFailure(exception.message ?: "Error desconocido")
            }
        } catch (e: SecurityException) {
            onFailure("Error de permisos: ${e.message}")
        }
    }

    /**
     * Obtiene la última ubicación conocida
     * 🆕 CON VERIFICACIÓN DE PERMISOS EXPLÍCITA
     */
    fun obtenerUltimaUbicacion(
        onSuccess: (Location) -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (!verificarPermisos()) {
            onFailure("Permisos de ubicación no otorgados")
            return
        }

        try {
            @Suppress("MissingPermission")
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        onSuccess(location)
                    } else {
                        onFailure("No hay ubicación disponible")
                    }
                }
                .addOnFailureListener { exception ->
                    onFailure(exception.message ?: "Error desconocido")
                }
        } catch (e: SecurityException) {
            onFailure("Error de permisos: ${e.message}")
        }
    }

    /**
     * 🆕 NUEVO MÉTODO: Detener actualizaciones de ubicación
     * Aunque getCurrentLocation no requiere detener actualizaciones,
     * mantenemos este método por compatibilidad
     */
    fun detenerActualizacionesUbicacion() {
        // Esta es una implementación vacía porque getCurrentLocation()
        // no requiere detener actualizaciones explícitamente
        // Pero la mantenemos por compatibilidad con código existente
    }

    /**
     * 🆕 NUEVO MÉTODO: Verificar si los servicios de ubicación están disponibles
     */
    fun serviciosDisponibles(): Boolean {
        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            false
        }
    }
}