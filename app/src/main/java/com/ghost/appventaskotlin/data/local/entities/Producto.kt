package com.ghost.appventaskotlin.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class Producto(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "nombre")
    val nombre: String,

    @ColumnInfo(name = "precio")
    val precio: Double,

    @ColumnInfo(name = "cantidad_stock")
    val cantidadStock: Int,

    @ColumnInfo(name = "categoria")
    val categoria: String = "General",

    @ColumnInfo(name = "fecha_creacion")
    val fechaCreacion: String,

    @ColumnInfo(name = "activo")
    val activo: Boolean = true,

    @ColumnInfo(name = "sincronizado")
    val sincronizado: Boolean = false,


    @ColumnInfo(name = "imagen_path")
    val imagenPath: String? = null
)