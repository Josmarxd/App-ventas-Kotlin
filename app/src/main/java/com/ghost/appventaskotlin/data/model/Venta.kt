package com.ghost.appventaskotlin.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "ventas")
data class Venta(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fecha: Date = Date(),
    val total: Double = 0.0,
    val metodoPago: String = "",
    val estado: String = "COMPLETADA",

    // 🆕 CAMPOS DE UBICACIÓN PARA EL MAPA
    val latitud: Double? = null,
    val longitud: Double? = null,
    val precisionUbicacion: Float? = null,
    val direccion: String? = null
)