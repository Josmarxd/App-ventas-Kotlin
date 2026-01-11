package com.ghost.appventaskotlin.data.remote.api

import retrofit2.http.*
import com.ghost.appventaskotlin.data.remote.models.*

interface VentasApiService {
    @GET("productos")
    suspend fun getProductos(): List<ApiProducto>

    @POST("productos")
    suspend fun createProducto(@Body producto: ApiProducto): ApiProducto

    @GET("ventas")
    suspend fun getVentas(): List<ApiVenta>

    @POST("ventas")
    suspend fun createVenta(@Body venta: ApiVenta): ApiVenta

    @PUT("productos/{id}")
    suspend fun updateProducto(
        @Path("id") id: String,
        @Body producto: ApiProducto
    ): ApiProducto
}