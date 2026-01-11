package com.ghost.appventaskotlin.data.repository

import com.ghost.appventaskotlin.data.local.daos.ProductoDao
import com.ghost.appventaskotlin.data.local.entities.Producto
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ProductosRepository @Inject constructor(
    private val productoDao: ProductoDao
) {

    fun getAllProductos(): Flow<List<Producto>> {
        return productoDao.getAllActive()
    }

    suspend fun getProductoById(id: Long): Producto? {
        return productoDao.getById(id)
    }

    suspend fun insertProducto(producto: Producto): Long {
        return productoDao.insert(producto)
    }

    suspend fun updateProducto(producto: Producto) {
        productoDao.update(producto)
    }

    suspend fun deleteProducto(id: Long) {
        productoDao.softDelete(id)
    }

    suspend fun softDeleteProducto(id: Long) {
        productoDao.softDelete(id)
    }

    suspend fun getProductosNoSincronizados(): List<Producto> {
        return productoDao.getUnsynced()
    }

    suspend fun marcarProductoComoEnviado(id: Long) {
        productoDao.markAsSynced(id)
    }
}