package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.GlassBgCompact
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.ui.components.CategoryIconBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.categoryIconVector
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BudgetsScreen(
    state: MoMoneyState,
    onSelectBudget: (String) -> Unit,
    onEditBudget: (String) -> Unit,
    onEditAllBudgets: () -> Unit,
    onRebalance: (fromKey: String, toKey: String, amountUsd: Double) -> Unit,
    onChangeMonth: (Int) -> Unit = {},
    onTxClick: (Long) -> Unit = {},
    onQuickAddCategory: (String) -> Unit = {}
) {
    val activeYm = state.resolvedBudgetMonth()
    val prevYm = MoMoneyCalculations.shiftYearMonth(activeYm, -1)
    val stats = remember(state.transactions, state.budgetLimits, state.subscriptions, state.customCategories, state.currency, state.exchangeRate, activeYm) {
        MoMoneyCalculations.getBudgetStats(state, yearMonth = activeYm)
    }
    val prevStats = remember(state.transactions, state.budgetLimits, state.subscriptions, state.customCategories, state.currency, state.exchangeRate, prevYm) {
        MoMoneyCalculations.getBudgetStats(state, yearMonth = prevYm)
    }
    val selected = stats.items.firstOrNull { it.info.id == state.selectedBudgetKey } ?: stats.items.first()
    val selectedCategoryTxs = remember(state.transactions, selected.info.id, activeYm) {
        state.transactions.filter {
            it.cat == selected.info.id &&
                it.amount < 0 &&
                it.resolvedType() != "transfer" &&
                it.dateISO.startsWith(activeYm)
        }
    }
    val ymParts = activeYm.split("-")
    val ymYear = ymParts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()
    val ymMonth0 = ((ymParts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1).coerceIn(0, 11)
    val pendingSubsForCat = remember(state.subscriptions, state.transactions, selected.info.id, ymYear, ymMonth0) {
        if (selected.info.id == "suscripciones") {
            MoMoneyCalculations.pendingSubscriptionsForMonth(state, ymYear, ymMonth0)
        } else emptyList()
    }
    val prevShort = MoMoneyCalculations.monthShortLabelEs(prevYm)
    val prevSpent = prevStats.totalSpent
    val spentDeltaText = when {
        prevSpent <= 0.01 && stats.totalSpent <= 0.01 -> "Sin gastos en $prevShort"
        prevSpent <= 0.01 -> "Sin datos en $prevShort"
        else -> {
            val diffPct = (((stats.totalSpent - prevSpent) / prevSpent) * 100.0).roundToInt()
            val sign = if (diffPct > 0) "+" else ""
            "$sign$diffPct% vs $prevShort"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MonthSwitcherBar(
            yearMonth = activeYm,
            deltaLabel = spentDeltaText,
            deltaIsPositiveGood = stats.totalSpent <= prevSpent,
            prevTag = "budget_prev_month",
            nextTag = "budget_next_month",
            onChangeMonth = onChangeMonth
        )

        // Hero remaining + Edit All
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("Aún libre", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                Text(
                    text = MoMoneyCalculations.formatUiMoney(state, stats.totalRemaining),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.4).sp,
                    color = InkPrimary
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassButton(
                    onClick = onEditAllBudgets,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("edit_all_budgets_btn")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = OnInk, modifier = Modifier.size(13.dp))
                    Text(" Editar límites", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "${MoMoneyCalculations.formatUiMoney(state, stats.perDay)} al día",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary
                )
            }
        }

        // Intelligent Expense Forecast & Pace Banner
        val todayIso = MoMoneyCalculations.todayIso()
        val currentDay = todayIso.drop(8).take(2).toIntOrNull() ?: 25
        val maxDays = MoMoneyCalculations.daysInYearMonth(activeYm)
        val monthPacePct = ((currentDay.toDouble() / maxDays.toDouble()) * 100.0).roundToInt()
        val spentPct = if (stats.totalLimit > 0) ((stats.totalSpent / stats.totalLimit) * 100.0).roundToInt() else 0
        val projectedEndMonthSpent = if (currentDay > 0) (stats.totalSpent / currentDay) * maxDays else stats.totalSpent
        val isPaceFast = spentPct > monthPacePct + 10
        val forecastAlertTitle = if (projectedEndMonthSpent > stats.totalLimit && stats.totalLimit > 0) {
            "Alerta: Al ritmo actual excederás tu presupuesto por ${MoMoneyCalculations.formatUiMoney(state, projectedEndMonthSpent - stats.totalLimit)}."
        } else {
            "Ritmo saludable: A este paso terminarás el mes con ${MoMoneyCalculations.formatUiMoney(state, (stats.totalLimit - projectedEndMonthSpent).coerceAtLeast(0.0))} libres."
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            backgroundColor = if (isPaceFast) AlertRedBg.copy(alpha = 0.5f) else PositiveGreenBg.copy(alpha = 0.4f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPaceFast) AlertRedBg else PositiveGreenBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPaceFast) categoryIconVector("trend") else categoryIconVector("shield"),
                        contentDescription = null,
                        tint = if (isPaceFast) AlertRed else PositiveGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pronóstico y ritmo de gasto (Día $currentDay/$maxDays)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = forecastAlertTitle,
                        fontSize = 11.5.sp,
                        color = InkSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Liquid-Wave Columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            stats.items.forEach { item ->
                val fillFraction = (item.pct / 100.0 * 0.78).coerceIn(0.18, 0.92).toFloat()
                val isSelected = state.selectedBudgetKey == item.info.id
                val topColor = if (item.isOver) Color(0xFFE15B64) else Color(0xFF55555D)
                val botColor = if (item.isOver) Color(0xFFA84750) else Color(0xFF9C9AA3)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectBudget(item.info.id) }
                        .testTag("budget_col_${item.info.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                            .clip(CircleShape)
                            .background(if (IsDarkMode) TrackBg else Color(0xFFFDF0E6).copy(alpha = 0.75f))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) InkPrimary.copy(alpha = 0.55f) else GlassBorder,
                                shape = CircleShape
                            )
                    ) {
                        val colHeight = maxHeight
                        val liquidTop = colHeight * (1f - fillFraction)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val surfaceY = h * (1f - fillFraction)
                            val wavePath = Path().apply {
                                moveTo(0f, surfaceY)
                                val steps = 20
                                for (s in 0..steps) {
                                    val x = (s.toFloat() / steps) * w
                                    val y = surfaceY + sin((s.toFloat() / steps) * 2f * PI.toFloat() + wavePhase) * 8f
                                    lineTo(x, y)
                                }
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = wavePath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(topColor, botColor),
                                    startY = surfaceY,
                                    endY = h
                                )
                            )
                        }

                        // Limit Pill floating at wave surface
                        Surface(
                            shape = CircleShape,
                            color = InkPrimary,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (liquidTop - 18.dp).coerceIn(12.dp, colHeight - 58.dp))
                        ) {
                            Text(
                                text = MoMoneyCalculations.formatUiMoney(state, item.limit),
                                color = OnInk,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        // Bottom icon badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                                .size(28.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceChip),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconVector(item.info.iconName),
                                contentDescription = item.info.label,
                                tint = InkPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = item.info.shortLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (item.isOver) {
                                "${MoMoneyCalculations.formatUiMoney(state, abs(item.left))} exc."
                            } else {
                                "${MoMoneyCalculations.formatUiMoney(state, item.left)} lib."
                            },
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.isOver) AlertRed else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Rebalance Banner or All Clear
        if (stats.overItem != null && stats.donorItem != null) {
            val over = stats.overItem
            val donor = stats.donorItem
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AlertRedBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIconVector(over.info.iconName), contentDescription = null, tint = AlertRed, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${over.info.label} está excedido", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text(
                                "¿Mover ${MoMoneyCalculations.formatMoney(state, stats.moveAmount)} desde ${donor.info.label}?",
                                fontSize = 12.sp,
                                color = InkSecondary
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    LiquidGlassButton(
                        onClick = { onRebalance(donor.info.id, over.info.id, stats.moveAmount) },
                        style = GlassStyle.Obsidian,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("rebalance_budget_btn")
                    ) {
                        Text(
                            text = "Mover",
                            color = OnInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PositiveGreenBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        "Todas las categorías están dentro de su presupuesto.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PositiveGreen
                    )
                }
            }
        }

        // Selected Category Card + Monthly Transaction History
        GlassCard(modifier = Modifier.fillMaxWidth().testTag("budget_selected_history_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconBox(selected.info, size = 38.dp, iconSize = 18.dp)
                    Column {
                        Text(selected.info.label, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text(
                            "${MoMoneyCalculations.formatUiMoney(state, selected.spent)} gastados de ${MoMoneyCalculations.formatUiMoney(state, selected.limit)}",
                            fontSize = 11.5.sp,
                            color = InkSecondary
                        )
                    }
                }
                GlassPillButton("Editar", { onEditBudget(selected.info.id) }, modifier = Modifier.testTag("edit_selected_budget_btn"))
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = InkPrimary.copy(alpha = 0.08f))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historial en ${MoMoneyCalculations.monthLabelEs(activeYm)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkSecondary
                )
                Text(
                    text = "${selectedCategoryTxs.size + pendingSubsForCat.size} mov.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary
                )
            }
            Spacer(Modifier.height(6.dp))

            if (selectedCategoryTxs.isEmpty() && pendingSubsForCat.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sin gastos registrados este mes.",
                        fontSize = 12.sp,
                        color = InkSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPillButton("Registrar", { onQuickAddCategory(selected.info.id) })
                }
            } else {
                selectedCategoryTxs.forEachIndexed { idx, tx ->
                    if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTxClick(tx.id) }
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                            .testTag("budget_history_tx_${tx.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${MoMoneyCalculations.formatDateLabelEs(tx.dateISO)} · ${tx.account}",
                                fontSize = 11.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = MoMoneyCalculations.formatUiMoney(state, tx.amount, showCents = true),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }
                pendingSubsForCat.forEach { sub ->
                    HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sub.name} (programada)", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                            Text("Día ${sub.billingDay} · ${sub.account}", fontSize = 10.5.sp, color = InkSecondary)
                        }
                        Text(
                            text = MoMoneyCalculations.formatUiMoney(state, -sub.amount, showCents = true),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FlowScreen(
    state: MoMoneyState,
    onSelectFlowKey: (String) -> Unit,
    onChangeMonth: (Int) -> Unit = {}
) {
    val activeYm = state.resolvedFlowMonth()
    val prevYm = MoMoneyCalculations.shiftYearMonth(activeYm, -1)
    val flow = remember(state.transactions, state.sankeyAllocations, state.subscriptions, state.customCategories, state.currency, state.exchangeRate, activeYm) {
        MoMoneyCalculations.getFlowStats(state, yearMonth = activeYm)
    }
    val prevFlow = remember(state.transactions, state.sankeyAllocations, state.subscriptions, state.customCategories, state.currency, state.exchangeRate, prevYm) {
        MoMoneyCalculations.getFlowStats(state, yearMonth = prevYm)
    }
    val prevShort = MoMoneyCalculations.monthShortLabelEs(prevYm)
    val hasPrevTxs = remember(state.transactions, prevYm) {
        state.transactions.any { it.dateISO.startsWith(prevYm) }
    }
    val flowDeltaText = if (!hasPrevTxs) {
        "Sin datos en $prevShort"
    } else {
        val prevIn = prevFlow.totalIn.coerceAtLeast(1.0)
        val pct = (((flow.totalIn - prevFlow.totalIn) / prevIn) * 100.0).roundToInt()
        val sign = if (pct > 0) "+" else ""
        "$sign$pct% ingr. vs $prevShort"
    }

    val totalIn = flow.totalIn.coerceAtLeast(1.0)
    val selectedKey = state.selectedFlowKey
    val selCat = MoMoneyCategories.get(selectedKey)
    val selVal = flow.outputs[selectedKey] ?: 0.0
    val selPct = ((selVal / totalIn) * 100.0).roundToInt()
    val selTxs = remember(state.transactions, selectedKey, activeYm) {
        state.transactions.filter {
            it.cat == selectedKey && it.amount < 0 && it.resolvedType() != "transfer" && it.dateISO.startsWith(activeYm)
        }
    }
    val ymParts = activeYm.split("-")
    val ymYear = ymParts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()
    val ymMonth0 = ((ymParts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1).coerceIn(0, 11)
    val pendingSubsForFlow = remember(state.subscriptions, state.transactions, selectedKey, ymYear, ymMonth0) {
        if (selectedKey == "suscripciones") MoMoneyCalculations.pendingSubscriptionsForMonth(state, ymYear, ymMonth0)
        else emptyList()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sankeyDash")
    val dashPhase by infiniteTransition.animateFloat(
        initialValue = 24f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "dashPhase"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MonthSwitcherBar(
            yearMonth = activeYm,
            deltaLabel = flowDeltaText,
            deltaIsPositiveGood = !hasPrevTxs || flow.totalIn >= prevFlow.totalIn,
            prevTag = "flow_prev_month",
            nextTag = "flow_next_month",
            onChangeMonth = onChangeMonth
        )

        // Sankey Flow Diagram
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = GlassBgCompact,
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Salario", fontSize = 10.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                    Text(MoMoneyCalculations.formatUiMoney(state, flow.salario), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Extra", fontSize = 10.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                    Text(MoMoneyCalculations.formatUiMoney(state, flow.estudio), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(196.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedKey, flow) {
                            detectTapGestures { offset ->
                                if (offset.y > size.height * 0.42f) {
                                    val idx = ((offset.x / size.width) * MoMoneyCategories.FLOW_KEYS.size)
                                        .toInt()
                                        .coerceIn(0, MoMoneyCategories.FLOW_KEYS.lastIndex)
                                    onSelectFlowKey(MoMoneyCategories.FLOW_KEYS[idx])
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.36f
                    val botY = h - 4f
                    val pad = 8f
                    val usableW = w - pad * 2f
                    val salW = ((flow.salario / totalIn) * (usableW - 14f)).toFloat().coerceIn(40f, usableW - 54f)

                    // Left Income ribbon (Salario)
                    val salPath = Path().apply {
                        moveTo(pad, 6f)
                        cubicTo(pad, midY * 0.55f, pad + 24f, midY * 0.65f, pad + 24f, midY - 14f)
                        lineTo(pad + salW, midY - 14f)
                        cubicTo(pad + salW, midY * 0.65f, pad + salW, midY * 0.5f, pad + salW, 6f)
                        close()
                    }
                    drawPath(salPath, Color(0x6BA48868))

                    // Right Income ribbon (Extra)
                    val estPath = Path().apply {
                        moveTo(pad + salW + 10f, 6f)
                        cubicTo(pad + salW + 10f, midY * 0.55f, pad + salW + 16f, midY * 0.65f, pad + salW + 16f, midY - 14f)
                        lineTo(w - pad - 12f, midY - 14f)
                        cubicTo(w - pad - 12f, midY * 0.65f, w - pad, midY * 0.5f, w - pad, 6f)
                        close()
                    }
                    drawPath(estPath, Color(0x52A48868))

                    // 9 Output ribbons
                    val gap = 4f
                    val rawTotal = MoMoneyCategories.FLOW_KEYS.sumOf { maxOf(60.0, flow.outputs[it] ?: 0.0) }
                    var curX = pad
                    val bandCount = MoMoneyCategories.FLOW_KEYS.size
                    val topBarStart = 20f
                    val topBarW = w - 40f

                    MoMoneyCategories.FLOW_KEYS.forEachIndexed { idx, key ->
                        val v = flow.outputs[key] ?: 0.0
                        val bw = ((maxOf(60.0, v) / rawTotal) * (usableW - gap * (bandCount - 1))).toFloat().coerceAtLeast(10f)
                        val bx = curX
                        val bcx = bx + bw / 2f
                        curX += bw + gap

                        val topS = topBarStart + (idx.toFloat() / bandCount) * topBarW
                        val topE = topS + (topBarW / bandCount) - 3f
                        val topMid = (topS + topE) / 2f
                        val isSel = key == selectedKey

                        val ribbon = Path().apply {
                            moveTo(topS, midY + 14f)
                            cubicTo(topS, h * 0.68f, bx, h * 0.66f, bx, botY)
                            lineTo(bx + bw, botY)
                            cubicTo(bx + bw, h * 0.66f, topE, h * 0.68f, topE, midY + 14f)
                            close()
                        }
                        drawPath(ribbon, if (isSel) InkPrimary else Color(0x57B08A80))

                        val flowLine = Path().apply {
                            moveTo(topMid, midY + 16f)
                            cubicTo(topMid, h * 0.68f, bcx, h * 0.66f, bcx, botY - 4f)
                        }
                        drawPath(
                            path = flowLine,
                            color = if (isSel) OnInk.copy(alpha = 0.85f) else InkPrimary.copy(alpha = 0.22f),
                            style = Stroke(
                                width = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 14f), dashPhase)
                            )
                        )
                    }

                    // Center obsidian bar
                    drawRoundRect(
                        color = InkPrimary,
                        topLeft = Offset(topBarStart, midY - 18f),
                        size = Size(topBarW, 38f),
                        cornerRadius = CornerRadius(19f, 19f)
                    )
                }

                // Centered obsidian pill text overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = CircleShape, color = InkPrimary) {
                        Text(
                            text = "Ingresaron ${MoMoneyCalculations.formatUiMoney(state, flow.totalIn)}",
                            color = OnInk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 3-Column Destination Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MoMoneyCategories.FLOW_KEYS.chunked(3).forEach { rowKeys ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowKeys.forEach { key ->
                        val cat = MoMoneyCategories.get(key)
                        val isSel = key == selectedKey
                        GlassCompactTile(
                            modifier = Modifier.weight(1f).testTag("flow_tile_$key"),
                            selected = isSel,
                            onClick = { onSelectFlowKey(key) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(cat.color))
                                Text(cat.shortLabel, fontSize = 10.sp, color = InkSecondary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = MoMoneyCalculations.formatUiMoney(state, flow.outputs[key] ?: 0.0),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                    repeat(3 - rowKeys.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Selected Destination Details
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(selCat.label, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text("$selPct% de lo ingresado", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(InkPrimary.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(((selPct * 2) / 100f).coerceIn(0.02f, 1f))
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(selCat.color)
                )
            }
            Spacer(Modifier.height(10.dp))
            if (selTxs.isEmpty() && pendingSubsForFlow.isEmpty()) {
                Text(
                    "Asignación mensual de ${MoMoneyCalculations.formatUiMoney(state, selVal)}.",
                    fontSize = 12.5.sp,
                    color = InkSecondary
                )
            } else {
                selTxs.forEachIndexed { idx, tx ->
                    if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tx.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkPrimary)
                        Text(MoMoneyCalculations.formatUiMoney(state, abs(tx.amount)), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    }
                }
                pendingSubsForFlow.forEachIndexed { idx, sub ->
                    if (idx > 0 || selTxs.isNotEmpty()) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${sub.name} (programada)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                        Text(MoMoneyCalculations.formatUiMoney(state, sub.amount), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthSwitcherBar(
    yearMonth: String,
    deltaLabel: String,
    deltaIsPositiveGood: Boolean,
    prevTag: String,
    nextTag: String,
    onChangeMonth: (Int) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LiquidGlassButton(
                onClick = { onChangeMonth(-1) },
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.minimumInteractiveComponentSize().testTag(prevTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Mes anterior",
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = MoMoneyCalculations.monthLabelEs(yearMonth),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Surface(
                    shape = CircleShape,
                    color = if (deltaIsPositiveGood) PositiveGreenBg else AlertRedBg
                ) {
                    Text(
                        text = deltaLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (deltaIsPositiveGood) PositiveGreen else AlertRed,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
            LiquidGlassButton(
                onClick = { onChangeMonth(1) },
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.minimumInteractiveComponentSize().testTag(nextTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Mes siguiente",
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
