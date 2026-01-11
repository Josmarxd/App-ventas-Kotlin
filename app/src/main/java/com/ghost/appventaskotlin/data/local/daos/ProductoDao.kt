package com.ghost.appventaskotlin.data.local.daos

import androidx.room.*
import com.ghost.appventaskotlin.data.local.entities.Producto
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {

    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY id DESC")
    fun getAllActive(): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE id = :id AND activo = 1")
    suspend fun getById(id: Long): Producto?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(producto: Producto): Long

    @Update
    suspend fun update(producto: Producto)

    @Query("UPDATE productos SET activo = 0 WHERE id = :id")
    suspend fun softDelete(id: Long)

    @Query("SELECT * FROM productos WHERE sincronizado = 0 AND activo = 1")
    suspend fun getUnsynced(): List<Producto>

    @Query("UPDATE productos SET sincronizado = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)
}