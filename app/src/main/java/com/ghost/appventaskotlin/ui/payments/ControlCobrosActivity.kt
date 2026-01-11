package com.ghost.appventaskotlin.ui.payments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghost.appventaskotlin.adapters.ProductoAdapter
import com.ghost.appventaskotlin.data.model.Comprobante
import com.ghost.appventaskotlin.databinding.ActivityControlCobrosBinding
import com.ghost.appventaskotlin.databinding.DialogDatosTarjetaBinding
import com.ghost.appventaskotlin.models.Producto
import com.ghost.appventaskotlin.payment.StripePaymentManager
import com.ghost.appventaskotlin.util.LocationService
import com.ghost.appventaskotlin.utils.ComprobanteManager
import com.ghost.appventaskotlin.utils.LocationUtils
import com.ghost.appventaskotlin.utils.StripeUtils
import com.ghost.appventaskotlin.utils.TextRecognitionUtils
import com.ghost.appventaskotlin.utils.ThemeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ControlCobrosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityControlCobrosBinding
    private var montoActual: Double = 0.0
    private var currentPhotoPath: String = ""
    private var comprobanteActual: Comprobante? = null

    // PROPIEDADES PRÁCTICA 4
    private lateinit var stripePaymentManager: StripePaymentManager
    private lateinit var locationService: LocationService

    // 🆕 PROPIEDADES PARA PRODUCTOS
    private lateinit var productosCobroAdapter: ProductoAdapter
    private val listaProductosCobro = mutableListOf<Producto>()

    // Registros para Activity Result API
    private val takePictureResult = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            procesarImagenTarjeta()
        } else {
            Toast.makeText(this, "Error al tomar foto", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickImageResult = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            procesarImagenDesdeGaleria(it)
        }
    }

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            abrirSelectorImagen()
        } else {
            Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_LONG).show()
        }
    }

    private val requestLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            obtenerUbicacionActual()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)

        super.onCreate(savedInstanceState)
        binding = ActivityControlCobrosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // INICIALIZAR SERVICIOS PRÁCTICA 4
        val publishableKey = "pk_test_51ABCdefGHIjklMnoPQRstuvwxyz123456789"
        stripePaymentManager = StripePaymentManager(this, publishableKey)
        locationService = LocationService(this)

        // CONFIGURAR CALLBACKS DE STRIPE
        configurarCallbacksStripe()

        setupBackPressedHandler()
        StripeUtils.inicializarStripe(this)

        setupUI()
        actualizarHora()
        solicitarPermisosUbicacion()

        // 🆕 OBTENER MONTO Y PRODUCTOS DE LA VENTA
        obtenerMontoDesdeVenta()
        cargarProductosVenta()
    }

    // 🆕 CARGAR PRODUCTOS DESDE INTENT
    // En el método cargarProductosVenta(), modifica esta parte:
    private fun cargarProductosVenta() {
        val productosJson = intent.getStringExtra("PRODUCTOS_JSON")
        val subtotalVenta = intent.getDoubleExtra("MONTO_VENTA", 0.0)
        val ivaVenta = intent.getDoubleExtra("IVA_VENTA", 0.0)
        val totalVenta = intent.getDoubleExtra("TOTAL_VENTA", 0.0)

        if (productosJson != null && productosJson.isNotEmpty()) {
            try {
                val jsonArray = JSONArray(productosJson)
                listaProductosCobro.clear()

                for (i in 0 until jsonArray.length()) {
                    val jsonObj = jsonArray.getJSONObject(i)
                    val producto = Producto(
                        nombre = jsonObj.getString("nombre"),
                        precio = jsonObj.getDouble("precio"),
                        cantidad = jsonObj.getInt("cantidad")
                    )
                    listaProductosCobro.add(producto)
                }

                // Mostrar la tarjeta de productos
                binding.cardProductos.visibility = View.VISIBLE

                // Configurar RecyclerView - CON LAMBDA VACÍA PARA onEliminar
                productosCobroAdapter = ProductoAdapter(listaProductosCobro) { /* No hacer nada, es solo visual */ }
                binding.rvProductosCobro.apply {
                    layoutManager = LinearLayoutManager(this@ControlCobrosActivity)
                    adapter = productosCobroAdapter
                }

                // Actualizar UI
                binding.tvCantidadProductos.text = "${listaProductosCobro.size} items"
                binding.tvSubtotalDetalle.text = "$${"%.2f".format(subtotalVenta)}"
                binding.tvIvaDetalle.text = "$${"%.2f".format(ivaVenta)}"
                binding.tvTotalDetalle.text = "$${"%.2f".format(totalVenta)}"

                // Deshabilitar campo de monto manual
                binding.etMonto.isEnabled = false
                binding.btnConfigurarMonto.visibility = View.GONE

                Toast.makeText(
                    this,
                    "✅ ${listaProductosCobro.size} productos cargados",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Error al cargar productos: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
                // Si hay error, ocultar tarjeta y permitir entrada manual
                binding.cardProductos.visibility = View.GONE
                binding.etMonto.isEnabled = true
                binding.btnConfigurarMonto.visibility = View.VISIBLE
            }
        } else {
            // Si no hay productos, mantener funcionalidad manual
            binding.cardProductos.visibility = View.GONE
            binding.etMonto.isEnabled = true
            binding.btnConfigurarMonto.visibility = View.VISIBLE
        }
    }

    // CONFIGURAR CALLBACKS DE STRIPE (PRÁCTICA 4.3)
    private fun configurarCallbacksStripe() {
        stripePaymentManager.onPaymentSuccess = { paymentIntentId ->
            runOnUiThread {
                // Obtener ubicación REAL para el comprobante
                obtenerUbicacionRealParaComprobante { ubicacion ->
                    comprobanteActual = Comprobante(
                        monto = montoActual,
                        metodoPago = "TARJETA_STRIPE",
                        numeroTarjeta = "STRIPE",
                        autorizacion = paymentIntentId,
                        ubicacion = ubicacion
                    )

                    binding.tvEstadoTransaccion.text = "Estado: ✅ Pago con STRIPE exitoso"
                    Toast.makeText(
                        this,
                        "Pago Stripe exitoso: $paymentIntentId",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Mostrar comprobante
                    comprobanteActual?.let { comprobante ->
                        ComprobanteManager.mostrarDialogoComprobante(
                            context = this@ControlCobrosActivity,
                            comprobante = comprobante,
                            onCompartir = {
                                // Ya se maneja automáticamente en el diálogo
                            },
                            onCerrar = {
                                resetearTransaccion()
                            }
                        )
                    }
                }
            }
        }

        stripePaymentManager.onPaymentCanceled = {
            runOnUiThread {
                binding.tvEstadoTransaccion.text = "Estado: ❌ Pago cancelado"
                Toast.makeText(this, "Pago cancelado por el usuario", Toast.LENGTH_SHORT).show()
            }
        }

        stripePaymentManager.onPaymentError = { error ->
            runOnUiThread {
                binding.tvEstadoTransaccion.text = "Estado: ❌ Error en pago Stripe"
                Toast.makeText(this, "Error Stripe: $error", Toast.LENGTH_LONG).show()
            }
        }
    }

    // OBTENER MONTO DESDE VENTA (AUTOMÁTICO)
    private fun obtenerMontoDesdeVenta() {
        val montoVenta = intent.getDoubleExtra("MONTO_VENTA", 0.0)
        val ivaVenta = intent.getDoubleExtra("IVA_VENTA", 0.0)
        val totalVenta = intent.getDoubleExtra("TOTAL_VENTA", 0.0)

        if (totalVenta > 0) {
            // USAR EL MONTO CALCULADO AUTOMÁTICAMENTE
            montoActual = totalVenta
            binding.etMonto.setText(totalVenta.toString())
            binding.tvMontoProcesar.text = "Monto a cobrar: $${"%.2f".format(totalVenta)}"

            // MOSTRAR DESGLOSE
            binding.tvEstadoTransaccion.text =
                "Subtotal: $${"%.2f".format(montoVenta)} | IVA: $${"%.2f".format(ivaVenta)} | Total: $${"%.2f".format(totalVenta)}"

            Toast.makeText(
                this,
                "✅ Monto de venta cargado automáticamente",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            // Mantener funcionalidad actual si no hay monto
            binding.tvEstadoTransaccion.text = "Estado: Ingrese monto manualmente"
        }
    }

    // OBTENER UBICACIÓN REAL (PRÁCTICA 4.2)
    private fun obtenerUbicacionRealParaComprobante(onComplete: (String) -> Unit) {
        if (!locationService.verificarPermisos()) {
            // Fallback a ubicación simulada si no hay permisos
            val (lat, lng) = LocationUtils.obtenerUbicacionSimulada()
            onComplete("Lat: ${"%.6f".format(lat)}, Lng: ${"%.6f".format(lng)}")
            return
        }

        locationService.obtenerUbicacionActual(
            onSuccess = { location ->
                val ubicacion = "Lat: ${"%.6f".format(location.latitude)}, Lng: ${"%.6f".format(location.longitude)}"
                onComplete(ubicacion)
            },
            onFailure = { error ->
                // Fallback a ubicación simulada
                val (lat, lng) = LocationUtils.obtenerUbicacionSimulada()
                onComplete("Lat: ${"%.6f".format(lat)}, Lng: ${"%.6f".format(lng)} (Simulada: $error)")
            }
        )
    }

    private fun setupBackPressedHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun setupUI() {
        title = "Control de Cobros"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Configurar monto
        binding.btnConfigurarMonto.setOnClickListener {
            configurarMonto()
        }

        // BOTÓN PARA VER MAPA - CON PASO DE DATOS
        binding.btnVerMapa.setOnClickListener {
            val intent = Intent(this, MapaVentasActivity::class.java).apply {
                // Pasar datos de la venta actual al mapa
                putExtra("MONTO_VENTA", montoActual)

                // Si hay productos, pasar como JSON
                if (listaProductosCobro.isNotEmpty()) {
                    val productosJson = JSONArray().apply {
                        listaProductosCobro.forEach { producto ->
                            put(JSONObject().apply {
                                put("nombre", producto.nombre)
                                put("precio", producto.precio)
                                put("cantidad", producto.cantidad)
                            })
                        }
                    }
                    putExtra("PRODUCTOS_JSON", productosJson.toString())
                }

                // Pasar ubicación si existe
                comprobanteActual?.ubicacion?.let { ubicacion ->
                    putExtra("UBICACION_ACTUAL", ubicacion)
                }
            }
            startActivity(intent)
        }

        // Métodos de pago
        binding.btnPagoEfectivo.setOnClickListener {
            procesarPagoEfectivo()
        }

        binding.btnPagoTarjeta.setOnClickListener {
            mostrarFormularioTarjeta()
        }

        binding.btnEscanearTarjeta.setOnClickListener {
            verificarPermisoCamara()
        }

        // Botón para reenviar comprobante
        binding.btnReenviarComprobante.setOnClickListener {
            comprobanteActual?.let { comprobante ->
                ComprobanteManager.generarYCompartirComprobanteImagen(
                    context = this,
                    comprobante = comprobante,
                    onSuccess = {
                        Toast.makeText(
                            this,
                            "Comprobante compartido como imagen",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onError = { error ->
                        Toast.makeText(
                            this,
                            "Usando formato texto...",
                            Toast.LENGTH_SHORT
                        ).show()
                        ComprobanteManager.compartirComprobanteSoloTexto(this, comprobante)
                    }
                )
            } ?: run {
                Toast.makeText(this, "No hay comprobante reciente", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun verificarPermisoCamara() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            abrirSelectorImagen()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun abrirSelectorImagen() {
        val options = arrayOf("Tomar Foto", "Elegir de Galería", "Cancelar")

        AlertDialog.Builder(this)
            .setTitle("Escanear Tarjeta")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> abrirCamara()
                    1 -> abrirGaleria()
                }
            }
            .show()
    }

    private fun abrirCamara() {
        try {
            val photoFile = createImageFile()
            val photoURI = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )
            takePictureResult.launch(photoURI)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Error al abrir cámara: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun abrirGaleria() {
        pickImageResult.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    @Throws(Exception::class)
    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "JPEG_${timeStamp}_"
        val storageDir = getExternalFilesDir(null)

        val image = File.createTempFile(
            imageFileName,
            ".jpg",
            storageDir
        )

        currentPhotoPath = image.absolutePath
        return image
    }

    private fun procesarImagenTarjeta() {
        binding.tvEstadoTransaccion.text = "Estado: Procesando imagen de tarjeta..."

        try {
            val bitmap = BitmapFactory.decodeFile(currentPhotoPath)
            bitmap?.let {
                procesarImagenConMLKit(it)
            } ?: run {
                Toast.makeText(this, "Error al cargar la imagen", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun procesarImagenDesdeGaleria(uri: Uri) {
        binding.tvEstadoTransaccion.text = "Estado: Procesando imagen de tarjeta..."

        try {
            val source = ImageDecoder.createSource(contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source)
            procesarImagenConMLKit(bitmap)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Error al cargar imagen: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun procesarImagenConMLKit(bitmap: Bitmap) {
        TextRecognitionUtils.processCardImage(
            bitmap = bitmap,
            onSuccess = { cardInfo ->
                runOnUiThread {
                    binding.tvEstadoTransaccion.text = "Estado: Tarjeta detectada: $cardInfo"
                    Toast.makeText(
                        this,
                        "✅ Tarjeta escaneada: $cardInfo",
                        Toast.LENGTH_LONG
                    ).show()

                    if (montoActual > 0) {
                        mostrarFormularioTarjetaConDatos(cardInfo)
                    }
                }
            },
            onError = { exception ->
                runOnUiThread {
                    binding.tvEstadoTransaccion.text = "Estado: Error en escaneo"
                    Toast.makeText(
                        this,
                        "❌ Error al escanear: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun mostrarFormularioTarjeta() {
        val dialogBinding = DialogDatosTarjetaBinding.inflate(layoutInflater)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Ingresar Datos de Tarjeta")
            .setView(dialogBinding.root)
            .setPositiveButton("Pagar") { _, _ ->
                val numeroTarjeta = dialogBinding.etNumeroTarjeta.text.toString()
                val fechaExpiracion = dialogBinding.etFechaExpiracion.text.toString()
                val cvv = dialogBinding.etCvv.text.toString()
                val nombreTitular = dialogBinding.etNombreTitular.text.toString()

                if (validarDatosTarjeta(numeroTarjeta, fechaExpiracion, cvv, nombreTitular)) {
                    procesarPagoTarjeta(numeroTarjeta, fechaExpiracion, cvv, nombreTitular)
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.show()
    }

    private fun mostrarFormularioTarjetaConDatos(cardInfo: String) {
        val dialogBinding = DialogDatosTarjetaBinding.inflate(layoutInflater)

        val cardNumber = extractCardNumberFromInfo(cardInfo)
        if (cardNumber != null) {
            dialogBinding.etNumeroTarjeta.setText(cardNumber)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Datos de Tarjeta (Escaneados)")
            .setView(dialogBinding.root)
            .setPositiveButton("Pagar") { _, _ ->
                val numeroTarjeta = dialogBinding.etNumeroTarjeta.text.toString()
                val fechaExpiracion = dialogBinding.etFechaExpiracion.text.toString()
                val cvv = dialogBinding.etCvv.text.toString()
                val nombreTitular = dialogBinding.etNombreTitular.text.toString()

                if (validarDatosTarjeta(numeroTarjeta, fechaExpiracion, cvv, nombreTitular)) {
                    procesarPagoTarjeta(numeroTarjeta, fechaExpiracion, cvv, nombreTitular)
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.show()
    }

    private fun extractCardNumberFromInfo(cardInfo: String): String? {
        return if (cardInfo.contains("Número:")) {
            cardInfo.substringAfter("Número: ").substringBefore(",")
        } else {
            null
        }
    }

    private fun validarDatosTarjeta(
        numeroTarjeta: String,
        fechaExpiracion: String,
        cvv: String,
        nombreTitular: String
    ): Boolean {
        if (numeroTarjeta.length < 16) {
            Toast.makeText(this, "Número de tarjeta inválido", Toast.LENGTH_SHORT).show()
            return false
        }
        if (fechaExpiracion.length != 5 || !fechaExpiracion.contains("/")) {
            Toast.makeText(
                this,
                "Fecha de expiración inválida (MM/YY)",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }
        if (cvv.length < 3) {
            Toast.makeText(this, "CVV inválido", Toast.LENGTH_SHORT).show()
            return false
        }
        if (nombreTitular.isBlank()) {
            Toast.makeText(this, "Ingrese el nombre del titular", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun configurarMonto() {
        val montoTexto = binding.etMonto.text.toString()

        if (montoTexto.isBlank()) {
            Toast.makeText(this, "Ingresa un monto", Toast.LENGTH_SHORT).show()
            return
        }

        montoActual = montoTexto.toDoubleOrNull() ?: 0.0

        if (montoActual <= 0) {
            Toast.makeText(this, "El monto debe ser mayor a 0", Toast.LENGTH_SHORT).show()
            return
        }

        binding.tvMontoProcesar.text = "Monto a cobrar: $${"%.2f".format(montoActual)}"
        binding.tvEstadoTransaccion.text = "Estado: Monto configurado - Listo para pagar"

        Toast.makeText(
            this,
            "✅ Monto configurado: $${"%.2f".format(montoActual)}",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun procesarPagoEfectivo() {
        if (montoActual <= 0) {
            Toast.makeText(this, "Primero configura un monto", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Monto entregado"
        }

        AlertDialog.Builder(this)
            .setTitle("Pago en Efectivo")
            .setMessage("Monto a cobrar: $${"%.2f".format(montoActual)}")
            .setView(input)
            .setPositiveButton("Cobrar") { _, _ ->
                val montoEntregado = input.text.toString().toDoubleOrNull() ?: 0.0
                val cambio = montoEntregado - montoActual

                if (cambio >= 0) {
                    binding.tvEstadoTransaccion.text = "Estado: Procesando pago en efectivo..."

                    CoroutineScope(Dispatchers.Main).launch {
                        delay(2000)

                        // USAR UBICACIÓN REAL PARA COMPROBANTE
                        obtenerUbicacionRealParaComprobante { ubicacion ->
                            comprobanteActual = Comprobante(
                                monto = montoActual,
                                metodoPago = "EFECTIVO",
                                ubicacion = ubicacion,
                                cambio = cambio
                            )

                            binding.tvEstadoTransaccion.text =
                                "Estado: ✅ Pago en EFECTIVO exitoso"

                            comprobanteActual?.let { comprobante ->
                                ComprobanteManager.mostrarDialogoComprobante(
                                    context = this@ControlCobrosActivity,
                                    comprobante = comprobante,
                                    onCompartir = {},
                                    onCerrar = {
                                        resetearTransaccion()
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Toast.makeText(
                        this,
                        "❌ Fondos insuficientes. Faltan $${"%.2f".format(-cambio)}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun procesarPagoTarjeta(
        numeroTarjeta: String,
        fechaExpiracion: String,
        cvv: String,
        nombreTitular: String
    ) {
        if (montoActual <= 0) {
            Toast.makeText(this, "Primero configura un monto", Toast.LENGTH_SHORT).show()
            return
        }

        binding.tvEstadoTransaccion.text = "Estado: Procesando pago con tarjeta..."

        val ultimos4 = numeroTarjeta.takeLast(4)
        binding.tvEstadoTransaccion.text = "Estado: Procesando tarjeta ****$ultimos4..."

        // USAR STRIPE PAYMENT MANAGER DE PRÁCTICA 4.3
        CoroutineScope(Dispatchers.Main).launch {
            try {
                stripePaymentManager.procesarPago(
                    monto = montoActual,
                    descripcion = "Venta en App Ventas Kotlin",
                    emailCliente = null
                )
            } catch (e: Exception) {
                Toast.makeText(
                    this@ControlCobrosActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun solicitarPermisosUbicacion() {
        // USAR LOCATION SERVICE DE PRÁCTICA 4.2
        if (!locationService.verificarPermisos()) {
            locationService.solicitarPermisos(this)
        } else {
            obtenerUbicacionActual()
        }
    }

    // MANEJAR RESULTADOS DE PERMISOS DE UBICACIÓN
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            LocationService.LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                    obtenerUbicacionActual()
                } else {
                    Toast.makeText(
                        this,
                        "Permisos de ubicación denegados",
                        Toast.LENGTH_SHORT
                    ).show()
                    val (lat, lng) = LocationUtils.obtenerUbicacionSimulada()
                    binding.tvUbicacion.text =
                        "Ubicación: Lat: ${"%.6f".format(lat)}, Lng: ${"%.6f".format(lng)} (Sin permisos)"
                }
            }
        }
    }

    private fun obtenerUbicacionActual() {
        // USAR GPS REAL EN LUGAR DE SIMULADO
        if (!locationService.verificarPermisos()) {
            val (lat, lng) = LocationUtils.obtenerUbicacionSimulada()
            binding.tvUbicacion.text =
                "Ubicación: Lat: ${"%.6f".format(lat)}, Lng: ${"%.6f".format(lng)}"
            return
        }

        locationService.obtenerUbicacionActual(
            onSuccess = { location ->
                runOnUiThread {
                    binding.tvUbicacion.text =
                        "Ubicación: Lat: ${"%.6f".format(location.latitude)}, Lng: ${"%.6f".format(location.longitude)}"

                    comprobanteActual?.ubicacion =
                        "Lat: ${"%.6f".format(location.latitude)}, Lng: ${"%.6f".format(location.longitude)}"
                }
            },
            onFailure = { error ->
                runOnUiThread {
                    val (lat, lng) = LocationUtils.obtenerUbicacionSimulada()
                    binding.tvUbicacion.text =
                        "Ubicación: Lat: ${"%.6f".format(lat)}, Lng: ${"%.6f".format(lng)} (Error: $error)"
                }
            }
        )
    }

    private fun actualizarHora() {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        binding.tvHora.text = "Hora: ${sdf.format(Date())}"
    }

    private fun resetearTransaccion() {
        montoActual = 0.0
        binding.etMonto.setText("")
        binding.tvMontoProcesar.text = "Monto a cobrar: $0.00"

        CoroutineScope(Dispatchers.Main).launch {
            delay(3000)
            binding.tvEstadoTransaccion.text = "Estado: Esperando nueva transacción"
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}