package com.ghost.appventaskotlin.adapters

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.ghost.appventaskotlin.R
import com.ghost.appventaskotlin.models.Producto
import java.io.File

/**
 * Adapter para manejar la lista de productos en el RecyclerView
 * @param datos Lista mutable de productos
 * @param onEliminar Callback que se ejecuta al eliminar un producto
 */
class ProductoAdapter(
    private val datos: MutableList<Producto>,
    private val onEliminar: (Int) -> Unit
) : RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder>() {

    /**
     * ViewHolder que representa cada item de la lista
     */
    inner class ProductoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombre)
        val tvDetalle: TextView = itemView.findViewById(R.id.tvDetalle)
        val tvTotal: TextView = itemView.findViewById(R.id.tvTotal)
        val btnEliminar: MaterialButton = itemView.findViewById(R.id.btnEliminar)
        // 🆕 ImageView para la imagen del producto
        val ivImagen: ImageView = itemView.findViewById(R.id.ivImagen)
    }

    /**
     * Crea nuevas vistas (invocado por el layout manager)
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_producto, parent, false)
        return ProductoViewHolder(view)
    }

    /**
     * Reemplaza el contenido de una vista (invocado por el layout manager)
     */
    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val producto = datos[position]

        // Configurar los datos del producto en las vistas
        holder.tvNombre.text = producto.nombre
        holder.tvDetalle.text = "Precio: ${producto.precioFormateado()} • Cantidad: ${producto.cantidad}"
        holder.tvTotal.text = "Total: ${producto.totalFormateado()}"

        // 🆕 CONFIGURAR IMAGEN DEL PRODUCTO
        configurarImagenProducto(holder.ivImagen, producto.imagenPath)

        // Configurar el evento de eliminar
        holder.btnEliminar.setOnClickListener {
            onEliminar(holder.bindingAdapterPosition)
        }
    }

    /**
     * 🆕 Configura la imagen del producto si existe
     */
    private fun configurarImagenProducto(imageView: ImageView, imagenPath: String?) {
        if (!imagenPath.isNullOrEmpty() && File(imagenPath).exists()) {
            try {
                val bitmap = BitmapFactory.decodeFile(imagenPath)
                imageView.setImageBitmap(bitmap)
                imageView.visibility = View.VISIBLE
            } catch (e: Exception) {
                // Si hay error al cargar la imagen, ocultar ImageView
                imageView.visibility = View.GONE
                imageView.setImageResource(0) // Limpiar imagen
            }
        } else {
            // No hay imagen, ocultar ImageView
            imageView.visibility = View.GONE
            imageView.setImageResource(0) // Limpiar imagen
        }
    }

    /**
     * Retorna el tamaño del dataset (invocado por el layout manager)
     */
    override fun getItemCount(): Int {
        return datos.size
    }

    /**
     * Actualiza la lista completa de productos
     */
    fun actualizarProductos(nuevaLista: List<Producto>) {
        datos.clear()
        datos.addAll(nuevaLista)
        notifyDataSetChanged()
    }

    /**
     * Agrega un producto al inicio de la lista
     */
    fun agregarProducto(producto: Producto) {
        datos.add(0, producto)
        notifyItemInserted(0)
    }

    /**
     * Elimina un producto de la lista
     */
    fun eliminarProducto(posicion: Int) {
        datos.removeAt(posicion)
        notifyItemRemoved(posicion)
    }
}