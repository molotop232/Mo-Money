package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.data.TransactionItem
import com.example.ui.components.CategoryIconBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun ActivityScreen(
    state: MoMoneyState,
    onSearchChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onCatChange: (String) -> Unit,
    onTxClick: (Long) -> Unit,
    onDeleteTx: (Long) -> Unit
) {
    val q = state.activitySearch.trim().lowercase()
    val filtered = state.transactions.filter { tx ->
        if (state.activityType == "expense" && tx.amount >= 0) return@filter false
        if (state.activityType == "income" && tx.amount <= 0) return@filter false
        if (state.activityCat != "all" && tx.cat != state.activityCat) return@filter false
        if (q.isNotEmpty() && !tx.name.lowercase().contains(q) && !MoMoneyCategories.get(tx.cat).label.lowercase().contains(q)) {
            return@filter false
        }
        true
    }.sortedByDescending { it.dateISO + " " + it.time }

    val totalIn = filtered.filter { it.amount > 0 }.sumOf { it.amount }
    val totalOut = filtered.filter { it.amount < 0 }.sumOf { abs(it.amount) }
    val net = totalIn - totalOut
    val grouped = filtered.groupBy { it.dateISO }.toSortedMap(compareByDescending { it })

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                Text("Ingresos", fontSize = 10.5.sp, color = InkSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("+${MoMoneyCalculations.formatMoney(state, totalIn)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PositiveGreen, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 1)
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                Text("Gastos", fontSize = 10.5.sp, color = InkSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("−${MoMoneyCalculations.formatMoney(state, totalOut)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlertRed, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 1)
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                Text("Neto", fontSize = 10.5.sp, color = InkSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(
                    "${if (net >= 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, net)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (net >= 0) PositiveGreen else InkPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        // Search & Filters
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SurfaceChip)
                    .border(1.dp, GlassBorder, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = "Buscar", tint = InkSecondary, modifier = Modifier.size(16.dp))
                BasicTextField(
                    value = state.activitySearch,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f).testTag("activity_search_input"),
                    decorationBox = { inner ->
                        if (state.activitySearch.isEmpty()) {
                            Text("Buscar comercio o concepto...", color = InkSecondary.copy(alpha = 0.7f), fontSize = 13.sp)
                        }
                        inner()
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                    .padding(4.dp)
            ) {
                listOf("all" to "Todos", "expense" to "Gastos", "income" to "Ingresos").forEach { (key, label) ->
                    val active = state.activityType == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Regular, borderWidth = 0.8.dp)
                                else Modifier.clip(CircleShape)
                            )
                            .clickable { onTypeChange(key) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) InkPrimary else InkSecondary)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val allSelected = state.activityCat == "all"
                Surface(
                    onClick = { onCatChange("all") },
                    shape = CircleShape,
                    color = if (allSelected) InkPrimary else SurfaceChip
                ) {
                    Text(
                        "Todas",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allSelected) OnInk else InkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                MoMoneyCategories.activityFilterKeys(state.customCategories).forEach { key ->
                    val cat = MoMoneyCategories.get(key)
                    val active = state.activityCat == key
                    Surface(
                        onClick = { onCatChange(key) },
                        shape = CircleShape,
                        color = if (active) cat.color else SurfaceChip
                    ) {
                        Text(
                            cat.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else InkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Grouped list
        if (grouped.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(28.dp)) {
                Text("No se encontraron movimientos", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text("Prueba cambiando los filtros o la búsqueda.", fontSize = 12.sp, color = InkSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        } else {
            grouped.forEach { (dateISO, items) ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = MoMoneyCalculations.formatDateLabelEs(dateISO),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSecondary,
                        modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                    )
                    items.forEachIndexed { idx, tx ->
                        if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.05f))
                        val cat = MoMoneyCategories.get(tx.cat)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onTxClick(tx.id) }
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryIconBox(cat)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${cat.label} · ${tx.time}", fontSize = 11.sp, color = InkSecondary)
                                }
                            }
                            Text(
                                text = "${if (tx.amount > 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, tx.amount, showCents = true)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.amount > 0) PositiveGreen else InkPrimary
                            )
                            IconButton(onClick = { onDeleteTx(tx.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = InkSecondary, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DayAggregate(
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val net: Double = 0.0,
    val items: List<TransactionItem> = emptyList()
)

@Composable
fun CalendarScreen(
    state: MoMoneyState,
    onChangeMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onRegisterForDate: (String) -> Unit,
    onTxClick: (Long) -> Unit
) {
    val y = state.calYear
    val m = state.calMonth
    val cal = Calendar.getInstance().apply {
        set(y, m, 1, 12, 0, 0)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday-first
    val monthPrefix = String.format(Locale.US, "%04d-%02d", y, m + 1)

    val dayMap = mutableMapOf<String, DayAggregate>()
    var monthIn = 0.0
    var monthOut = 0.0
    state.transactions.forEach { tx ->
        if (tx.dateISO.startsWith(monthPrefix)) {
            val prev = dayMap[tx.dateISO] ?: DayAggregate()
            if (tx.amount > 0) {
                monthIn += tx.amount
                dayMap[tx.dateISO] = prev.copy(income = prev.income + tx.amount, net = prev.net + tx.amount, items = prev.items + tx)
            } else {
                monthOut += abs(tx.amount)
                dayMap[tx.dateISO] = prev.copy(expense = prev.expense + abs(tx.amount), net = prev.net + tx.amount, items = prev.items + tx)
            }
        }
    }

    val loansByDate = state.loans.groupBy { it.dueDate }
    val selAgg = dayMap[state.calSelectedDate] ?: DayAggregate()
    val selLoans = loansByDate[state.calSelectedDate].orEmpty()
    val totalCells = startOffset + daysInMonth
    val rowsCount = (totalCells + 6) / 7

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            // Month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    onClick = { onChangeMonth(-1) },
                    style = GlassStyle.Clear,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("‹", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Text("${MoMoneyCalculations.MONTHS_ES[m]} $y", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                LiquidGlassButton(
                    onClick = { onChangeMonth(1) },
                    style = GlassStyle.Clear,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("›", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Summary pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(PositiveGreenBg).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ingresos", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = PositiveGreen)
                    Text("+${MoMoneyCalculations.formatMoney(state, monthIn)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AlertRedBg).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Gastos", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = AlertRed)
                    Text("−${MoMoneyCalculations.formatMoney(state, monthOut)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(SurfaceChip).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Neto", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                    Text(MoMoneyCalculations.formatMoney(state, monthIn - monthOut), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do").forEach { d ->
                    Text(d, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = InkSecondary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(6.dp))

            // 7-col grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rowsCount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - startOffset + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(Modifier.weight(1f).height(54.dp))
                            } else {
                                val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, dayNum)
                                val info = dayMap[iso]
                                val hasLoanDue = !loansByDate[iso].isNullOrEmpty()
                                val isSel = iso == state.calSelectedDate
                                val isToday = iso == MoMoneyCalculations.todayIso()

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isSel -> InkPrimary
                                                isToday -> SurfaceChip
                                                info != null || hasLoanDue -> SurfaceChip.copy(alpha = 0.72f)
                                                else -> SurfaceChip.copy(alpha = 0.28f)
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSel) Modifier.border(1.5.dp, InkPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)) else Modifier
                                        )
                                        .clickable { onSelectDate(iso) }
                                        .padding(vertical = 5.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) OnInk else InkPrimary
                                    )
                                    if (info != null) {
                                        Text(
                                            text = MoMoneyCalculations.formatCompactMoney(state, info.net),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSel) OnInk else if (info.net > 0) PositiveGreen else AlertRed,
                                            maxLines = 1
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (info.income > 0) Box(Modifier.size(4.dp).clip(CircleShape).background(PositiveEmerald))
                                            if (info.expense > 0) Box(Modifier.size(4.dp).clip(CircleShape).background(AlertRed))
                                            if (hasLoanDue) Box(Modifier.size(4.dp).clip(CircleShape).background(if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5)))
                                        }
                                    } else if (hasLoanDue) {
                                        Text(
                                            text = "Prést.",
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) OnInk else if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
                                        )
                                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5)))
                                    } else {
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Detail Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(MoMoneyCalculations.formatDateLabelEs(state.calSelectedDate), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "In: +${MoMoneyCalculations.formatMoney(state, selAgg.income)} · Out: −${MoMoneyCalculations.formatMoney(state, selAgg.expense)}",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
                LiquidGlassButton(
                    onClick = { onRegisterForDate(state.calSelectedDate) },
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                    Text(" Registrar", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = OnInk)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (selAgg.items.isEmpty()) {
                Text(
                    "Sin movimientos registrados en este día.",
                    fontSize = 12.5.sp,
                    color = InkSecondary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                selAgg.items.forEachIndexed { idx, tx ->
                    if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    val cat = MoMoneyCategories.get(tx.cat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTxClick(tx.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            CategoryIconBox(cat, size = 32.dp, iconSize = 15.dp, cornerRadius = 10.dp)
                            Column {
                                Text(tx.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${cat.label} · ${tx.time}", fontSize = 10.5.sp, color = InkSecondary)
                            }
                        }
                        Text(
                            "${if (tx.amount > 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, tx.amount, showCents = true)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.amount > 0) PositiveGreen else InkPrimary
                        )
                    }
                }
            }

            if (selLoans.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = InkPrimary.copy(alpha = 0.08f))
                Spacer(Modifier.height(8.dp))
                Text("Préstamos en esta fecha", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5))
                Spacer(Modifier.height(4.dp))
                selLoans.forEach { loan ->
                    val isLent = loan.type == "lent"
                    val rem = kotlin.math.max(0.0, loan.amount - loan.paid)
                    val (statusLabel, isOverdue) = MoMoneyCalculations.loanDueStatus(loan)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(loan.person, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text(
                                "${if (isLent) "Me deben" else "Yo debo"} · $statusLabel",
                                fontSize = 10.5.sp,
                                color = if (isOverdue) AlertRed else InkSecondary
                            )
                        }
                        Text(
                            MoMoneyCalculations.formatMoney(state, rem),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (loan.settled) InkSecondary else if (isLent) PositiveGreen else AlertRed
                        )
                    }
                }
            }
        }
    }
}
