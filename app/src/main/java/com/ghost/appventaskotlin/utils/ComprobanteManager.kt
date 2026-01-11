package com.ghost.appventaskotlin.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.ghost.appventaskotlin.data.model.Comprobante
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ComprobanteManager {

    fun generarYCompartirComprobanteImagen(
        context: Context,
        comprobante: Comprobante,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        try {
            // Generar imagen del comprobante
            val bitmap = comprobante.generarImagenComprobante()

            // Guardar imagen temporal
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "comprobante_${comprobante.id.take(8)}_$timeStamp.jpg"
            val file = File(context.filesDir, fileName)

            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            }

            // Obtener URI usando FileProvider
            val fileUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            // Crear intent para compartir IMAGEN
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "image/jpeg"
                putExtra(Intent.EXTRA_SUBJECT, "Comprobante de Pago - ${comprobante.id.take(8).uppercase()}")
                putExtra(Intent.EXTRA_TEXT, "Comprobante de pago adjunto")
                putExtra(Intent.EXTRA_STREAM, fileUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Mostrar selector de apps
            context.startActivity(Intent.createChooser(shareIntent, "Compartir comprobante como imagen:"))
            onSuccess()

        } catch (e: Exception) {
            onError("Error al generar imagen: ${e.message}")
        }
    }

    // Método alternativo: Compartir solo texto (por si falla la imagen)
    fun compartirComprobanteSoloTexto(
        context: Context,
        comprobante: Comprobante
    ) {
        try {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Comprobante de Pago - ${comprobante.id.take(8).uppercase()}")
                putExtra(Intent.EXTRA_TEXT, comprobante.generarTextoComprobante())
            }

            context.startActivity(Intent.createChooser(shareIntent, "Compartir comprobante:"))

        } catch (e: Exception) {
            Toast.makeText(context, "Error al compartir: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun mostrarDialogoComprobante(
        context: Context,
        comprobante: Comprobante,
        onImprimir: () -> Unit = {},
        onCompartir: () -> Unit = {},
        onCerrar: () -> Unit = {}
    ) {
        androidx.appcompat.app.AlertDialog.Builder(context)
            .setTitle("✅ Pago Exitoso")
            .setMessage(comprobante.generarTextoComprobante())
            .setPositiveButton("🖼️ Compartir Imagen") { dialog, _ ->
                // Intentar compartir como IMAGEN primero
                generarYCompartirComprobanteImagen(
                    context = context,
                    comprobante = comprobante,
                    onSuccess = {
                        onCompartir()
                    },
                    onError = { error ->
                        // Si falla la imagen, usar texto
                        Toast.makeText(context, "Usando formato texto...", Toast.LENGTH_SHORT).show()
                        compartirComprobanteSoloTexto(context, comprobante)
                    }
                )
                dialog.dismiss()
            }
            .setNeutralButton("📝 Compartir Texto") { dialog, _ ->
                compartirComprobanteSoloTexto(context, comprobante)
                onCompartir()
                dialog.dismiss()
            }
            .setNegativeButton("Cerrar") { dialog, _ ->
                onCerrar()
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }
}