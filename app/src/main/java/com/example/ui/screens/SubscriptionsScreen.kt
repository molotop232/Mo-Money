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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.data.SubscriptionItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.SubscriptionCatalog
import com.example.ui.components.SubscriptionLogoBadge
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SurfaceChip
import java.util.Calendar
import java.util.Locale

@Composable
fun SubscriptionsScreen(
    state: MoMoneyState,
    onAddClick: (defaultBillingDay: Int) -> Unit,
    onEditClick: (subId: String) -> Unit,
    onPayClick: (subId: String, yearMonth: String) -> Unit,
    onToggleActive: (subId: String) -> Unit,
    onDeleteClick: (subId: String) -> Unit
) {
    var viewMode by remember { mutableStateOf("calendar") }
    var categoryFilter by remember { mutableStateOf("all") }

    val initParts = MoMoneyCalculations.todayIso().split("-")
    var year by remember { mutableIntStateOf(initParts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()) }
    var month by remember { mutableIntStateOf((initParts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1) }
    var selectedDay by remember { mutableIntStateOf(initParts.getOrNull(2)?.toIntOrNull() ?: MoMoneyCalculations.currentDayOfMonth()) }

    val yearMonth = SubscriptionCatalog.yearMonthKey(year, month)

    fun shiftMonth(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 0) {
            m = 11; y--
        } else if (m > 11) {
            m = 0; y++
        }
        year = y
        month = m
        val maxDay = Calendar.getInstance().apply { set(y, m, 1, 12, 0, 0) }
            .getActualMaximum(Calendar.DAY_OF_MONTH)
        selectedDay = selectedDay.coerceIn(1, maxDay)
    }

    fun jumpToToday() {
        val parts = MoMoneyCalculations.todayIso().split("-")
        year = parts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()
        month = (parts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1
        selectedDay = parts.getOrNull(2)?.toIntOrNull() ?: MoMoneyCalculations.currentDayOfMonth()
    }

    val filteredAll = remember(state.subscriptions, categoryFilter) {
        state.subscriptions
            .filter { SubscriptionCatalog.matchesFilter(it, categoryFilter) }
            .sortedBy { it.billingDay }
    }

    val monthSubs = remember(filteredAll, month) {
        filteredAll.filter { SubscriptionCatalog.isDueInMonth(it, month) }
    }

    val monthTotal = remember(monthSubs) { monthSubs.sumOf { it.amount } }
    val paidCount = remember(monthSubs, year, month) { monthSubs.count { SubscriptionCatalog.isPaidInMonth(it, year, month) } }
    val pendingTotal = remember(monthSubs, year, month) {
        monthSubs.filter { !SubscriptionCatalog.isPaidInMonth(it, year, month) }.sumOf { it.amount }
    }

    val byDay = remember(monthSubs, year, month) {
        monthSubs.groupBy { SubscriptionCatalog.clampedDayForMonth(it, year, month) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Summary Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Total del mes", fontSize = 11.5.sp, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = MoMoneyCalculations.formatMoney(state, monthTotal, showCents = true),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1
                )
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Por pagar", fontSize = 11.5.sp, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = MoMoneyCalculations.formatMoney(state, pendingTotal, showCents = true),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (pendingTotal <= 0.01) PositiveGreen else AlertRed,
                    maxLines = 1
                )
            }
        }

        // Status pill + Add CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (monthSubs.isNotEmpty() && paidCount == monthSubs.size) PositiveGreenBg else SurfaceChip
            ) {
                Text(
                    text = if (monthSubs.isEmpty()) "Sin pagos este mes"
                    else "$paidCount de ${monthSubs.size} pagadas",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (monthSubs.isNotEmpty() && paidCount == monthSubs.size) PositiveGreen else InkPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            LiquidGlassButton(
                onClick = { onAddClick(selectedDay) },
                style = GlassStyle.Obsidian,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                modifier = Modifier.testTag("add_subscription_btn")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(15.dp))
                Text(" Agregar", color = OnInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // View mode switcher: Calendario / Lista
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                .padding(4.dp)
        ) {
            listOf("calendar" to "Calendario", "list" to "Lista").forEach { (k, label) ->
                val active = viewMode == k
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian)
                            else Modifier.clip(CircleShape)
                        )
                        .clickable { viewMode = k }
                        .padding(vertical = 8.dp)
                        .testTag("subs_view_$k"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) OnInk else InkSecondary
                    )
                }
            }
        }

        // Category filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubscriptionCatalog.CATEGORIES.forEach { (key, label) ->
                val active = categoryFilter == key
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(
                            if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian)
                            else Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                        )
                        .clickable { categoryFilter = key }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("subs_filter_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (active) OnInk else InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        if (viewMode == "calendar") {
            SubscriptionsCalendarSection(
                state = state,
                year = year,
                month = month,
                selectedDay = selectedDay,
                yearMonth = yearMonth,
                byDay = byDay,
                monthSubs = monthSubs,
                onShiftMonth = ::shiftMonth,
                onJumpToToday = ::jumpToToday,
                onSelectDay = { selectedDay = it },
                onAddForDay = onAddClick,
                onEditClick = onEditClick,
                onPayClick = { id -> onPayClick(id, yearMonth) },
                onToggleActive = onToggleActive,
                onDeleteClick = onDeleteClick
            )
        } else {
            SubscriptionsListSection(
                state = state,
                year = year,
                month = month,
                subs = filteredAll,
                onEditClick = onEditClick,
                onPayClick = { id -> onPayClick(id, yearMonth) },
                onToggleActive = onToggleActive,
                onDeleteClick = onDeleteClick,
                onAddClick = { onAddClick(selectedDay) }
            )
        }
    }
}

@Composable
private fun SubscriptionsCalendarSection(
    state: MoMoneyState,
    year: Int,
    month: Int,
    selectedDay: Int,
    yearMonth: String,
    byDay: Map<Int, List<SubscriptionItem>>,
    monthSubs: List<SubscriptionItem>,
    onShiftMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onAddForDay: (Int) -> Unit,
    onEditClick: (String) -> Unit,
    onPayClick: (String) -> Unit,
    onToggleActive: (String) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    val cal = remember(year, month) {
        Calendar.getInstance().apply { set(year, month, 1, 12, 0, 0) }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday-first
    val totalCells = startOffset + daysInMonth
    val rowsCount = (totalCells + 6) / 7
    val selectedIso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, selectedDay)
    val selectedSubs = byDay[selectedDay].orEmpty()

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        // Month navigation header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassButton(
                onClick = { onShiftMonth(-1) },
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.testTag("subs_cal_prev_month")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mes anterior", tint = InkPrimary, modifier = Modifier.size(18.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${MoMoneyCalculations.MONTHS_ES[month]} $year",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = "${monthSubs.size} ${if (monthSubs.size == 1) "servicio" else "servicios"} programados",
                    fontSize = 10.5.sp,
                    color = InkSecondary
                )
            }
            LiquidGlassButton(
                onClick = { onShiftMonth(1) },
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.testTag("subs_cal_next_month")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mes siguiente", tint = InkPrimary, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassButton(
                onClick = onJumpToToday,
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Hoy", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendChip(PositiveEmerald, "Pagado")
                LegendChip(AlertRed, "Vencido")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do").forEach { d ->
                Text(
                    text = d,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 7-column calendar grid displaying brand logos / icons directly on due dates!
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until rowsCount) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - startOffset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(Modifier.weight(1f).height(62.dp))
                        } else {
                            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                            val daySubs = byDay[dayNum].orEmpty()
                            val isSel = dayNum == selectedDay
                            val isToday = iso == MoMoneyCalculations.todayIso()
                            val hasOverdue = daySubs.any { SubscriptionCatalog.dueStatus(it, year, month).second }
                            val allPaid = daySubs.isNotEmpty() && daySubs.all { SubscriptionCatalog.isPaidInMonth(it, year, month) }

                            val cellBg = when {
                                isSel -> InkPrimary
                                hasOverdue -> AlertRedBg.copy(alpha = if (IsDarkMode) 0.72f else 0.85f)
                                allPaid -> PositiveGreenBg.copy(alpha = if (IsDarkMode) 0.45f else 0.60f)
                                isToday -> SurfaceChip
                                daySubs.isNotEmpty() -> SurfaceChip.copy(alpha = if (IsDarkMode) 0.72f else 0.78f)
                                else -> SurfaceChip.copy(alpha = if (IsDarkMode) 0.28f else 0.30f)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cellBg)
                                    .then(
                                        when {
                                            hasOverdue && !isSel -> Modifier.border(1.2.dp, AlertRed.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                            isToday && !isSel -> Modifier.border(1.2.dp, InkPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onSelectDay(dayNum) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("subs_day_$dayNum"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) OnInk else if (hasOverdue) AlertRed else InkPrimary
                                )

                                if (daySubs.isNotEmpty()) {
                                    when (daySubs.size) {
                                        1 -> {
                                            val s = daySubs.first()
                                            val paid = SubscriptionCatalog.isPaidInMonth(s, year, month)
                                            SubscriptionLogoBadge(
                                                providerKey = s.providerKey,
                                                name = s.name,
                                                colorHex = s.colorHex,
                                                size = 24.dp,
                                                isPaid = paid,
                                                showPaidCheck = paid,
                                                dimWhenPaid = true
                                            )
                                        }
                                        2 -> {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                daySubs.forEach { s ->
                                                    val paid = SubscriptionCatalog.isPaidInMonth(s, year, month)
                                                    SubscriptionLogoBadge(
                                                        providerKey = s.providerKey,
                                                        name = s.name,
                                                        colorHex = s.colorHex,
                                                        size = 18.dp,
                                                        isPaid = paid,
                                                        showPaidCheck = paid,
                                                        dimWhenPaid = true
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    daySubs.take(2).forEach { s ->
                                                        val paid = SubscriptionCatalog.isPaidInMonth(s, year, month)
                                                        SubscriptionLogoBadge(
                                                            providerKey = s.providerKey,
                                                            name = s.name,
                                                            colorHex = s.colorHex,
                                                            size = 16.dp,
                                                            isPaid = paid,
                                                            dimWhenPaid = true
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "+${daySubs.size - 2}",
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSel) OnInk else InkSecondary,
                                                    lineHeight = 8.sp
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(1.dp))
                                } else {
                                    Spacer(Modifier.height(22.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Selected Date Detail Card
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = MoMoneyCalculations.formatFullDateEs(selectedIso),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (selectedSubs.isEmpty()) "Sin suscripciones este día"
                    else "${selectedSubs.size} ${if (selectedSubs.size == 1) "pago programado" else "pagos programados"}",
                    fontSize = 11.sp,
                    color = InkSecondary
                )
            }
            LiquidGlassButton(
                onClick = { onAddForDay(selectedDay) },
                style = GlassStyle.Obsidian,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("subs_add_for_day")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                Text(" Día $selectedDay", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (selectedSubs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            selectedSubs.forEachIndexed { idx, sub ->
                if (idx > 0) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Spacer(Modifier.height(10.dp))
                }
                SubscriptionRowCardContent(
                    state = state,
                    sub = sub,
                    year = year,
                    month = month,
                    onEditClick = { onEditClick(sub.id) },
                    onPayClick = { onPayClick(sub.id) },
                    onToggleActive = { onToggleActive(sub.id) },
                    onDeleteClick = { onDeleteClick(sub.id) }
                )
            }
        }
    }

    // Monthly Timeline (tap any row to jump directly to its calendar day)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.EventRepeat, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = "Pagos de ${MoMoneyCalculations.MONTHS_ES[month]}",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
        }
        Spacer(Modifier.height(8.dp))
        if (monthSubs.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Subscriptions, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(28.dp))
                Text(
                    "No hay pagos en esta categoría.",
                    fontSize = 12.5.sp,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            monthSubs.sortedBy { SubscriptionCatalog.clampedDayForMonth(it, year, month) }.forEachIndexed { idx, sub ->
                if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.05f))
                val day = SubscriptionCatalog.clampedDayForMonth(sub, year, month)
                val (statusLabel, isOverdue, isPaid) = SubscriptionCatalog.dueStatus(sub, year, month)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDay(day) }
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SubscriptionLogoBadge(
                            providerKey = sub.providerKey,
                            name = sub.name,
                            colorHex = sub.colorHex,
                            size = 34.dp,
                            isPaid = isPaid,
                            showPaidCheck = isPaid,
                            dimWhenPaid = true
                        )
                        Column {
                            Text(
                                text = sub.name,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Día $day · ${SubscriptionCatalog.categoryLabel(sub.category)} · $statusLabel",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    isPaid -> PositiveGreen
                                    isOverdue -> AlertRed
                                    else -> InkSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = MoMoneyCalculations.formatMoney(state, sub.amount, showCents = true),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) InkSecondary else InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionsListSection(
    state: MoMoneyState,
    year: Int,
    month: Int,
    subs: List<SubscriptionItem>,
    onEditClick: (String) -> Unit,
    onPayClick: (String) -> Unit,
    onToggleActive: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onAddClick: () -> Unit
) {
    if (subs.isEmpty()) {
        GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Subscriptions, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(32.dp))
                Text("Aún no tienes suscripciones en esta categoría.", fontSize = 13.sp, color = InkSecondary, textAlign = TextAlign.Center)
                LiquidGlassButton(
                    onClick = onAddClick,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("+ Agregar suscripción", color = OnInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    } else {
        subs.forEach { sub ->
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                SubscriptionRowCardContent(
                    state = state,
                    sub = sub,
                    year = year,
                    month = month,
                    onEditClick = { onEditClick(sub.id) },
                    onPayClick = { onPayClick(sub.id) },
                    onToggleActive = { onToggleActive(sub.id) },
                    onDeleteClick = { onDeleteClick(sub.id) }
                )
            }
        }
    }
}

@Composable
private fun SubscriptionRowCardContent(
    state: MoMoneyState,
    sub: SubscriptionItem,
    year: Int,
    month: Int,
    onEditClick: () -> Unit,
    onPayClick: () -> Unit,
    onToggleActive: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val (rawStatusLabel, isOverdue, isPaid) = SubscriptionCatalog.dueStatus(sub, year, month)
    val statusLabel = if (!sub.active) "Pausada" else rawStatusLabel
    val nextDateLabel = remember(sub.billingDay, sub.billingCycle, sub.billingMonth, sub.paidMonths, sub.active) {
        if (sub.active) MoMoneyCalculations.formatDateLabelEs(MoMoneyCalculations.nextBillingDateISO(sub)) else ""
    }
    val cycleLabel = if (sub.billingCycle == "yearly") {
        "Anual (${MoMoneyCalculations.MONTHS_SHORT_ES.getOrElse(sub.billingMonth - 1) { "" }})"
    } else {
        "Día ${sub.billingDay}/mes"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                SubscriptionLogoBadge(
                    providerKey = sub.providerKey,
                    name = sub.name,
                    colorHex = sub.colorHex,
                    size = 42.dp,
                    isPaid = isPaid,
                    showPaidCheck = isPaid,
                    dimWhenPaid = false
                )
                Column {
                    Text(
                        text = sub.name,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${SubscriptionCatalog.categoryLabel(sub.category)} · $cycleLabel",
                        fontSize = 11.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (nextDateLabel.isNotBlank() && !isPaid) {
                        Text(
                            text = "Próximo cobro: $nextDateLabel",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkSecondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (sub.note.isNotBlank()) {
                        Text(
                            text = sub.note,
                            fontSize = 10.5.sp,
                            color = InkSecondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoMoneyCalculations.formatMoney(state, sub.amount, showCents = true),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = CircleShape,
                    color = when {
                        isPaid -> PositiveGreenBg
                        isOverdue -> AlertRedBg
                        else -> SurfaceChip
                    }
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isPaid -> PositiveGreen
                            isOverdue -> AlertRed
                            else -> InkSecondary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!sub.active) {
                LiquidGlassButton(
                    onClick = onToggleActive,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reactivar", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            } else if (isPaid) {
                GlassCompactTile(
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    shape = CircleShape,
                    onClick = onPayClick,
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pagado", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
                    }
                }
            } else {
                LiquidGlassButton(
                    onClick = onPayClick,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cobrar ahora", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }

            IconButton(
                onClick = onToggleActive,
                modifier = Modifier.testTag("subs_toggle_${sub.id}")
            ) {
                Icon(
                    imageVector = if (sub.active) Icons.Outlined.PauseCircleOutline else Icons.Outlined.PlayCircleOutline,
                    contentDescription = if (sub.active) "Pausar suscripción" else "Reactivar suscripción",
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("subs_edit_${sub.id}")
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = "Editar suscripción", tint = InkPrimary, modifier = Modifier.size(17.dp))
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("subs_delete_${sub.id}")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar suscripción", tint = InkSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
    }
}
