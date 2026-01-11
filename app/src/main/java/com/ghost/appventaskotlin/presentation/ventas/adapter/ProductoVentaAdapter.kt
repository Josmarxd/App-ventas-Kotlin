package com.ghost.appventaskotlin.presentation.ventas.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.ghost.appventaskotlin.R
import com.ghost.appventaskotlin.models.Producto

class ProductoVentaAdapter(
    private var productos: List<Producto>,
    private val onProductoSeleccionado: (Producto, Int) -> Unit
) : RecyclerView.Adapter<ProductoVentaAdapter.ProductoViewHolder>() {

    inner class ProductoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreProducto)
        val tvPrecio: TextView = itemView.findViewById(R.id.tvPrecioProducto)
        val tvStock: TextView = itemView.findViewById(R.id.tvStockProducto)
        val btnAgregar: MaterialButton = itemView.findViewById(R.id.btnAgregarVenta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_producto_venta, parent, false)
        return ProductoViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val producto = productos[position]

        holder.tvNombre.text = producto.nombre
        holder.tvPrecio.text = "Precio: ${producto.precioFormateado()}"
        holder.tvStock.text = "Stock: ${producto.cantidad}"

        holder.btnAgregar.setOnClickListener {
            onProductoSeleccionado(producto, 1)
        }
    }

    override fun getItemCount(): Int = productos.size

    fun actualizarProductos(nuevosProductos: List<Producto>) {
        productos = nuevosProductos
        notifyDataSetChanged()
    }
}