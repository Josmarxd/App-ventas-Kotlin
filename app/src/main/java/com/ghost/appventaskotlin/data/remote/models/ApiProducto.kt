package com.ghost.appventaskotlin.data.remote.models

data class ApiProducto(
    val id: String? = null,
    val nombre: String,
    val precio: Double,
    val cantidadStock: Int,
    val categoria: String = "General",
    val fechaCreacion: String,
    val activo: Boolean = true,
    val imagenPath: String? = null
)