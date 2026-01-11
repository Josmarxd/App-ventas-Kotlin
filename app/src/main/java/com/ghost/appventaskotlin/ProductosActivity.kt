package com.ghost.appventaskotlin

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghost.appventaskotlin.activities.CapturaProductoActivity
import com.ghost.appventaskotlin.adapters.ProductoAdapter
import com.ghost.appventaskotlin.data.local.AppDatabase
import com.ghost.appventaskotlin.data.repository.ProductosRepository  // 🆕 Cambia esto
import com.ghost.appventaskotlin.databinding.ActivityProductosBinding
import com.ghost.appventaskotlin.models.Producto
import com.ghost.appventaskotlin.utils.ThemeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProductosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductosBinding
    private lateinit var adapter: ProductoAdapter
    private lateinit var productosRepository: ProductosRepository  // 🆕 Cambia esto

    private val listaProductos = mutableListOf<Producto>()
    private var imagenProductoPath: String? = null
    private var currentPhotoPath: String? = null

    // Contracts para resultados de actividad
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            currentPhotoPath?.let { path ->
                imagenProductoPath = path
                mostrarImagenPreview(path)
                Toast.makeText(this, "✅ Imagen capturada exitosamente", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Error al capturar imagen", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            guardarImagenDesdeGaleria(it)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            tomarFotoConCamara()
        } else {
            mostrarExplicacionPermisos("La cámara es necesaria para tomar fotos de los productos")
        }
    }

    private val mediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            abrirGaleria()
        } else {
            mostrarExplicacionPermisos("La galería es necesaria para seleccionar imágenes de productos")
        }
    }

    // LAUNCHER PARA CAPTURA DE IMAGEN
    private val capturaImagenLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringExtra("imagenPath")?.let { path ->
                imagenProductoPath = path
                mostrarImagenPreview(path)
                Toast.makeText(this, "✅ Imagen seleccionada", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        ThemeUtils.applyTheme(this)

        super.onCreate(savedInstanceState)

        binding = ActivityProductosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 🆕 CORREGIDO: Obtener el ProductoDao en lugar de VentaDao
        val database = AppDatabase.getInstance(this)
        val productoDao = database.productoDao()  // 🆕 Esto sí existe
        productosRepository = ProductosRepository(productoDao)  // 🆕 Usar el repositorio correcto

        // Configurar UI
        title = "Gestión de Productos"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Inicializar componentes
        inicializarRecyclerView()
        configurarEventos()
        configurarValidacionEnTiempoReal()
        cargarProductosDesdeBD()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }




    private fun inicializarRecyclerView() {
        adapter = ProductoAdapter(listaProductos) { posicion ->
            mostrarDialogoEliminacion(posicion)
        }

        binding.rvProductos.apply {
            adapter = this@ProductosActivity.adapter
            layoutManager = LinearLayoutManager(this@ProductosActivity)
            setHasFixedSize(true)
        }
    }

    private fun configurarEventos() {
        binding.btnAgregar.setOnClickListener {
            agregarProducto()
        }

        // MODIFICACIÓN: Botón abre CapturaProductoActivity
        binding.btnCapturarImagen.setOnClickListener {
            val intent = Intent(this, CapturaProductoActivity::class.java)
            capturaImagenLauncher.launch(intent)
        }
    }

    private fun mostrarOpcionesImagen() {
        val options = arrayOf("Tomar Foto", "Elegir de Galería", "Cancelar")

        AlertDialog.Builder(this)
            .setTitle("Agregar Imagen del Producto")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> verificarPermisoCamara()
                    1 -> verificarPermisoGaleria()
                    // 2 es Cancelar
                }
            }
            .show()
    }

    private fun verificarPermisoCamara() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                tomarFotoConCamara()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun verificarPermisoGaleria() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        when {
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED -> {
                abrirGaleria()
            }
            else -> {
                mediaPermissionLauncher.launch(permission)
            }
        }
    }

    private fun tomarFotoConCamara() {
        try {
            // Crear archivo temporal para la foto
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(null)
            val imageFile = File.createTempFile(
                "JPEG_${timeStamp}_",
                ".jpg",
                storageDir
            )
            currentPhotoPath = imageFile.absolutePath

            // Crear URI usando FileProvider
            val photoURI = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                imageFile
            )

            takePictureLauncher.launch(photoURI)
        } catch (e: Exception) {
            Toast.makeText(this, "Error al abrir cámara: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun abrirGaleria() {
        pickImageLauncher.launch("image/*")
    }

    private fun mostrarImagenPreview(imagePath: String) {
        try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            binding.ivPreviewImagen.setImageBitmap(bitmap)
            binding.ivPreviewImagen.visibility = android.view.View.VISIBLE

            // Cambiar texto del botón
            binding.btnCapturarImagen.text = "Cambiar Imagen"
            binding.btnCapturarImagen.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_blue_light))
        } catch (e: Exception) {
            Toast.makeText(this, "Error al cargar la imagen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun guardarImagenDesdeGaleria(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                // Guardar en almacenamiento interno
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val nombreArchivo = "producto_galeria_${timeStamp}.jpg"
                val archivo = File(filesDir, nombreArchivo)
                val outputStream = FileOutputStream(archivo)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                outputStream.close()

                imagenProductoPath = archivo.absolutePath
                mostrarImagenPreview(archivo.absolutePath)
                Toast.makeText(this, "✅ Imagen de galería guardada", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Error al procesar la imagen", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error guardando imagen: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun mostrarExplicacionPermisos(mensaje: String) {
        AlertDialog.Builder(this)
            .setTitle("Permiso Requerido")
            .setMessage(mensaje)
            .setPositiveButton("Configurar Permisos") { _, _ ->
                abrirConfiguracionApp()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun abrirConfiguracionApp() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun configurarValidacionEnTiempoReal() {
        binding.etNombre.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                binding.tilNombre.error = validarNombre(s.toString())
            }
        })

        binding.etPrecio.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                binding.tilPrecio.error = validarPrecio(s.toString())
            }
        })

        binding.etCantidad.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                binding.tilCantidad.error = validarCantidad(s.toString())
            }
        })
    }

    private fun cargarProductosDesdeBD() {
        CoroutineScope(Dispatchers.Main).launch {
            productosRepository.getAllProductos().collect { productosEntity ->
                listaProductos.clear()
                productosEntity.forEach { entity ->
                    listaProductos.add(
                        Producto(
                            id = entity.id,
                            nombre = entity.nombre,
                            precio = entity.precio,
                            cantidad = entity.cantidadStock,
                            imagenPath = entity.imagenPath
                        )
                    )
                }
                adapter.notifyDataSetChanged()
                actualizarVisibilidadListaVacia()
                actualizarContadorProductos()
            }
        }
    }

    private fun agregarProducto() {
        val nombre = binding.etNombre.text.toString().trim()
        val precioTexto = binding.etPrecio.text.toString()
        val cantidadTexto = binding.etCantidad.text.toString()

        val errorNombre = validarNombre(nombre)
        val errorPrecio = validarPrecio(precioTexto)
        val errorCantidad = validarCantidad(cantidadTexto)

        binding.tilNombre.error = errorNombre
        binding.tilPrecio.error = errorPrecio
        binding.tilCantidad.error = errorCantidad

        if (errorNombre == null && errorPrecio == null && errorCantidad == null) {
            try {
                val precio = precioTexto.toDouble()
                val cantidad = cantidadTexto.toInt()

                // Crear entidad para Room CON IMAGEN
                val fechaActual = getCurrentDateTime()
                val productoEntity = com.ghost.appventaskotlin.data.local.entities.Producto(
                    nombre = nombre,
                    precio = precio,
                    cantidadStock = cantidad,
                    fechaCreacion = fechaActual,
                    imagenPath = imagenProductoPath
                )

                // GUARDAR EN ROOM usando el repositorio correcto
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        val nuevoId = productosRepository.insertProducto(productoEntity)

                        Toast.makeText(
                            this@ProductosActivity,
                            "✅ Producto agregado ${if (imagenProductoPath != null) "con imagen" else "sin imagen"}",
                            Toast.LENGTH_SHORT
                        ).show()

                        limpiarFormulario()
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ProductosActivity,
                            "❌ Error al guardar: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                        e.printStackTrace()
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(this, "Error al procesar los datos: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        } else {
            Toast.makeText(this, "Por favor corrige los errores del formulario", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarDialogoEliminacion(posicion: Int) {
        val producto = listaProductos[posicion]

        AlertDialog.Builder(this)
            .setTitle("Eliminar Producto")
            .setMessage("¿Estás seguro de que deseas eliminar \"${producto.nombre}\"?")
            .setPositiveButton("Sí, Eliminar") { dialog, _ ->
                eliminarProducto(posicion)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun eliminarProducto(posicion: Int) {
        val productoEliminado = listaProductos[posicion]

        CoroutineScope(Dispatchers.Main).launch {
            try {
                productosRepository.deleteProducto(productoEliminado.id)  // 🆕 Usar método correcto
                Toast.makeText(
                    this@ProductosActivity,
                    "🗑️ Producto \"${productoEliminado.nombre}\" eliminado",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@ProductosActivity,
                    "❌ Error al eliminar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                e.printStackTrace()
            }
        }
    }

    private fun limpiarFormulario() {
        binding.etNombre.setText("")
        binding.etPrecio.setText("")
        binding.etCantidad.setText("")
        binding.etNombre.requestFocus()
        imagenProductoPath = null
        currentPhotoPath = null

        // Ocultar y resetear la imagen preview
        binding.ivPreviewImagen.visibility = android.view.View.GONE
        binding.ivPreviewImagen.setImageBitmap(null)
        binding.btnCapturarImagen.text = "Agregar Imagen del Producto"
        binding.btnCapturarImagen.setBackgroundColor(ContextCompat.getColor(this, R.color.orange))

        binding.tilNombre.error = null
        binding.tilPrecio.error = null
        binding.tilCantidad.error = null
    }

    private fun actualizarVisibilidadListaVacia() {
        if (listaProductos.isEmpty()) {
            binding.tvListaVacia.visibility = android.view.View.VISIBLE
            binding.rvProductos.visibility = android.view.View.GONE
        } else {
            binding.tvListaVacia.visibility = android.view.View.GONE
            binding.rvProductos.visibility = android.view.View.VISIBLE
        }
    }

    private fun actualizarContadorProductos() {
        val cantidad = listaProductos.size
        val texto = if (cantidad == 1) "1 producto" else "$cantidad productos"
        binding.tvContadorProductos.text = texto
    }

    private fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }

    // Funciones de validación
    private fun validarNombre(texto: String): String? {
        return when {
            texto.isBlank() -> "El nombre es obligatorio"
            texto.length < 2 -> "El nombre debe tener al menos 2 caracteres"
            texto.length > 50 -> "El nombre es demasiado largo"
            else -> null
        }
    }

    private fun validarPrecio(texto: String): String? {
        return try {
            val precio = texto.toDouble()
            when {
                texto.isBlank() -> "El precio es obligatorio"
                precio <= 0 -> "El precio debe ser mayor que 0"
                precio > 999999 -> "El precio es demasiado alto"
                else -> null
            }
        } catch (e: NumberFormatException) {
            "El precio debe ser un número válido"
        }
    }

    private fun validarCantidad(texto: String): String? {
        return try {
            val cantidad = texto.toInt()
            when {
                texto.isBlank() -> "La cantidad es obligatoria"
                cantidad <= 0 -> "La cantidad debe ser mayor que 0"
                cantidad > 9999 -> "La cantidad es demasiado alta"
                else -> null
            }
        } catch (e: NumberFormatException) {
            "La cantidad debe ser un número entero"
        }
    }



}