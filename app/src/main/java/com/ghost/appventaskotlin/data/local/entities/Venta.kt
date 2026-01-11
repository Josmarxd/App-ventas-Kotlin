package com.ghost.appventaskotlin.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ventas")
data class Venta(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "fecha_venta")
    val fechaVenta: String,

    @ColumnInfo(name = "total")
    val total: Double,

    @ColumnInfo(name = "subtotal")
    val subtotal: Double,

    @ColumnInfo(name = "iva")
    val iva: Double,

    @ColumnInfo(name = "metodo_pago")
    val metodoPago: String,

    @ColumnInfo(name = "estado")
    val estado: String,

    @ColumnInfo(name = "cliente_id")
    val clienteId: Long?,

    @ColumnInfo(name = "sincronizado")
    val sincronizado: Boolean = false,

    @ColumnInfo(name = "fecha_sincronizacion")
    val fechaSincronizacion: String?,

    // 🆕 ESTOS CAMPOS DEBEN ESTAR PRESENTES:
    @ColumnInfo(name = "latitud")
    val latitud: Double? = null,

    @ColumnInfo(name = "longitud")
    val longitud: Double? = null,

    @ColumnInfo(name = "precision_ubicacion")
    val precisionUbicacion: Float? = null,

    @ColumnInfo(name = "direccion")
    val direccion: String? = null
)