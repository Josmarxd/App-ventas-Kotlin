package com.ghost.appventaskotlin.data.model

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Comprobante(
    val id: String = UUID.randomUUID().toString(),
    val fecha: Date = Date(),
    val monto: Double,
    val metodoPago: String,
    val numeroTarjeta: String? = null,
    val autorizacion: String? = null,
    var ubicacion: String,
    val estado: String = "EXITOSO",
    val cambio: Double = 0.0
) {

    fun generarTextoComprobante(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

        return """
           
                   COMPROBANTE DE PAGO  
            
            
            📅 Fecha: ${sdf.format(fecha)}
            💰 Monto: $${"%.2f".format(monto)}
            💳 Método: $metodoPago
            ${if (numeroTarjeta != null) "🔢 Tarjeta: ****$numeroTarjeta" else ""}
            ${if (autorizacion != null) "✅ Autorización: $autorizacion" else ""}
            ${if (cambio > 0) "🪙 Cambio: $${"%.2f".format(cambio)}" else ""}
            📍 Ubicación: $ubicacion
            🟢 Estado: $estado
            🆔 Transacción: ${id.take(8).uppercase()}
            
           
                 ¡GRACIAS POR SU       
                     COMPRA!           
           
            
        """.trimIndent()
    }

    fun generarImagenComprobante(): Bitmap {
        val width = 600
        val height = 800
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Fondo blanco
        canvas.drawColor(Color.WHITE)

        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        var yPos = 80f

        // Título
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText("COMPROBANTE DE PAGO", 50f, yPos, paint)
        yPos += 60

        // Línea separadora
        paint.strokeWidth = 2f
        canvas.drawLine(50f, yPos, width - 50f, yPos, paint)
        yPos += 40

        // Detalles
        paint.textSize = 20f
        paint.typeface = Typeface.MONOSPACE

        canvas.drawText("Fecha: ${sdf.format(fecha)}", 50f, yPos, paint)
        yPos += 40

        canvas.drawText("Monto: $${"%.2f".format(monto)}", 50f, yPos, paint)
        yPos += 40

        canvas.drawText("Método: $metodoPago", 50f, yPos, paint)
        yPos += 40

        numeroTarjeta?.let {
            canvas.drawText("Tarjeta: ****$it", 50f, yPos, paint)
            yPos += 40
        }

        autorizacion?.let {
            canvas.drawText("Autorización: $it", 50f, yPos, paint)
            yPos += 40
        }

        if (cambio > 0) {
            canvas.drawText("Cambio: $${"%.2f".format(cambio)}", 50f, yPos, paint)
            yPos += 40
        }

        canvas.drawText("Ubicación: $ubicacion", 50f, yPos, paint)
        yPos += 40

        canvas.drawText("Estado: $estado", 50f, yPos, paint)
        yPos += 40

        canvas.drawText("ID: ${id.take(8).uppercase()}", 50f, yPos, paint)
        yPos += 60

        // Línea separadora
        canvas.drawLine(50f, yPos, width - 50f, yPos, paint)
        yPos += 40

        // Mensaje final
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText("¡GRACIAS POR SU COMPRA!", 80f, yPos, paint)

        return bitmap
    }

    fun generarNumeroAutorizacion(): String {
        return (100000..999999).random().toString()
    }
}