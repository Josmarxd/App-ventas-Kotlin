package com.ghost.appventaskotlin.data.local.daos

import androidx.room.*
import com.ghost.appventaskotlin.data.local.entities.ItemVenta

@Dao
interface ItemVentaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ItemVenta)

    @Query("SELECT * FROM items_venta WHERE venta_id = :ventaId")
    suspend fun getByVentaId(ventaId: Long): List<ItemVenta>

    @Query("DELETE FROM items_venta WHERE venta_id = :ventaId")
    suspend fun deleteByVentaId(ventaId: Long)
}