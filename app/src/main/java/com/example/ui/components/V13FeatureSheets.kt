package com.example.ui.components

import android.net.Uri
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
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppScreen
import com.example.data.MoMoneyAiParser
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.data.ParsedMovementResult
import com.example.ui.MoMoneyViewModel
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import java.util.Locale

private val CUSTOM_CAT_COLORS = listOf(
    0xFF6366F1L,
    0xFFEC4899L,
    0xFF14B8A6L,
    0xFFF59E0BL,
    0xFF8B5CF6L,
    0xFF06B6D4L,
    0xFFEF4444L,
    0xFF10B981L
)

@Composable
fun NavigationMenuSheet(
    state: MoMoneyState,
    onNavigate: (AppScreen) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenPcSync: () -> Unit
) {
    Text("Menú de Mo Money", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Todas tus herramientas organizadas por sección.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    MenuSectionHeader("Principal")
    MenuGridRow(
        items = listOf(
            Triple("Inicio", Icons.Outlined.Home) { onNavigate(AppScreen.HOME) },
            Triple("Actividad", Icons.AutoMirrored.Outlined.FormatListBulleted) { onNavigate(AppScreen.ACTIVITY) },
            Triple("Presupuestos", Icons.Outlined.PieChart) { onNavigate(AppScreen.BUDGETS) }
        )
    )
    MenuGridRow(
        items = listOf(
            Triple("Tarjetas", Icons.Outlined.CreditCard) { onNavigate(AppScreen.CARDS) },
            Triple("Calendario", Icons.Outlined.CalendarMonth) { onNavigate(AppScreen.CALENDAR) },
            Triple("Flujo", Icons.Outlined.TrendingUp) { onNavigate(AppScreen.FLOW) }
        )
    )

    MenuSectionHeader("Planificación")
    MenuGridRow(
        items = listOf(
            Triple("Metas", Icons.Outlined.Place) { onNavigate(AppScreen.GOALS) },
            Triple("Préstamos", Icons.Outlined.AttachMoney) { onNavigate(AppScreen.LOANS) },
            Triple("Proyección", Icons.Outlined.Timeline) { onNavigate(AppScreen.AHEAD) }
        )
    )

    MenuSectionHeader("Automatización y personalización")
    MenuGridRow(
        items = listOf(
            Triple("Pagos fijos", Icons.Outlined.Repeat, onOpenRecurring),
            Triple("Categorías", Icons.Outlined.Category, onOpenCategories),
            Triple("Suscripc.", Icons.Outlined.Subscriptions) { onNavigate(AppScreen.SUBSCRIPTIONS) }
        )
    )

    MenuSectionHeader("Reportes, Widget y PC")
    MenuGridRow(
        items = listOf(
            Triple("Exportar", Icons.Outlined.Description) { onNavigate(AppScreen.EXPORT) },
            Triple("Widget", Icons.Outlined.Bolt) { onNavigate(AppScreen.WIDGET) },
            Triple("Nube y PC", Icons.Outlined.Autorenew, onOpenPcSync)
        )
    )
    Text(
        text = "Pantalla actual: ${state.currentScreen.name}",
        fontSize = 10.5.sp,
        color = InkSecondary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun MenuSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = InkSecondary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun MenuGridRow(items: List<Triple<String, ImageVector, () -> Unit>>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, icon, onClick) ->
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("menu_item_${label.lowercase(Locale.ROOT).replace(" ", "_")}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = InkPrimary, modifier = Modifier.size(20.dp))
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ManageCategoriesSheet(
    state: MoMoneyState,
    vm: MoMoneyViewModel
) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var name by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(false) }
    var budgetStr by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(CUSTOM_CAT_COLORS.first()) }

    Text("Categorías personalizadas", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Crea categorías propias para tus gastos, ingresos y presupuestos.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf(false to "Gasto", true to "Ingreso").forEach { (inc, label) ->
            val sel = isIncome == inc
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (sel) InkPrimary else Color.Transparent)
                    .clickable { isIncome = inc }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (sel) OnInk else InkSecondary)
            }
        }
    }

    CompactSheetField(
        value = name,
        onValueChange = { name = it },
        placeholder = "Nombre (ej. Mascotas, Gimnasio, Ventas)",
        testTag = "custom_cat_name_input"
    )

    if (!isIncome) {
        CompactSheetField(
            value = budgetStr,
            onValueChange = { budgetStr = it },
            placeholder = "Tope mensual opcional ($sym)",
            keyboardType = KeyboardType.Decimal,
            prefix = sym,
            testTag = "custom_cat_budget_input"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CUSTOM_CAT_COLORS.forEach { hex ->
            val active = selectedColor == hex
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (active) 3.dp else 1.dp,
                        color = if (active) InkPrimary else Color.White.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
                    .clickable { selectedColor = hex }
            )
        }
    }

    LiquidGlassButton(
        onClick = {
            if (name.isBlank()) {
                vm.addCustomCategory(name, isIncome, selectedColor, 0.0)
            } else {
                val budgetVal = budgetStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                vm.addCustomCategory(name, isIncome, selectedColor, budgetVal)
                name = ""
                budgetStr = ""
            }
        },
        style = GlassStyle.Obsidian,
        contentPadding = PaddingValues(vertical = 13.dp),
        modifier = Modifier.fillMaxWidth().testTag("custom_cat_add_btn")
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Agregar categoría", color = OnInk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }

    if (state.customCategories.isNotEmpty()) {
        HorizontalDivider(color = InkPrimary.copy(alpha = 0.1f))
        Text("Tus categorías creadas (${state.customCategories.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
        state.customCategories.forEach { cat ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceChip)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(cat.colorHex)))
                    Column {
                        Text(cat.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text(
                            if (cat.isIncome) "Ingreso" else "Gasto",
                            fontSize = 10.5.sp,
                            color = InkSecondary
                        )
                    }
                }
                IconButton(onClick = { vm.deleteCustomCategory(cat.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar categoría", tint = AlertRed)
                }
            }
        }
    }
}

@Composable
fun ManageRecurringSheet(
    state: MoMoneyState,
    vm: MoMoneyViewModel
) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var title by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(true) }
    var amountStr by remember { mutableStateOf("") }
    var dayStr by remember { mutableStateOf("15") }
    var selectedCat by remember { mutableStateOf("salario") }
    val defaultDebitAcc = "Débito •• ${state.debitLast4.ifBlank { "4821" }}"
    var account by remember(state.debitLast4) { mutableStateOf(defaultDebitAcc) }

    val availableCats = if (isIncome) {
        MoMoneyCategories.incomeKeys(state.customCategories)
    } else {
        MoMoneyCategories.expenseKeys(state.customCategories)
    }
    if (!availableCats.contains(selectedCat)) selectedCat = availableCats.first()

    val methodOptions = remember(state.debitWallet, state.debitLast4, state.creditCards) {
        buildList {
            add(defaultDebitAcc)
            if (state.debitWallet == "plin") {
                add("Plin")
                add("Yape")
            } else {
                add("Yape")
                add("Plin")
            }
            add("Efectivo")
            state.creditCards.forEach { card ->
                val prefix = if (card.cardType == "debit") "Débito" else "Crédito"
                add("$prefix •• ${card.last4}")
            }
        }
    }

    Text("Sueldos y pagos fijos", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Cuando llegue la fecha, te mostraremos un aviso en Inicio para confirmar con un toque.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf(true to "Ingreso fijo", false to "Gasto fijo").forEach { (inc, label) ->
            val sel = isIncome == inc
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (sel) InkPrimary else Color.Transparent)
                    .clickable {
                        isIncome = inc
                        selectedCat = if (inc) "salario" else "hogar"
                    }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (sel) OnInk else InkSecondary)
            }
        }
    }

    CompactSheetField(
        value = title,
        onValueChange = { title = it },
        placeholder = if (isIncome) "Ej. Sueldo mensual" else "Ej. Alquiler departamento",
        testTag = "recurring_title_input"
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CompactSheetField(
            value = amountStr,
            onValueChange = { amountStr = it },
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            prefix = sym,
            modifier = Modifier.weight(1.2f),
            testTag = "recurring_amount_input"
        )
        CompactSheetField(
            value = dayStr,
            onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 2) dayStr = v },
            placeholder = "Día (1-31)",
            keyboardType = KeyboardType.Number,
            prefix = "Día",
            modifier = Modifier.weight(0.8f),
            testTag = "recurring_day_input"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        availableCats.forEach { catId ->
            val info = MoMoneyCategories.get(catId)
            val act = selectedCat == catId
            Surface(
                onClick = { selectedCat = catId },
                shape = CircleShape,
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder)
            ) {
                Text(
                    info.shortLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (act) OnInk else InkPrimary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        methodOptions.forEach { method ->
            val act = account == method
            Surface(
                onClick = { account = method },
                shape = CircleShape,
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder)
            ) {
                Text(
                    method,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (act) OnInk else InkPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }

    LiquidGlassButton(
        onClick = {
            val amt = amountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
            val day = dayStr.toIntOrNull()?.coerceIn(1, 31) ?: 15
            vm.upsertRecurringRule(null, title, isIncome, amt, selectedCat, account, day)
            if (title.isNotBlank() && amt > 0.0) {
                title = ""
                amountStr = ""
            }
        },
        style = GlassStyle.Obsidian,
        contentPadding = PaddingValues(vertical = 13.dp),
        modifier = Modifier.fillMaxWidth().testTag("recurring_save_btn")
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Guardar regla fija", color = OnInk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }

    if (state.recurringRules.isNotEmpty()) {
        HorizontalDivider(color = InkPrimary.copy(alpha = 0.1f))
        Text("Reglas programadas (${state.recurringRules.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
        state.recurringRules.forEach { rule ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceChip)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rule.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Día ${rule.dayOfMonth} · ${if (rule.isIncome) "+" else "−"}${MoMoneyCalculations.formatMoney(state, rule.amount)} · ${MoMoneyCategories.get(rule.categoryId).shortLabel} · ${rule.account}",
                        fontSize = 11.sp,
                        color = if (rule.isIncome) PositiveGreen else InkSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = rule.active,
                        onCheckedChange = { vm.toggleRecurringRuleActive(rule.id) }
                    )
                    IconButton(onClick = { vm.deleteRecurringRule(rule.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar regla", tint = AlertRed)
                    }
                }
            }
        }
    }
}

private data class BatchItemUi(
    val parsed: ParsedMovementResult,
    val selected: Boolean = true
)

@Composable
fun BatchReceiptImportSheet(
    uris: List<Uri>,
    state: MoMoneyState,
    vm: MoMoneyViewModel
) {
    val context = LocalContext.current
    val items = remember { mutableStateListOf<BatchItemUi>() }
    var processedCount by remember { mutableStateOf(0) }
    var errorCount by remember { mutableStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(uris) {
        items.clear()
        processedCount = 0
        errorCount = 0
        finished = false
        for (uri in uris) {
            val res = MoMoneyAiParser.parseReceiptUri(context, uri, state)
            res.onSuccess { parsed ->
                items.add(BatchItemUi(parsed = parsed, selected = true))
            }.onFailure {
                errorCount += 1
            }
            processedCount += 1
        }
        finished = true
    }

    Text("Importar capturas Yape / Plin", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        if (!finished) "Analizando captura $processedCount de ${uris.size} con IA..."
        else "Detectamos ${items.size} movimiento(s)${if (errorCount > 0) " · $errorCount sin leer" else ""}. Revisa y guarda.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    if (!finished) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = InkPrimary)
            Text("Extrayendo montos, comercios y categorías…", fontSize = 12.5.sp, color = InkPrimary)
        }
    }

    val sym = MoMoneyCalculations.currencySymbol(state)
    items.forEachIndexed { idx, row ->
        val p = row.parsed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .clickable { items[idx] = row.copy(selected = !row.selected) }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = row.selected,
                onCheckedChange = { checked -> items[idx] = row.copy(selected = checked) }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(p.concept.ifBlank { "Comprobante" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${p.dateISO} · ${MoMoneyCategories.get(p.categoryId).shortLabel} · ${p.accountHint.ifBlank { "Yape" }}",
                    fontSize = 10.5.sp,
                    color = InkSecondary
                )
            }
            Text(
                "${if (p.isExpense) "−" else "+"}$sym${String.format(Locale.US, "%.2f", p.amountDisplay)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (p.isExpense) AlertRed else PositiveGreen
            )
        }
    }

    val selectedCount = items.count { it.selected }
    LiquidGlassButton(
        onClick = {
            if (selectedCount > 0) {
                vm.saveBatchParsedMovements(items.filter { it.selected }.map { it.parsed })
            }
        },
        style = GlassStyle.Obsidian,
        contentPadding = PaddingValues(vertical = 13.dp),
        modifier = Modifier.fillMaxWidth().testTag("batch_import_save_btn")
    ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = OnInk, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            if (!finished) "Esperando lectura…" else "Guardar $selectedCount movimiento(s)",
            color = OnInk,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CompactSheetField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
    testTag: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceChip)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!prefix.isNullOrBlank()) {
            Text(prefix, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
            Spacer(Modifier.width(6.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = TextStyle(color = InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(InkPrimary),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = InkSecondary.copy(alpha = 0.6f), fontSize = 12.5.sp)
                }
                inner()
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
    }
}
