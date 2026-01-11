package com.ghost.appventaskotlin.ui.payments

import com.ghost.appventaskotlin.R
import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ghost.appventaskotlin.databinding.ActivityMapaVentasBinding
import com.ghost.appventaskotlin.util.LocationService
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import org.json.JSONArray
import java.util.Locale

class MapaVentasActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapaVentasBinding
    private lateinit var locationService: LocationService
    private lateinit var googleMap: GoogleMap
    private var ubicacionActual: Location? = null

    // Variables para datos recibidos
    private var montoVentaActual: Double = 0.0
    private var productosJson: String? = null

    // Contract para permisos de ubicación
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            obtenerUbicacionActual()
        } else {
            Toast.makeText(this, "Permisos de ubicación denegados", Toast.LENGTH_SHORT).show()
            // Mostrar ubicación simulada
            mostrarUbicacionSimulada()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapaVentasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // OBTENER DATOS DEL INTENT
        obtenerDatosDesdeIntent()

        // Inicializar servicios
        locationService = LocationService(this)

        // Configurar toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Configurar mapa
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Verificar permisos
        verificarPermisosUbicacion()
    }

    private fun obtenerDatosDesdeIntent() {
        // Obtener datos de la venta actual
        montoVentaActual = intent.getDoubleExtra("MONTO_VENTA", 0.0)
        productosJson = intent.getStringExtra("PRODUCTOS_JSON")
        val ubicacionStr = intent.getStringExtra("UBICACION_ACTUAL")

        if (montoVentaActual > 0) {
            Toast.makeText(
                this,
                "Mostrando venta actual: $${"%.2f".format(montoVentaActual)}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Configurar el mapa
        with(googleMap) {
            uiSettings.isZoomControlsEnabled = true
            uiSettings.isCompassEnabled = true
            uiSettings.isMyLocationButtonEnabled = true
            uiSettings.isMapToolbarEnabled = true

            // Configurar click listeners
            setOnMarkerClickListener { marker ->
                Toast.makeText(
                    this@MapaVentasActivity,
                    "${marker.title}\n${marker.snippet}",
                    Toast.LENGTH_SHORT
                ).show()
                false
            }

            // Solicitar permiso para ubicación actual
            if (ContextCompat.checkSelfPermission(
                    this@MapaVentasActivity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                isMyLocationEnabled = true
            }
        }

        // Si ya tenemos ubicación, mostrarla
        ubicacionActual?.let {
            mostrarUbicacionEnMapa(it)
        }

        // Cargar ventas en el mapa
        cargarVentasEnMapa()
    }

    private fun verificarPermisosUbicacion() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            obtenerUbicacionActual()
        } else {
            requestPermissionLauncher.launch(permissions)
        }
    }

    private fun obtenerUbicacionActual() {
        locationService.obtenerUbicacionActual(
            onSuccess = { location ->
                ubicacionActual = location
                actualizarUIUbicacion(location)
                mostrarUbicacionEnMapa(location)
            },
            onFailure = { error ->
                Toast.makeText(this, "Error GPS: $error", Toast.LENGTH_SHORT).show()
                binding.tvCoordenadas.text = "Coordenadas: GPS no disponible"
                mostrarUbicacionSimulada()
            }
        )
    }

    private fun mostrarUbicacionSimulada() {
        // Ubicación simulada como fallback
        val locationSimulada = Location("simulada").apply {
            latitude = 19.4326
            longitude = -99.1332
            accuracy = 50.0f
        }
        ubicacionActual = locationSimulada
        actualizarUIUbicacion(locationSimulada)
        mostrarUbicacionEnMapa(locationSimulada)
    }

    private fun mostrarUbicacionEnMapa(location: Location) {
        val latLng = LatLng(location.latitude, location.longitude)

        // Agregar marcador para ubicación actual
        agregarMarcadorVenta(
            latLng = latLng,
            titulo = "Tu ubicación actual",
            snippet = "Precisión: ${"%.1f".format(location.accuracy)} metros",
            esVentaActual = false,
            color = BitmapDescriptorFactory.HUE_BLUE
        )

        // Si hay venta actual, agregar marcador especial
        if (montoVentaActual > 0) {
            // Crear una ubicación cercana para la venta actual
            val ventaLatLng = LatLng(
                location.latitude + 0.001,
                location.longitude + 0.001
            )

            agregarMarcadorVenta(
                latLng = ventaLatLng,
                titulo = "Venta Actual",
                snippet = "Monto: $${"%.2f".format(montoVentaActual)}",
                esVentaActual = true,
                color = BitmapDescriptorFactory.HUE_GREEN
            )

            // Centrar mapa para mostrar ambos marcadores
            val bounds = LatLngBounds.Builder()
                .include(latLng)
                .include(ventaLatLng)
                .build()

            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, 100)
            )
        } else {
            // Solo centrar en ubicación actual
            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(latLng, 15f)
            )
        }
    }

    private fun agregarMarcadorVenta(
        latLng: LatLng,
        titulo: String,
        snippet: String,
        esVentaActual: Boolean,
        color: Float
    ) {
        val markerOptions = MarkerOptions()
            .position(latLng)
            .title(titulo)
            .snippet(snippet)
            .icon(BitmapDescriptorFactory.defaultMarker(color))

        googleMap.addMarker(markerOptions)
    }

    private fun actualizarUIUbicacion(location: Location) {
        // Mostrar coordenadas
        binding.tvCoordenadas.text =
            "Coordenadas: ${"%.6f".format(location.latitude)}, ${"%.6f".format(location.longitude)}"

        // Mostrar precisión
        binding.tvPrecision.text = "Precisión: ${"%.1f".format(location.accuracy)} metros"

        // Obtener dirección
        obtenerDireccionDesdeCoordenadas(location.latitude, location.longitude)
    }

    private fun obtenerDireccionDesdeCoordenadas(lat: Double, lng: Double) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses: List<Address>? = geocoder.getFromLocation(lat, lng, 1)

            addresses?.let {
                if (it.isNotEmpty()) {
                    val address = it[0]
                    val direccion = address.getAddressLine(0)
                    binding.tvDireccion.text = "Dirección: $direccion"
                } else {
                    binding.tvDireccion.text = "Dirección: No encontrada"
                }
            } ?: run {
                binding.tvDireccion.text = "Dirección: Servicio no disponible"
            }
        } catch (e: Exception) {
            binding.tvDireccion.text = "Dirección: Error al obtener"
        }
    }

    private fun cargarVentasEnMapa() {
        // 1. Mostrar venta actual si existe
        if (montoVentaActual > 0 && ubicacionActual != null) {
            // Ya se mostró en mostrarUbicacionEnMapa()
        }

        // 2. Cargar ventas históricas de ejemplo
        mostrarVentasEjemplo()

        // 3. Si hay productos en JSON, procesarlos
        productosJson?.let { json ->
            procesarProductosDesdeJson(json)
        }
    }

    private fun procesarProductosDesdeJson(json: String) {
        try {
            val jsonArray = JSONArray(json)
            for (i in 0 until jsonArray.length()) {
                val jsonObj = jsonArray.getJSONObject(i)
                val nombre = jsonObj.getString("nombre")
                val precio = jsonObj.getDouble("precio")
                val cantidad = jsonObj.getInt("cantidad")

                // Crear ubicación aleatoria para cada producto
                val randomLat = 19.4326 + (Math.random() * 0.01 - 0.005)
                val randomLng = -99.1332 + (Math.random() * 0.01 - 0.005)
                val latLng = LatLng(randomLat, randomLng)

                agregarMarcadorVenta(
                    latLng = latLng,
                    titulo = "Producto: $nombre",
                    snippet = "Precio: $${"%.2f".format(precio)} | Cant: $cantidad",
                    esVentaActual = false,
                    color = BitmapDescriptorFactory.HUE_ORANGE
                )
            }

            Toast.makeText(
                this,
                "${jsonArray.length()} productos mostrados en mapa",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Error procesando productos: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun mostrarVentasEjemplo() {
        val ventasEjemplo = listOf(
            Triple(LatLng(19.4326, -99.1332), "Venta #1001", "$150.00"),
            Triple(LatLng(19.4330, -99.1340), "Venta #1002", "$89.50"),
            Triple(LatLng(19.4315, -99.1320), "Venta #1003", "$230.75"),
            Triple(LatLng(19.4340, -99.1350), "Venta #1004", "$320.25"),
            Triple(LatLng(19.4300, -99.1310), "Venta #1005", "$75.99")
        )

        ventasEjemplo.forEach { (latLng, titulo, monto) ->
            agregarMarcadorVenta(
                latLng = latLng,
                titulo = titulo,
                snippet = "Monto: $monto",
                esVentaActual = false,
                color = BitmapDescriptorFactory.HUE_RED
            )
        }

        // Ajustar la cámara para mostrar todas las ventas si no hay venta actual
        if (montoVentaActual == 0.0 && ventasEjemplo.isNotEmpty()) {
            val bounds = LatLngBounds.Builder()
            ventasEjemplo.forEach { bounds.include(it.first) }
            ubicacionActual?.let {
                bounds.include(LatLng(it.latitude, it.longitude))
            }

            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds.build(), 100)
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        locationService.detenerActualizacionesUbicacion()
    }
}