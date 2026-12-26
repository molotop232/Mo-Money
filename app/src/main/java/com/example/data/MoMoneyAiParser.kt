package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "MoMoneyAiParser"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ParsedMovementResult(
    val isExpense: Boolean,
    val amountDisplay: Double,
    val concept: String,
    val categoryId: String,
    val dateISO: String,
    val accountHint: String,
    val notes: String
)

sealed interface AiParseUiState {
    data object Idle : AiParseUiState
    data class Loading(val label: String) : AiParseUiState
    data class Error(val message: String) : AiParseUiState
}

/**
 * Multimodal Gemini parser backed by Firebase AI Logic (gemini-4-hydrogen + gemini-3.5-flash-lite failover).
 * Extracts structured transaction fields from receipt photos or Spanish voice/text dictations.
 */
object MoMoneyAiParser {

    private val allowedCategories = MoMoneyCategories.BUDGET_KEYS + listOf("salario", "estudio", "prestamo")

    private val movementSchema = Schema.obj(
        properties = mapOf(
            "isExpense" to Schema.boolean(description = "true para gasto o compra, false para ingreso o cobro"),
            "amount" to Schema.double(description = "Monto total positivo en la moneda activa del usuario"),
            "concept" to Schema.string(description = "Nombre corto del comercio, estación o concepto (máximo 40 caracteres)"),
            "category" to Schema.enumeration(
                values = allowedCategories,
                description = "Categoría exacta en Mo Money. Usa 'grifo' para combustible/gasolina/grifos (Primax, Repsol, Petroperú, Pecsa, Shell, GLP, GNV)."
            ),
            "dateISO" to Schema.string(description = "Fecha YYYY-MM-DD si aparece o se menciona; si no, usa la fecha actual indicada."),
            "accountHint" to Schema.enumeration(
                values = listOf("Yape", "Plin", "Efectivo", "Débito", "Crédito"),
                description = "Método de pago inferido del comprobante o dictado."
            ),
            "notes" to Schema.string(description = "Resumen corto adicional (productos, octanaje o tipo de moneda original si fue convertido).")
        ),
        optionalProperties = listOf("dateISO", "accountHint", "notes")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = movementSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildContextPrompt(state: MoMoneyState): String {
        val today = MoMoneyCalculations.todayIso()
        val sym = MoMoneyCalculations.currencySymbol(state)
        return """
            Eres el asistente financiero de Mo Money.
            Fecha actual de referencia: $today.
            Moneda activa del usuario: ${state.currency} ($sym), tipo de cambio referencial 1 USD = ${state.exchangeRate} PEN.
            Reglas de extracción:
            1. Extrae el monto TOTAL final (si la boleta/dictado está en otra moneda distinta a ${state.currency}, convierte el monto a ${state.currency} usando el tipo de cambio ${state.exchangeRate} y menciónalo brevemente en notes).
            2. Clasifica con precisión usando solo las categorías permitidas:
               - 'grifo': gasolina, gasohol, diésel, GLP, GNV, Primax, Repsol, Petroperú, Pecsa, Shell o cualquier grifo/estación de servicio.
               - 'comida': restaurantes, menú, café, supermercados, bodegas, delivery de comida.
               - 'hogar': alquiler, luz, agua, mantenimiento, artículos del hogar.
               - 'compras': ropa, electrónica, farmacia, compras generales.
               - 'ocio': cine, entretenimiento, viajes, salidas.
               - 'transporte': taxi, Uber, pasajes, peaje, estacionamiento.
               - 'suscripciones': Netflix, Spotify, internet, telefonía, planes recurrentes.
               - 'salario', 'estudio', 'prestamo': solo para ingresos (isExpense=false).
            3. Si no hay fecha explícita, usa "$today".
            4. Responde únicamente con el JSON estructurado del esquema.
        """.trimIndent()
    }

    suspend fun parseReceiptUri(
        context: Context,
        imageUri: Uri,
        state: MoMoneyState
    ): Result<ParsedMovementResult> {
        return try {
            val bitmap = withContext(Dispatchers.IO) {
                decodeAndScaleBitmap(context, imageUri, maxDimension = 1280)
            } ?: return Result.failure(IllegalArgumentException("No se pudo leer la imagen seleccionada."))

            val systemAndInstructions = buildContextPrompt(state) +
                "\nAnaliza esta foto de boleta, ticket o comprobante (Yape/Plin/POS/factura) y extrae el movimiento."

            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                val prompt = content {
                    image(bitmap)
                    text(systemAndInstructions)
                }
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }
            Result.success(parseJsonResponse(jsonText, state))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Receipt AI analysis timed out", e)
            Result.failure(IllegalStateException("La IA tardó demasiado en analizar la boleta. Intenta nuevamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt AI analysis failed", e)
            Result.failure(IllegalStateException(humanFriendlyAiError(e)))
        }
    }

    suspend fun parseVoiceOrText(
        transcript: String,
        state: MoMoneyState
    ): Result<ParsedMovementResult> {
        val clean = transcript.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("No se detectó texto para analizar."))
        }
        return try {
            val promptText = buildContextPrompt(state) +
                "\nDictado o nota del usuario: \"$clean\"\nExtrae el movimiento financiero correspondiente."

            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }
            Result.success(parseJsonResponse(jsonText, state))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice AI analysis timed out", e)
            Result.failure(IllegalStateException("La IA tardó demasiado en interpretar el dictado. Intenta nuevamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice AI analysis failed", e)
            Result.failure(IllegalStateException(humanFriendlyAiError(e)))
        }
    }

    private fun parseJsonResponse(rawJson: String, state: MoMoneyState): ParsedMovementResult {
        val trimmed = rawJson.trim()
        check(trimmed.isNotEmpty()) { "La IA devolvió una respuesta vacía." }
        val json = JSONObject(trimmed)
        val isExpense = json.optBoolean("isExpense", true)
        val amount = json.optDouble("amount", 0.0).coerceAtLeast(0.0)
        val concept = json.optString("concept", "").trim().ifBlank {
            if (isExpense) "Compra con boleta" else "Ingreso registrado"
        }.take(60)
        val rawCat = json.optString("category", "comida").trim().lowercase()
        val validCats = if (isExpense) MoMoneyCategories.expenseKeys(state.customCategories) else MoMoneyCategories.incomeKeys(state.customCategories)
        val resolvedCat = if (rawCat in validCats) rawCat else validCats.first()

        val rawDate = json.optString("dateISO", "").trim()
        val resolvedDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(rawDate)) {
            rawDate
        } else {
            MoMoneyCalculations.todayIso()
        }

        val defaultWallet = if (state.debitWallet == "plin") "Plin" else "Yape"
        val hint = json.optString("accountHint", defaultWallet).trim()
        val resolvedAccount = when {
            hint.equals("Plin", ignoreCase = true) -> "Plin"
            hint.equals("Yape", ignoreCase = true) -> "Yape"
            hint.equals("Efectivo", ignoreCase = true) -> "Efectivo"
            hint.equals("Débito", ignoreCase = true) || hint.equals("Debito", ignoreCase = true) -> "Débito •• 4821"
            hint.equals("Crédito", ignoreCase = true) || hint.equals("Credito", ignoreCase = true) -> {
                state.creditCards.firstOrNull()?.let { "Crédito •• ${it.last4}" } ?: "Débito •• 4821"
            }
            else -> defaultWallet
        }
        val notes = json.optString("notes", "").trim().take(180)
        return ParsedMovementResult(
            isExpense = isExpense,
            amountDisplay = amount,
            concept = concept,
            categoryId = resolvedCat,
            dateISO = resolvedDate,
            accountHint = resolvedAccount,
            notes = notes
        )
    }

    private fun humanFriendlyAiError(e: Exception): String {
        val msg = e.localizedMessage.orEmpty()
        val lower = msg.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "Falta verificación de App Check/Firebase para la IA. Revisa tu conexión o compilación."
            "network" in lower || "unable to resolve host" in lower ->
                "Sin conexión a internet para analizar con Gemini IA."
            msg.isNotBlank() -> "No se pudo analizar con IA: $msg"
            else -> "No se pudo analizar con IA en este momento."
        }
    }

    private fun decodeAndScaleBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = max(decoded.width, decoded.height)
        if (maxSide <= maxDimension) return decoded

        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        val scaled = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true
        )
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }
}
