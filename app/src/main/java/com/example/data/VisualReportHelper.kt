package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Generates shareable visual financial summaries in both PDF (A4 executive report)
 * and vertical PNG image (1080x1920 WhatsApp-ready card) using native Android Canvas/PdfDocument.
 */
object VisualReportHelper {

    fun exportMonthlyPdf(context: Context, state: MoMoneyState): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val ym = state.resolvedBudgetMonth()
            val file = File(dir, "Mo-Money-Reporte-$ym.pdf")
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val monthLabel = MoMoneyCalculations.monthLabelEs(ym)
            val rows = MoMoneyCalculations.getFilteredExportTransactions(state)
            val totalIn = rows.filter { it.amount > 0 }.sumOf { it.amount }
            val totalOut = rows.filter { it.amount < 0 }.sumOf { abs(it.amount) }
            val net = totalIn - totalOut
            val worth = MoMoneyCalculations.totalWorth(state)
            val spentByCat = MoMoneyCalculations.getSpentByCategory(state, "month", ym)
            val topCats = spentByCat.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }.take(7)

            // Header Banner
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            bgPaint.shader = LinearGradient(
                0f, 0f, 595f, 128f,
                Color.parseColor("#111827"), Color.parseColor("#312E81"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, 595f, 128f, bgPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 11.5f
            }
            canvas.drawText("Mo Money · Reporte Visual", 36f, 54f, titlePaint)
            canvas.drawText("$monthLabel · Divisa: ${state.currency} (TC: S/ ${String.format(Locale.US, "%.2f", state.exchangeRate)})", 36f, 78f, subPaint)
            val owner = state.userProfile.nickname.trim().ifBlank { "Usuario" }
            canvas.drawText("Titular: $owner · Autor: Novoa", 36f, 100f, subPaint)

            // KPI Cards
            var y = 152f
            drawPdfKpi(canvas, 36f, y, 124f, "Patrimonio Total", MoMoneyCalculations.formatMoney(state, worth), Color.parseColor("#111827"))
            drawPdfKpi(canvas, 170f, y, 124f, "Ingresos", "+${MoMoneyCalculations.formatMoney(state, totalIn)}", Color.parseColor("#059669"))
            drawPdfKpi(canvas, 304f, y, 124f, "Gastos", "−${MoMoneyCalculations.formatMoney(state, totalOut)}", Color.parseColor("#DC2626"))
            drawPdfKpi(canvas, 438f, y, 121f, "Balance", MoMoneyCalculations.formatMoney(state, net), if (net >= 0) Color.parseColor("#059669") else Color.parseColor("#DC2626"))

            // Category Chart Section
            y = 244f
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Distribución de gastos por categoría", 36f, y, hPaint)
            y += 18f

            val maxCatVal = topCats.maxOfOrNull { it.value } ?: 1.0
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 11f
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
            val barFill = Paint(Paint.ANTI_ALIAS_FLAG)

            if (topCats.isEmpty()) {
                canvas.drawText("Sin gastos registrados para este mes.", 36f, y + 14f, labelPaint)
                y += 32f
            } else {
                topCats.forEach { (catId, spentUsd) ->
                    val info = MoMoneyCategories.get(catId)
                    val ratio = min(1f, (spentUsd / max(maxCatVal, 1.0)).toFloat())
                    canvas.drawText(info.label.take(18), 36f, y + 11f, labelPaint)
                    canvas.drawRoundRect(RectF(165f, y + 1f, 455f, y + 14f), 6f, 6f, barTrack)
                    barFill.color = Color.rgb(
                        (info.color.red * 255).toInt(),
                        (info.color.green * 255).toInt(),
                        (info.color.blue * 255).toInt()
                    )
                    canvas.drawRoundRect(RectF(165f, y + 1f, 165f + (290f * ratio), y + 14f), 6f, 6f, barFill)
                    canvas.drawText(MoMoneyCalculations.formatMoney(state, spentUsd), 558f, y + 11f, valPaint)
                    y += 26f
                }
            }

            // Recent Movements Table
            y += 18f
            canvas.drawText("Últimos movimientos (${min(rows.size, 14)} de ${rows.size})", 36f, y, hPaint)
            y += 18f
            val rowDivider = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }
            val txMeta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 9.5f }
            rows.take(14).forEach { tx ->
                if (y > 780f) return@forEach
                canvas.drawLine(36f, y, 559f, y, rowDivider)
                val catLabel = MoMoneyCategories.get(tx.cat).label
                canvas.drawText(tx.dateISO.takeLast(5), 36f, y + 16f, txMeta)
                canvas.drawText(tx.name.take(30), 82f, y + 16f, labelPaint)
                canvas.drawText(catLabel.take(16), 315f, y + 16f, txMeta)
                valPaint.color = if (tx.amount > 0) Color.parseColor("#059669") else Color.parseColor("#0F172A")
                val prefix = if (tx.amount > 0) "+" else ""
                canvas.drawText("$prefix${MoMoneyCalculations.formatMoney(state, tx.amount, true)}", 558f, y + 16f, valPaint)
                valPaint.color = Color.parseColor("#0F172A")
                y += 24f
            }

            // Footer
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Generado con Mo Money v${MoMoneyUpdateChecker.currentVersionName()} · Autor: Novoa", 297.5f, 818f, footerPaint)

            pdf.finishPage(page)
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()

            ExportHelper.shareFile(context, file, "application/pdf", "Mo Money - Reporte PDF ($monthLabel)")
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportSummaryImagePng(context: Context, state: MoMoneyState): Boolean {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val ym = state.resolvedBudgetMonth()
            val file = File(dir, "Mo-Money-Resumen-$ym.png")
            val width = 1080
            val height = 1600
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"), Color.parseColor("#0F172A")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1FFFFFFF")
            }
            canvas.drawRoundRect(RectF(64f, 84f, width - 64f, height - 110f), 48f, 48f, cardPaint)

            val monthLabel = MoMoneyCalculations.monthLabelEs(ym)
            val rows = MoMoneyCalculations.getFilteredExportTransactions(state)
            val totalIn = rows.filter { it.amount > 0 }.sumOf { it.amount }
            val totalOut = rows.filter { it.amount < 0 }.sumOf { abs(it.amount) }
            val worth = MoMoneyCalculations.totalWorth(state)
            val spentByCat = MoMoneyCalculations.getSpentByCategory(state, "month", ym)
            val topCats = spentByCat.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }.take(5)

            val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 62f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 30f
            }
            canvas.drawText("Mo Money", 118f, 186f, whiteBold)
            canvas.drawText("Resumen · $monthLabel", 118f, 238f, muted)

            // Total worth hero
            val worthLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8"); textSize = 28f }
            canvas.drawText("Patrimonio Total", 118f, 340f, worthLabel)
            val heroVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 78f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(MoMoneyCalculations.formatMoney(state, worth), 118f, 428f, heroVal)

            // Income / Expense pills
            val greenCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3310B981") }
            val redCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33EF4444") }
            canvas.drawRoundRect(RectF(118f, 488f, 520f, 650f), 28f, 28f, greenCard)
            canvas.drawRoundRect(RectF(560f, 488f, 962f, 650f), 28f, 28f, redCard)

            val statLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); textSize = 26f }
            val statVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Ingresos", 150f, 546f, statLbl)
            statVal.color = Color.parseColor("#34D399")
            canvas.drawText("+${MoMoneyCalculations.formatMoney(state, totalIn)}", 150f, 610f, statVal)

            canvas.drawText("Gastos", 592f, 546f, statLbl)
            statVal.color = Color.parseColor("#F87171")
            canvas.drawText("−${MoMoneyCalculations.formatMoney(state, totalOut)}", 592f, 610f, statVal)

            // Top categories visual bars
            val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Principales gastos", 118f, 756f, sectionTitle)
            var cy = 824f
            val maxCat = topCats.maxOfOrNull { it.value } ?: 1.0
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#26FFFFFF") }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val catLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 30f }
            val catAmt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 30f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            if (topCats.isEmpty()) {
                canvas.drawText("Sin gastos en este periodo", 118f, cy, muted)
            } else {
                topCats.forEach { (catId, usd) ->
                    val info = MoMoneyCategories.get(catId)
                    val ratio = min(1f, (usd / max(maxCat, 1.0)).toFloat())
                    canvas.drawText(info.label.take(20), 118f, cy, catLabel)
                    canvas.drawText(MoMoneyCalculations.formatMoney(state, usd), 962f, cy, catAmt)
                    canvas.drawRoundRect(RectF(118f, cy + 20f, 962f, cy + 48f), 14f, 14f, trackPaint)
                    fillPaint.color = Color.rgb(
                        (info.color.red * 255).toInt(),
                        (info.color.green * 255).toInt(),
                        (info.color.blue * 255).toInt()
                    )
                    canvas.drawRoundRect(RectF(118f, cy + 20f, 118f + (844f * ratio), cy + 48f), 14f, 14f, fillPaint)
                    cy += 116f
                }
            }

            // Footer branding
            val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Mo Money v${MoMoneyUpdateChecker.currentVersionName()} · Autor: Novoa", width / 2f, height - 48f, foot)

            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            bitmap.recycle()

            ExportHelper.shareFile(context, file, "image/png", "Mo Money - Tarjeta de resumen ($monthLabel)")
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun drawPdfKpi(canvas: Canvas, x: Float, y: Float, w: Float, label: String, value: String, valueColor: Int) {
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        canvas.drawRoundRect(RectF(x, y, x + w, y + 62f), 10f, 10f, box)
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 9.5f }
        val vl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, x + 10f, y + 21f, lbl)
        canvas.drawText(value.take(15), x + 10f, y + 45f, vl)
    }
}
