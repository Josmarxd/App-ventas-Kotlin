package com.ghost.appventaskotlin.utils

import android.content.Context
import com.stripe.android.PaymentConfiguration

object StripeUtils {

    fun inicializarStripe(context: Context) {
        // Clave pública de TEST de Stripe - REEMPLAZA CON TU CLAVE REAL
        val publishableKey = "pk_test_51P0tABCexampleKey1234567890abcdefghijklmnopqrstuvwxyz"
        PaymentConfiguration.init(context, publishableKey)
    }

    fun procesarPagoTarjeta(
        context: Context,
        amount: Double,
        cardNumber: String,
        expDate: String,
        cvv: String,
        cardholderName: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            // Simulación de pago con Stripe incluyendo datos de tarjeta
            Thread {
                Thread.sleep(3000) // Simular delay de red

                // Validar tarjeta de prueba de Stripe
                val esTarjetaPrueba = cardNumber.replace(" ", "").startsWith("4242")

                if (esTarjetaPrueba) {
                    // Simular pago exitoso con tarjeta de prueba
                    onSuccess()
                } else {
                    // Simular diferentes escenarios basados en el número de tarjeta
                    when {
                        cardNumber.replace(" ", "").startsWith("4000") -> {
                            onError("El pago fue rechazado por fondos insuficientes")
                        }
                        cardNumber.replace(" ", "").startsWith("4100") -> {
                            onError("La tarjeta ha expirado")
                        }
                        else -> {
                            // 90% de éxito para otras tarjetas en sandbox
                            val exito = (0..100).random() > 10
                            if (exito) {
                                onSuccess()
                            } else {
                                onError("El pago fue rechazado por el banco")
                            }
                        }
                    }
                }
            }.start()

        } catch (e: Exception) {
            onError("Error de conexión: ${e.message}")
        }
    }
}