package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.ui.WidgetSystemState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.SystemWidgetPlacementCards
import com.example.ui.components.categoryIconVector
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

@Composable
fun ExportScreen(
    state: MoMoneyState,
    onRangeChange: (String) -> Unit,
    onExportExcel: () -> Unit,
    onExportCsv: (String) -> Unit,
    onExportPdf: () -> Unit = {},
    onExportImage: () -> Unit = {}
) {
    val rows = remember(state.transactions, state.exportRange) {
        MoMoneyCalculations.getFilteredExportTransactions(state)
    }
    val totalIn = remember(rows) { rows.filter { it.amount > 0 }.sumOf { it.amount } }
    val totalOut = remember(rows) { rows.filter { it.amount < 0 }.sumOf { abs(it.amount) } }
    val curLabel = if (state.currency == "PEN") "PEN (S/)" else "USD ($)"
    val sym = MoMoneyCalculations.currencySymbol(state)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Exportar a Microsoft Excel", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Divisa: $curLabel · TC: S/ ${String.format(Locale.US, "%.2f", state.exchangeRate)}",
                        fontSize = 11.5.sp,
                        color = InkSecondary
                    )
                }
                Surface(shape = CircleShape, color = PositiveGreenBg) {
                    Text(
                        "${rows.size} reg.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PositiveGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                    .padding(4.dp)
            ) {
                listOf("all" to "Todo", "month" to "Este mes", "week" to "Últ. 7 días").forEach { (k, label) ->
                    val active = state.exportRange == k
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Regular, borderWidth = 0.8.dp)
                                else Modifier.clip(CircleShape)
                            )
                            .clickable { onRangeChange(k) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) InkPrimary else InkSecondary)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(PositiveGreenBg).padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ingresos filtrados", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = PositiveGreen)
                    Text("+${MoMoneyCalculations.formatMoney(state, totalIn, true)}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AlertRedBg).padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Gastos filtrados", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = AlertRed)
                    Text("−${MoMoneyCalculations.formatMoney(state, totalOut, true)}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                }
            }

            Spacer(Modifier.height(12.dp))

            LiquidGlassButton(
                onClick = onExportExcel,
                style = GlassStyle.Obsidian,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().testTag("export_xlsx_button")
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = OnInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Descargar Libro Excel (.xlsx)", color = OnInk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Incluye 6 hojas: Resumen, Movimientos, Presupuestos, Metas, Préstamos y Tarjetas.",
                fontSize = 10.5.sp,
                color = InkSecondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Reporte visual para compartir", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text(
                "Comparte tu resumen del mes con gráficos en formato PDF o imagen vertical lista para WhatsApp.",
                fontSize = 11.sp,
                color = InkSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    onClick = onExportPdf,
                    style = GlassStyle.Regular,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("export_pdf_button")
                ) {
                    Text("Reporte PDF", color = InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                LiquidGlassButton(
                    onClick = onExportImage,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("export_png_button")
                ) {
                    Text("Imagen PNG", color = OnInk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Descargas individuales (.CSV UTF-8)", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCompactTile(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), onClick = { onExportCsv("movimientos") }) {
                    Text("Movimientos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                GlassCompactTile(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), onClick = { onExportCsv("presupuestos") }) {
                    Text("Presupuestos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCompactTile(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), onClick = { onExportCsv("metas") }) {
                    Text("Metas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                GlassCompactTile(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), onClick = { onExportCsv("prestamos") }) {
                    Text("Préstamos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }

        // Preview Table
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Vista previa de movimientos", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Text("Fecha", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary, modifier = Modifier.width(48.dp))
                Text("Concepto", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary, modifier = Modifier.weight(1f))
                Text("Cat.", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary, modifier = Modifier.width(58.dp))
                Text("Monto ($sym)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary, modifier = Modifier.width(72.dp), textAlign = TextAlign.End)
            }
            HorizontalDivider(color = InkPrimary.copy(alpha = 0.12f))
            rows.take(8).forEachIndexed { idx, tx ->
                if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.05f))
                val dispVal = MoMoneyCalculations.toDisplayAmount(state, tx.amount)
                val cat = MoMoneyCategories.get(tx.cat)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tx.dateISO.takeLast(5), fontSize = 11.sp, color = InkSecondary, modifier = Modifier.width(48.dp))
                    Text(tx.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cat.shortLabel, fontSize = 10.5.sp, color = InkSecondary, modifier = Modifier.width(58.dp), maxLines = 1)
                    Text(
                        "${if (dispVal > 0) "+" else ""}${String.format(Locale.US, "%.2f", dispVal)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.amount > 0) PositiveGreen else InkPrimary,
                        modifier = Modifier.width(72.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
            if (rows.size > 8) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Mostrando 8 de ${rows.size} movimientos en la vista previa.",
                    fontSize = 10.5.sp,
                    color = InkSecondary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun WidgetScreen(
    state: MoMoneyState,
    widgetSystem: WidgetSystemState,
    onSizeChange: (String) -> Unit,
    onModeChange: (String) -> Unit,
    onAmountChange: (Double) -> Unit,
    onConceptChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onMethodChange: (String) -> Unit,
    onSubmit: (Double?) -> Unit,
    onToggleNotifWidget: (Boolean) -> Unit,
    onToggleLockScreenPublic: (Boolean) -> Unit,
    onRefreshWidgetStatus: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenQuickEntry: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Vista previa del widget", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
            Row(
                modifier = Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear).padding(3.dp)
            ) {
                listOf("compact" to "2×2", "expanded" to "4×2").forEach { (k, label) ->
                    val active = state.widgetSize == k
                    Box(
                        modifier = Modifier
                            .then(
                                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Regular, borderWidth = 0.8.dp)
                                else Modifier.clip(CircleShape)
                            )
                            .clickable { onSizeChange(k) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (active) InkPrimary else InkSecondary)
                    }
                }
            }
        }

        if (state.widgetSize == "compact") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CompactWidgetCard(
                    onOpenExpense = { onOpenQuickEntry(true) },
                    onOpenIncome = { onOpenQuickEntry(false) }
                )
            }
        } else {
            ExpandedWidgetCard(
                state = state,
                onModeChange = onModeChange,
                onAmountChange = onAmountChange,
                onConceptChange = onConceptChange,
                onCategoryChange = onCategoryChange,
                onMethodChange = onMethodChange,
                onSubmit = { onSubmit(null) }
            )
        }

        SystemWidgetPlacementCards(
            state = state,
            widgetSystem = widgetSystem,
            onToggleNotifWidget = onToggleNotifWidget,
            onToggleLockScreenPublic = onToggleLockScreenPublic,
            onShowMessage = onShowMessage,
            onRefreshStatus = onRefreshWidgetStatus
        )
    }
}

@Composable
private fun CompactWidgetCard(
    onOpenExpense: () -> Unit,
    onOpenIncome: () -> Unit
) {
    GlassCard(modifier = Modifier.width(230.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                Text("Mo Money", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
            Box(Modifier.size(8.dp).clip(CircleShape).background(PositiveEmerald))
        }
        Spacer(Modifier.height(4.dp))
        Text("Acceso rápido · Sin montos", fontSize = 10.5.sp, color = InkSecondary)
        Spacer(Modifier.height(14.dp))
        LiquidGlassButton(
            onClick = onOpenExpense,
            style = GlassStyle.Obsidian,
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_preview_expense_btn")
        ) {
            Text(
                "− Gasto",
                color = OnInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(8.dp))
        LiquidGlassButton(
            onClick = onOpenIncome,
            style = GlassStyle.Clear,
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_preview_income_btn")
        ) {
            Text(
                "+ Ingreso",
                color = PositiveGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ExpandedWidgetCard(
    state: MoMoneyState,
    onModeChange: (String) -> Unit,
    onAmountChange: (Double) -> Unit,
    onConceptChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onMethodChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val isExp = state.widgetMode == "expense"
    val sym = MoMoneyCalculations.currencySymbol(state)
    val cats = if (isExp) MoMoneyCategories.expenseKeys(state.customCategories) else MoMoneyCategories.incomeKeys(state.customCategories)
    val activeCat = if (cats.contains(state.widgetCategory)) state.widgetCategory else cats.first()
    var amtText by remember {
        mutableStateOf(
            if (state.widgetAmount == 0.0) ""
            else if (state.widgetAmount % 1.0 == 0.0) state.widgetAmount.toInt().toString()
            else state.widgetAmount.toString()
        )
    }
    androidx.compose.runtime.LaunchedEffect(state.widgetAmount) {
        val currentParsed = amtText.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (kotlin.math.abs(currentParsed - state.widgetAmount) > 0.001) {
            amtText = if (state.widgetAmount == 0.0) ""
            else if (state.widgetAmount % 1.0 == 0.0) state.widgetAmount.toInt().toString()
            else state.widgetAmount.toString()
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("⚡ WIDGET REGISTRO RÁPIDO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                Text("Anota gasto o ingreso en segundos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
            Row(modifier = Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear).padding(3.dp)) {
                listOf("expense" to "Gasto", "income" to "Ingreso").forEach { (k, lbl) ->
                    val active = state.widgetMode == k
                    Box(
                        modifier = Modifier
                            .then(
                                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Regular, borderWidth = 0.8.dp)
                                else Modifier.clip(CircleShape)
                            )
                            .clickable { onModeChange(k) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (active) InkPrimary else InkSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick amount chips
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5.0, 10.0, 15.0, 25.0, 50.0).forEach { amt ->
                val active = state.widgetAmount == amt
                LiquidGlassButton(
                    onClick = { onAmountChange(amt) },
                    style = if (active) GlassStyle.Obsidian else GlassStyle.Clear,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "$sym${amt.toInt()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) OnInk else InkPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Amount & Note inputs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceChip)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sym, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                Spacer(Modifier.width(6.dp))
                BasicTextField(
                    value = amtText,
                    onValueChange = { v ->
                        amtText = v
                        val parsed = v.replace(',', '.').toDoubleOrNull()
                        if (parsed != null) {
                            onAmountChange(parsed)
                        } else if (v.isBlank()) {
                            onAmountChange(0.0)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(color = InkPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f).testTag("widget_amount_input")
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceChip)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = state.widgetConcept,
                    onValueChange = onConceptChange,
                    singleLine = true,
                    textStyle = TextStyle(color = InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (state.widgetConcept.isEmpty()) Text("Nota (ej. Café)", color = InkSecondary.copy(alpha = 0.7f), fontSize = 12.5.sp)
                        inner()
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Category selector grid
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cats.chunked(3).forEach { rowCats ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowCats.forEach { cid ->
                        val cat = MoMoneyCategories.get(cid)
                        val act = cid == activeCat
                        Surface(
                            onClick = { onCategoryChange(cid) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (act) cat.color else SurfaceChip,
                            border = if (act) null else BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(categoryIconVector(cat.iconName), contentDescription = null, tint = if (act) Color.White else InkPrimary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(cat.shortLabel, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = if (act) Color.White else InkPrimary, maxLines = 1)
                            }
                        }
                    }
                    repeat(3 - rowCats.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Payment Methods (syncs dynamically with active wallet Plin/Yape, debit last4, and user cards)
        val debitAccountLabel = "Débito •• ${state.debitLast4.ifBlank { "4821" }}"
        val methodChoices = remember(state.debitWallet, state.debitLast4, state.creditCards) {
            buildList {
                if (state.debitWallet == "plin") {
                    add("Plin" to "Plin")
                    add("Yape" to "Yape")
                } else {
                    add("Yape" to "Yape")
                    add("Plin" to "Plin")
                }
                add("Efectivo" to "Efectivo")
                add("Débito ••${state.debitLast4.ifBlank { "4821" }}" to debitAccountLabel)
                state.creditCards.forEach { card ->
                    val prefix = if (card.cardType == "debit") "Déb" else "Créd"
                    val stored = if (card.cardType == "debit") "Débito •• ${card.last4}" else "Crédito •• ${card.last4}"
                    add("$prefix ••${card.last4}" to stored)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            methodChoices.forEach { (pillLabel, methodValue) ->
                val act = state.widgetMethod == methodValue ||
                    (state.widgetMethod == "Débito" && methodValue == debitAccountLabel) ||
                    (state.widgetMethod == "Crédito" && methodValue.startsWith("Crédito"))
                LiquidGlassButton(
                    onClick = { onMethodChange(methodValue) },
                    style = if (act) GlassStyle.Obsidian else GlassStyle.Clear,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        pillLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (act) OnInk else InkSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LiquidGlassButton(
            onClick = onSubmit,
            style = GlassStyle.Obsidian,
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_submit_btn")
        ) {
            Text(
                text = "Registrar ahora (${if (isExp) "−" else "+"}$sym${String.format(Locale.US, "%.2f", state.widgetAmount)})",
                color = OnInk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
