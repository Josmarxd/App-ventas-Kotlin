package com.ghost.appventaskotlin.models

/**
 * Data Class que representa un Producto en el sistema
 * @property nombre Nombre del producto
 * @property precio Precio unitario del producto
 * @property cantidad Cantidad en inventario
 * @property id Identificador único (generado automáticamente)
 */
data class Producto(
    val nombre: String,
    val precio: Double,
    val cantidad: Int,
    val id: Long = System.currentTimeMillis(),
    val imagenPath: String? = null
) {
    /**
     * Subtotal calculado automáticamente (precio * cantidad)
     */
    val subtotal: Double
        get() = precio * cantidad

    /**
     * Calcula el valor total del producto (precio * cantidad)
     * @deprecated Usar la propiedad subtotal en su lugar
     */
    fun calcularTotal(): Double {
        return subtotal
    }

    /**
     * Formatea el precio para mostrar
     */
    fun precioFormateado(): String {
        return String.format("$%.2f", precio)
    }

    /**
     * Formatea el total para mostrar
     */
    fun totalFormateado(): String {
        return String.format("$%.2f", subtotal)
    }

    /**
     * Crea una copia del producto con cantidad actualizada
     */
    fun copiarConCantidad(nuevaCantidad: Int): Producto {
        return this.copy(cantidad = nuevaCantidad)
    }
}