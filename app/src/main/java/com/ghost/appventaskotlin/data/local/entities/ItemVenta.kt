package com.ghost.appventaskotlin.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "items_venta",
    primaryKeys = ["venta_id", "producto_id"]
)
data class ItemVenta(
    @ColumnInfo(name = "venta_id")
    val ventaId: Long,

    @ColumnInfo(name = "producto_id")
    val productoId: Long,

    @ColumnInfo(name = "cantidad")
    val cantidad: Int,

    @ColumnInfo(name = "precio_unitario")
    val precioUnitario: Double,

    @ColumnInfo(name = "subtotal")
    val subtotal: Double
)