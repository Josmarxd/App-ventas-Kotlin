package com.ghost.appventaskotlin.presentation.ventas

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghost.appventaskotlin.data.local.AppDatabase
import com.ghost.appventaskotlin.data.repository.ProductosRepository
import com.ghost.appventaskotlin.data.repository.VentasRepository
import com.ghost.appventaskotlin.databinding.ActivityProcesoVentaBinding
import com.ghost.appventaskotlin.presentation.viewmodels.VentaViewModel
import com.ghost.appventaskotlin.presentation.ventas.adapter.ProductoVentaAdapter
import com.ghost.appventaskotlin.ui.payments.ControlCobrosActivity
import com.ghost.appventaskotlin.utils.ThemeUtils
import kotlinx.coroutines.launch

class ProcesoVentaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProcesoVentaBinding
    private val viewModel: VentaViewModel by viewModels {
        val database = AppDatabase.getInstance(this)
        val ventaDao = database.ventaDao()
        val productoDao = database.productoDao()
        val itemVentaDao = database.itemVentaDao()

        val ventasRepository = VentasRepository(ventaDao, itemVentaDao)
        val productosRepository = ProductosRepository(productoDao)

        VentaViewModelFactory(ventasRepository, productosRepository)
    }

    private lateinit var adapter: ProductoVentaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)

        super.onCreate(savedInstanceState)
        binding = ActivityProcesoVentaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupObservers()
    }

    private fun setupUI() {
        title = "Registro de Venta"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        adapter = ProductoVentaAdapter(emptyList()) { producto, cantidad ->
            viewModel.agregarProductoVenta(producto, cantidad)
        }

        binding.rvProductosDisponibles.apply {
            adapter = this@ProcesoVentaActivity.adapter
            layoutManager = LinearLayoutManager(this@ProcesoVentaActivity)
        }

        binding.btnProcesarVenta.setOnClickListener {
            procesarVenta()
        }

        binding.btnLimpiarVenta.setOnClickListener {
            viewModel.limpiarVenta()
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.productosDisponibles.collect { productos ->
                adapter.actualizarProductos(productos)
            }
        }

        lifecycleScope.launch {
            viewModel.productosSeleccionados.collect { productos ->
                binding.tvProductosSeleccionados.text = "Productos seleccionados: ${productos.size}"
            }
        }

        lifecycleScope.launch {
            viewModel.resumenVenta.collect { resumen ->
                binding.tvSubtotal.text = "$${String.format("%.2f", resumen.subtotal)}"
                binding.tvIva.text = "$${String.format("%.2f", resumen.iva)}"
                binding.tvTotal.text = "$${String.format("%.2f", resumen.total)}"
                binding.tvCantidadProductos.text = "${resumen.cantidadProductos}"
            }
        }
    }

    private fun procesarVenta() {
        lifecycleScope.launch {
            val resumen = viewModel.resumenVenta.value

            if (resumen.total > 0) {
                navegarACobros(
                    subtotal = resumen.subtotal,
                    iva = resumen.iva,
                    total = resumen.total,
                    productosJson = viewModel.obtenerProductosComoJson()
                )

                val exito = viewModel.procesarVenta("PENDIENTE")
                if (exito) {
                    Toast.makeText(this@ProcesoVentaActivity, "Venta preparada para cobro", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@ProcesoVentaActivity, "Error al guardar venta", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this@ProcesoVentaActivity, "Agregue productos a la venta", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navegarACobros(subtotal: Double, iva: Double, total: Double, productosJson: String) {
        val intent = Intent(this, ControlCobrosActivity::class.java).apply {
            putExtra("MONTO_VENTA", subtotal)
            putExtra("IVA_VENTA", iva)
            putExtra("TOTAL_VENTA", total)
            putExtra("PRODUCTOS_JSON", productosJson)
        }
        startActivity(intent)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}

// Factory para el ViewModel
class VentaViewModelFactory(
    private val ventasRepository: VentasRepository,
    private val productosRepository: ProductosRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VentaViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VentaViewModel(ventasRepository, productosRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}