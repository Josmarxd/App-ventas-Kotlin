package com.ghost.appventaskotlin.data.remote.models

data class ApiItemVenta(
    val productoId: Long,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double
)