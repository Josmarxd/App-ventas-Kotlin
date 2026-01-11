package com.ghost.appventaskotlin.payment

import android.content.Context
import com.stripe.android.PaymentConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StripePaymentManager(
    private val context: Context,
    private val publishableKey: String
) {

    // Callbacks para manejar eventos de pago
    var onPaymentSuccess: ((String) -> Unit)? = null
    var onPaymentCanceled: (() -> Unit)? = null
    var onPaymentError: ((String) -> Unit)? = null

    init {
        inicializarStripe()
    }

    private fun inicializarStripe() {
        PaymentConfiguration.init(context, publishableKey)
    }

    suspend fun procesarPago(
        monto: Double,
        descripcion: String,
        emailCliente: String?
    ) {
        try {
            withContext(Dispatchers.IO) {
                // Simular delay de red
                kotlinx.coroutines.delay(3000)

                // Generar ID de transacción simulado
                val paymentIntentId = "pi_${System.currentTimeMillis()}_simulated"

                // Simular éxito (90% de probabilidad)
                val exito = (0..100).random() > 10

                withContext(Dispatchers.Main) {
                    if (exito) {
                        onPaymentSuccess?.invoke(paymentIntentId)
                    } else {
                        onPaymentError?.invoke("El pago fue rechazado por el banco")
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                onPaymentError?.invoke("Error de conexión: ${e.message}")
            }
        }
    }

    suspend fun procesarPagoTarjeta(
        amount: Double,
        cardNumber: String,
        expDate: String,
        cvv: String,
        cardholderName: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            withContext(Dispatchers.IO) {
                // Simular delay de red
                kotlinx.coroutines.delay(3000)

                // Validar tarjeta de prueba de Stripe
                val esTarjetaPrueba = cardNumber.replace(" ", "").startsWith("4242")

                if (esTarjetaPrueba) {
                    onSuccess()
                } else {
                    when {
                        cardNumber.replace(" ", "").startsWith("4000") -> {
                            onError("El pago fue rechazado por fondos insuficientes")
                        }
                        cardNumber.replace(" ", "").startsWith("4100") -> {
                            onError("La tarjeta ha expirado")
                        }
                        else -> {
                            val exito = (0..100).random() > 10
                            if (exito) {
                                onSuccess()
                            } else {
                                onError("El pago fue rechazado por el banco")
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            onError("Error de conexión: ${e.message}")
        }
    }
}