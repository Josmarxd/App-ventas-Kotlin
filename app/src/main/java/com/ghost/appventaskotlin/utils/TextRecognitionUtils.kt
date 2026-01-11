package com.ghost.appventaskotlin.utils

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

object TextRecognitionUtils {

    private val textRecognizer: TextRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun processCardImage(
        bitmap: Bitmap,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            val image = InputImage.fromBitmap(bitmap, 0)

            textRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val extractedText = visionText.text
                    println("Texto detectado: $extractedText") // Para debugging

                    val cardInfo = extractCardInfo(extractedText)
                    onSuccess(cardInfo)
                }
                .addOnFailureListener { exception ->
                    onError(exception)
                }
        } catch (e: Exception) {
            onError(e)
        }
    }

    private fun extractCardInfo(text: String): String {
        val cardNumber = extractCardNumber(text)
        val expiryDate = extractExpiryDate(text)
        val cardholderName = extractCardholderName(text)

        return buildString {
            cardNumber?.let { append("Número: $it") }
            expiryDate?.let {
                if (isNotEmpty()) append(", ")
                append("Expira: $it")
            }
            cardholderName?.let {
                if (isNotEmpty()) append(", ")
                append("Titular: $it")
            }
            if (isEmpty()) {
                append("Texto detectado pero no se pudo extraer información de tarjeta")
            }
        }
    }

    private fun extractCardNumber(text: String): String? {
        // Eliminar espacios y caracteres no numéricos para búsqueda
        val cleanText = text.replace("\\D".toRegex(), "")

        // Buscar números de 13-19 dígitos (rango típico de tarjetas)
        val cardRegex = Regex("\\d{13,19}")
        return cardRegex.find(cleanText)?.value
    }

    private fun extractExpiryDate(text: String): String? {
        val patterns = listOf(
            "\\b(0[1-9]|1[0-2])[/-](\\d{2}|\\d{4})\\b", // MM/YY o MM/YYYY
            "\\b(\\d{2})[/-](0[1-9]|1[0-2])\\b" // YY/MM (menos común)
        )

        for (pattern in patterns) {
            val regex = Regex(pattern)
            val match = regex.find(text)
            if (match != null) {
                return match.value
            }
        }
        return null
    }

    private fun extractCardholderName(text: String): String? {
        // Buscar patrones de nombre (palabras con mayúscula inicial)
        val nameRegex = Regex("\\b[A-Z][a-z]+(?: [A-Z][a-z]+)+\\b")
        return nameRegex.find(text)?.value
    }
}