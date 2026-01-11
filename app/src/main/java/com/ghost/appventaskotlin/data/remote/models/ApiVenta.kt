package com.ghost.appventaskotlin.data.remote.models

data class ApiVenta(
    val id: String? = null,
    val fechaVenta: String,
    val total: Double,
    val subtotal: Double,
    val iva: Double,
    val metodoPago: String,
    val estado: String,
    val clienteId: Long?,
    val items: List<ApiItemVenta> = emptyList()
)