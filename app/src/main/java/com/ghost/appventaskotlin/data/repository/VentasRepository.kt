package com.ghost.appventaskotlin.data.repository

import com.ghost.appventaskotlin.data.local.daos.ItemVentaDao
import com.ghost.appventaskotlin.data.local.daos.VentaDao
import com.ghost.appventaskotlin.data.local.entities.ItemVenta
import com.ghost.appventaskotlin.data.local.entities.Venta
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class VentasRepository(
    private val ventaDao: VentaDao,
    private val itemVentaDao: ItemVentaDao
) {

    fun getAllVentas(): Flow<List<Venta>> {
        return ventaDao.getAll()
    }

    fun getVentasConUbicacion(): Flow<List<Venta>> {
        return ventaDao.getVentasConUbicacion()
    }

    suspend fun getVentaById(id: Long): Venta? {
        return ventaDao.getById(id)
    }

    suspend fun insertVenta(venta: Venta): Long {
        return ventaDao.insert(venta)
    }

    suspend fun updateVenta(venta: Venta) {
        ventaDao.update(venta)
    }

    suspend fun getVentasNoSincronizadas(): List<Venta> {
        return ventaDao.getUnsynced()
    }

    suspend fun marcarComoEnviada(id: Long) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        ventaDao.markAsSynced(id, fecha)
    }

    // Método para guardar venta con ubicación
    suspend fun guardarVentaConUbicacion(
        total: Double,
        subtotal: Double,
        iva: Double,
        metodoPago: String,
        latitud: Double? = null,
        longitud: Double? = null,
        precisionUbicacion: Float? = null,
        direccion: String? = null,
        clienteId: Long? = null
    ): Long {
        val venta = Venta(
            fechaVenta = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date()),
            total = total,
            subtotal = subtotal,
            iva = iva,
            metodoPago = metodoPago,
            estado = "COMPLETADA",
            clienteId = clienteId,
            sincronizado = false,
            fechaSincronizacion = null,
            latitud = latitud,
            longitud = longitud,
            precisionUbicacion = precisionUbicacion,
            direccion = direccion
        )

        return ventaDao.insert(venta)
    }

    // ✅ CORREGIDO: Método para insertar item de venta (retorna Unit como tu DAO)
    suspend fun insertItemVenta(itemVenta: ItemVenta) {
        itemVentaDao.insert(itemVenta)
    }

    // Método para obtener items de una venta
    suspend fun getItemsPorVentaId(ventaId: Long): List<ItemVenta> {
        return itemVentaDao.getByVentaId(ventaId)
    }

    // Método para eliminar items de una venta
    suspend fun deleteItemsPorVentaId(ventaId: Long) {
        itemVentaDao.deleteByVentaId(ventaId)
    }

    // Método para sincronizar ventas
    suspend fun syncVentas(): Boolean {
        return try {
            val ventasNoSincronizadas = ventaDao.getUnsynced()
            ventasNoSincronizadas.forEach { venta ->
                marcarComoEnviada(venta.id)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}