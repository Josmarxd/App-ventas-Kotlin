package com.ghost.appventaskotlin.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ghost.appventaskotlin.databinding.ActivityCapturaProductoBinding
import com.ghost.appventaskotlin.utils.ThemeUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CapturaProductoActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCapturaProductoBinding
    private var currentPhotoPath: String? = null
    private var imagenSeleccionadaPath: String? = null

    // Contracts para cámara
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            currentPhotoPath?.let { path ->
                imagenSeleccionadaPath = path
                mostrarImagen(path)
                Toast.makeText(this, "✅ Foto tomada", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { guardarImagenDesdeGaleria(it) }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) tomarFotoConCamara()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)

        super.onCreate(savedInstanceState)
        binding = ActivityCapturaProductoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configurar ActionBar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Capturar Imagen"

        // Botones
        binding.btnTomarFoto.setOnClickListener {
            verificarPermisoCamara()
        }

        binding.btnSeleccionarGaleria.setOnClickListener {
            abrirGaleria()
        }

        binding.btnGuardarImagen.setOnClickListener {
            guardarYRegresar()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun verificarPermisoCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            tomarFotoConCamara()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun tomarFotoConCamara() {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(null)
            val imageFile = File.createTempFile(
                "JPEG_${timeStamp}_",
                ".jpg",
                storageDir
            )
            currentPhotoPath = imageFile.absolutePath

            val photoURI = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                imageFile
            )

            takePictureLauncher.launch(photoURI)
        } catch (e: Exception) {
            Toast.makeText(this, "Error al abrir cámara", Toast.LENGTH_SHORT).show()
        }
    }

    private fun abrirGaleria() {
        pickImageLauncher.launch("image/*")
    }

    private fun mostrarImagen(imagePath: String) {
        try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            binding.imageViewProducto.setImageBitmap(bitmap)
        } catch (e: Exception) {
            Toast.makeText(this, "Error al cargar imagen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun guardarImagenDesdeGaleria(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            bitmap?.let {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val nombreArchivo = "producto_galeria_${timeStamp}.jpg"
                val archivo = File(filesDir, nombreArchivo)

                FileOutputStream(archivo).use { outputStream ->
                    it.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                }

                imagenSeleccionadaPath = archivo.absolutePath
                mostrarImagen(archivo.absolutePath)
                Toast.makeText(this, "✅ Imagen de galería", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error con la imagen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun guardarYRegresar() {
        if (imagenSeleccionadaPath == null) {
            Toast.makeText(this, "Primero selecciona una imagen", Toast.LENGTH_SHORT).show()
            return
        }

        val resultIntent = Intent().apply {
            putExtra("imagenPath", imagenSeleccionadaPath)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}