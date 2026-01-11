package com.ghost.appventaskotlin.data.local.daos

import androidx.room.*
import com.ghost.appventaskotlin.data.local.entities.Venta
import kotlinx.coroutines.flow.Flow

@Dao
interface VentaDao {

    @Query("SELECT * FROM ventas ORDER BY id DESC")
    fun getAll(): Flow<List<Venta>>

    @Query("SELECT * FROM ventas WHERE id = :id")
    suspend fun getById(id: Long): Venta?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(venta: Venta): Long

    @Update
    suspend fun update(venta: Venta)

    @Query("SELECT * FROM ventas WHERE sincronizado = 0")
    suspend fun getUnsynced(): List<Venta>

    @Query("UPDATE ventas SET sincronizado = 1, fecha_sincronizacion = :fecha WHERE id = :id")
    suspend fun markAsSynced(id: Long, fecha: String)

    @Query("SELECT * FROM ventas WHERE latitud IS NOT NULL AND longitud IS NOT NULL")
    fun getVentasConUbicacion(): Flow<List<Venta>>
}