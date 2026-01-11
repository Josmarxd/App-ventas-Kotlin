package com.ghost.appventaskotlin.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghost.appventaskotlin.data.local.entities.ItemVenta
import com.ghost.appventaskotlin.data.repository.ProductosRepository
import com.ghost.appventaskotlin.data.repository.VentasRepository
import com.ghost.appventaskotlin.models.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class ItemVentaUi(
    val producto: Producto,
    var cantidad: Int,
    val precioUnitario: Double,
    var subtotal: Double
)

data class ResumenVenta(
    val subtotal: Double = 0.0,
    val iva: Double = 0.0,
    val total: Double = 0.0,
    val cantidadProductos: Int = 0
)

class VentaViewModel(
    private val ventasRepository: VentasRepository,
    private val productosRepository: ProductosRepository
) : ViewModel() {

    private val _productosDisponibles = MutableStateFlow<List<Producto>>(emptyList())
    val productosDisponibles: StateFlow<List<Producto>> = _productosDisponibles.asStateFlow()

    private val _productosSeleccionados = MutableStateFlow<List<ItemVentaUi>>(emptyList())
    val productosSeleccionados: StateFlow<List<ItemVentaUi>> = _productosSeleccionados.asStateFlow()

    private val _resumenVenta = MutableStateFlow(ResumenVenta())
    val resumenVenta: StateFlow<ResumenVenta> = _resumenVenta.asStateFlow()

    init {
        cargarProductosDisponibles()
    }

    private fun cargarProductosDisponibles() {
        viewModelScope.launch {
            productosRepository.getAllProductos().collect { productosEntity ->
                val productosUi = productosEntity.map { entity ->
                    Producto(
                        id = entity.id,
                        nombre = entity.nombre,
                        precio = entity.precio,
                        cantidad = entity.cantidadStock
                    )
                }
                _productosDisponibles.value = productosUi
            }
        }
    }

    fun agregarProductoVenta(producto: Producto, cantidad: Int) {
        val itemsActuales = _productosSeleccionados.value.toMutableList()

        val itemExistente = itemsActuales.find { it.producto.id == producto.id }

        if (itemExistente != null) {
            itemExistente.cantidad += cantidad
            itemExistente.subtotal = itemExistente.precioUnitario * itemExistente.cantidad
        } else {
            val subtotal = producto.precio * cantidad
            val nuevoItem = ItemVentaUi(
                producto = producto,
                cantidad = cantidad,
                precioUnitario = producto.precio,
                subtotal = subtotal
            )
            itemsActuales.add(nuevoItem)
        }

        _productosSeleccionados.value = itemsActuales
        calcularResumenVenta()
    }

    fun eliminarProductoVenta(productoId: Long) {
        val itemsActuales = _productosSeleccionados.value.toMutableList()
        itemsActuales.removeAll { it.producto.id == productoId }
        _productosSeleccionados.value = itemsActuales
        calcularResumenVenta()
    }

    fun actualizarCantidadProducto(productoId: Long, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0) {
            eliminarProductoVenta(productoId)
            return
        }

        val itemsActuales = _productosSeleccionados.value.toMutableList()
        val item = itemsActuales.find { it.producto.id == productoId }

        item?.let {
            it.cantidad = nuevaCantidad
            it.subtotal = it.precioUnitario * nuevaCantidad
            _productosSeleccionados.value = itemsActuales
            calcularResumenVenta()
        }
    }

    private fun calcularResumenVenta() {
        val items = _productosSeleccionados.value
        val subtotal = items.sumOf { it.subtotal }
        val iva = subtotal * 0.16 // 16% de IVA
        val total = subtotal + iva
        val cantidadProductos = items.sumOf { it.cantidad }

        _resumenVenta.value = ResumenVenta(
            subtotal = subtotal,
            iva = iva,
            total = total,
            cantidadProductos = cantidadProductos
        )
    }

    fun limpiarVenta() {
        _productosSeleccionados.value = emptyList()
        _resumenVenta.value = ResumenVenta()
    }

    suspend fun procesarVenta(metodoPago: String): Boolean {
        return try {
            val resumen = _resumenVenta.value
            val items = _productosSeleccionados.value

            if (items.isEmpty()) {
                return false
            }

            // Guardar venta principal
            val ventaId = ventasRepository.guardarVentaConUbicacion(
                total = resumen.total,
                subtotal = resumen.subtotal,
                iva = resumen.iva,
                metodoPago = metodoPago
            )

            // Guardar items de la venta
            items.forEach { item ->
                val itemVenta = ItemVenta(
                    ventaId = ventaId,
                    productoId = item.producto.id,
                    cantidad = item.cantidad,
                    precioUnitario = item.precioUnitario,
                    subtotal = item.subtotal
                )
                ventasRepository.insertItemVenta(itemVenta)
            }

            // Sincronizar si es necesario
            ventasRepository.syncVentas()

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Método para obtener productos como JSON (para pasar al ControlCobros)
    fun obtenerProductosComoJson(): String {
        val items = _productosSeleccionados.value
        if (items.isEmpty()) return "[]"

        val jsonArray = items.joinToString(
            separator = ",",
            prefix = "[",
            postfix = "]"
        ) { item ->
            """
            {
                "nombre": "${item.producto.nombre}",
                "precio": ${item.producto.precio},
                "cantidad": ${item.cantidad},
                "subtotal": ${item.subtotal}
            }
            """.trimIndent()
        }

        return jsonArray
    }
}