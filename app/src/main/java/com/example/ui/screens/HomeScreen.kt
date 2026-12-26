package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppScreen
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.ui.components.CategoryIconBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassStyle
import com.example.ui.components.InteractiveAreaChart
import com.example.ui.components.SpendingDonutChart
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.EverydayBlue
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SavingsRose
import com.example.ui.theme.SurfaceChip
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: MoMoneyState,
    onNavigate: (AppScreen) -> Unit,
    onPeriodChange: (String) -> Unit,
    onTxClick: (Long) -> Unit,
    onInvestedClick: () -> Unit,
    onEditAccounts: () -> Unit = {},
    onTransferAccounts: () -> Unit = {},
    onConfirmRecurring: (String) -> Unit = {},
    onSkipRecurring: (String) -> Unit = {},
    onManageRecurring: () -> Unit = {},
    onBatchImportReceipts: (List<android.net.Uri>) -> Unit = {}
) {
    val batchPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onBatchImportReceipts(uris)
        }
    }
    val pendingRecurring = remember(state.recurringRules) {
        MoMoneyCalculations.pendingRecurringRules(state)
    }
    val total = MoMoneyCalculations.totalWorth(state)
    val monthDelta = remember(state.transactions, state.subscriptions) {
        MoMoneyCalculations.monthNetDelta(state)
    }
    val budget = remember(state.transactions, state.budgetLimits, state.subscriptions, state.customCategories) {
        MoMoneyCalculations.getBudgetStats(state)
    }
    val ahead = remember(state.accounts.everyday, state.aheadHorizon, state.whatIf, state.transactions, state.subscriptions, state.loans) {
        MoMoneyCalculations.buildLookAheadData(state)
    }
    val monthComparison = remember(state.transactions, state.subscriptions, state.customCategories) {
        MoMoneyCalculations.compareMonths(state)
    }
    val spentMap = remember(state.transactions, state.summaryPeriod, state.subscriptions, state.customCategories) {
        MoMoneyCalculations.getSpentByCategory(state, state.summaryPeriod)
    }
    val breakdown = remember(spentMap, state.customCategories) {
        MoMoneyCategories.expenseKeys(state.customCategories)
            .map { MoMoneyCategories.get(it) to (spentMap[it] ?: 0.0) }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
    }
    val grandSpent = remember(breakdown) { breakdown.sumOf { it.second } }
    val topCat = breakdown.firstOrNull()
    val budgetMeterPct = if (budget.totalLimit > 0) {
        min(1f, (budget.totalSpent / budget.totalLimit).toFloat())
    } else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Total Worth Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Todo tu dinero", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                val deltaPositive = monthDelta >= 0.0
                Surface(shape = CircleShape, color = if (deltaPositive) PositiveGreenBg else AlertRedBg) {
                    Text(
                        text = MoMoneyCalculations.formatUiSignedMoney(state, monthDelta),
                        color = if (deltaPositive) PositiveGreen else AlertRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = MoMoneyCalculations.formatUiMoney(state, total, showCents = true),
                fontSize = 35.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.4).sp,
                color = InkPrimary
            )
            InteractiveAreaChart(data = state.worthData, state = state)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tus cuentas",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassPillButton(
                        text = "Transferir",
                        onClick = onTransferAccounts,
                        modifier = Modifier.testTag("home_transfer_accounts_btn")
                    )
                    GlassPillButton(
                        text = "Ajustar",
                        onClick = onEditAccounts,
                        modifier = Modifier.testTag("home_edit_accounts_btn")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val customFunds = state.accounts.customSavingsFunds
            if (customFunds.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountQuickTile(
                        label = "Diario",
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.everyday),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "everyday"),
                        dotColor = EverydayBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppScreen.AHEAD) }
                    )
                    AccountQuickTile(
                        label = state.accounts.savingsName.ifBlank { "Ahorros" },
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.savings),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "savings"),
                        dotColor = SavingsRose,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppScreen.GOALS) }
                    )
                    AccountQuickTile(
                        label = state.accounts.investedName.ifBlank { "Invertido" },
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.invested),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "invested"),
                        dotColor = PositiveEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = onInvestedClick
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountQuickTile(
                        label = "Diario",
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.everyday),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "everyday"),
                        dotColor = EverydayBlue,
                        modifier = Modifier.width(115.dp),
                        onClick = { onNavigate(AppScreen.AHEAD) }
                    )
                    AccountQuickTile(
                        label = state.accounts.savingsName.ifBlank { "Ahorros" },
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.savings),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "savings"),
                        dotColor = SavingsRose,
                        modifier = Modifier.width(115.dp),
                        onClick = { onNavigate(AppScreen.GOALS) }
                    )
                    AccountQuickTile(
                        label = state.accounts.investedName.ifBlank { "Invertido" },
                        value = MoMoneyCalculations.formatUiMoney(state, state.accounts.invested),
                        splitLabel = MoMoneyCalculations.accountSplitLabel(state, "invested"),
                        dotColor = PositiveEmerald,
                        modifier = Modifier.width(115.dp),
                        onClick = onInvestedClick
                    )
                    customFunds.forEach { fund ->
                        AccountQuickTile(
                            label = fund.name,
                            value = MoMoneyCalculations.formatUiMoney(state, fund.amount),
                            dotColor = Color(0xFFF59E0B),
                            modifier = Modifier.width(115.dp),
                            onClick = onEditAccounts
                        )
                    }
                }
            }
        }

        // Pending recurring income/expense 1-tap confirmation banner
        if (pendingRecurring.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth().testTag("home_pending_recurring_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Pendientes por confirmar (${pendingRecurring.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        "Gestionar",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary,
                        modifier = Modifier.clickable(onClick = onManageRecurring).padding(4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingRecurring.take(3).forEach { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceChip)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${if (rule.isIncome) "+" else "−"}${MoMoneyCalculations.formatUiMoney(state, rule.amount)} · Día ${rule.dayOfMonth}",
                                    fontSize = 10.5.sp,
                                    color = if (rule.isIncome) PositiveGreen else InkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { onSkipRecurring(rule.id) },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        "Omitir",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onConfirmRecurring(rule.id) },
                                    shape = CircleShape,
                                    color = InkPrimary,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_recurring_${rule.id}")
                                ) {
                                    Text(
                                        "Registrar",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = com.example.ui.theme.OnInk,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Single prominent quick button for batch Yape / Plin screenshots
        Surface(
            onClick = {
                batchPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            shape = CircleShape,
            color = InkPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("home_import_yape_plin_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Importar capturas Yape / Plin en lote",
                    color = com.example.ui.theme.OnInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Quick sub-view buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassPillButton("Presup.", { onNavigate(AppScreen.BUDGETS) }, Modifier.weight(1f).testTag("home_btn_budgets"))
            GlassPillButton("Flujo", { onNavigate(AppScreen.FLOW) }, Modifier.weight(1f).testTag("home_btn_flow"))
            GlassPillButton("Reportes", { onNavigate(AppScreen.EXPORT) }, Modifier.weight(1f).testTag("home_btn_export"))
            GlassPillButton("Widget", { onNavigate(AppScreen.WIDGET) }, Modifier.weight(1f).testTag("home_btn_widget"), leadingText = "⚡")
        }

        // 2 KPI cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.weight(1f).testTag("kpi_free_to_spend"),
                onClick = { onNavigate(AppScreen.BUDGETS) }
            ) {
                Text("Libre para gastar", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = MoMoneyCalculations.formatUiMoney(state, budget.perDay),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.9).sp,
                        color = InkPrimary
                    )
                    Text(" /día", fontSize = 11.sp, color = InkSecondary, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 3.dp))
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(InkPrimary.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(budgetMeterPct)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(InkPrimary)
                    )
                }
            }

            GlassCard(
                modifier = Modifier.weight(1f).testTag("kpi_tightest_day"),
                onClick = { onNavigate(AppScreen.AHEAD) }
            ) {
                Text("Día más ajustado", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = ahead.minLabel,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.9).sp,
                    color = InkPrimary,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${MoMoneyCalculations.formatUiMoney(state, ahead.minVal)} quedan",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary
                )
            }
        }

        // Month-over-Month Comparison Card
        MonthComparisonCard(state = state, cmp = monthComparison)

        // Spending Summary Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Resumen de gastos", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        text = "${if (state.summaryPeriod == "week") "Esta semana" else "Este mes"} · en vivo",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
                Row(
                    modifier = Modifier
                        .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                        .padding(3.dp)
                ) {
                    PeriodChip("Semana", state.summaryPeriod == "week") { onPeriodChange("week") }
                    PeriodChip("Mes", state.summaryPeriod == "month") { onPeriodChange("month") }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceChip.copy(alpha = if (IsDarkMode) 0.72f else 0.62f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SpendingDonutChart(
                    items = breakdown,
                    totalLabel = MoMoneyCalculations.formatUiMoney(state, grandSpent)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("MAYOR GASTO", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = InkSecondary, letterSpacing = 0.6.sp)
                    Spacer(Modifier.height(4.dp))
                    if (topCat != null) {
                        val (catInfo, amt) = topCat
                        val pct = if (grandSpent > 0) ((amt / grandSpent) * 100).roundToInt() else 0
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoryIconBox(catInfo, size = 24.dp, iconSize = 13.dp, cornerRadius = 8.dp)
                            Text(catInfo.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = MoMoneyCalculations.formatUiMoney(state, amt),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Surface(shape = CircleShape, color = catInfo.bgColor) {
                                Text(
                                    text = "$pct%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = catInfo.color,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    } else {
                        Text("Sin gastos en este periodo", fontSize = 12.sp, color = InkSecondary)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                breakdown.take(4).forEach { (catInfo, amt) ->
                    val pct = if (grandSpent > 0) ((amt / grandSpent) * 100).roundToInt() else 0
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(catInfo.color))
                                Text(catInfo.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(MoMoneyCalculations.formatUiMoney(state, amt), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                Text("$pct%", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(InkPrimary.copy(alpha = 0.07f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(catInfo.color)
                            )
                        }
                    }
                }
            }
        }

        // Latest 5 transactions
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Últimos", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                GlassPillButton("Ver todo", { onNavigate(AppScreen.ACTIVITY) }, Modifier.testTag("home_see_all_activity"))
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (state.transactions.isEmpty()) {
                    Text(
                        text = "Sin movimientos todavía. Toca + para registrar tu primer gasto o ingreso real.",
                        fontSize = 12.5.sp,
                        color = InkSecondary,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                } else {
                    state.transactions.take(5).forEach { tx ->
                    val cat = MoMoneyCategories.get(tx.cat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTxClick(tx.id) }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryIconBox(cat)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${cat.shortLabel} · ${MoMoneyCalculations.formatDateLabelEs(tx.dateISO)}", fontSize = 11.sp, color = InkSecondary)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = MoMoneyCalculations.formatUiSignedMoney(state, tx.amount, showCents = true),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (tx.amount > 0) PositiveGreen else InkPrimary
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AccountQuickTile(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    splitLabel: String? = null,
    onClick: () -> Unit
) {
    GlassCompactTile(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(6.5.dp).clip(CircleShape).background(dotColor))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!splitLabel.isNullOrBlank()) {
            Text(
                splitLabel,
                fontSize = 8.8.sp,
                fontWeight = FontWeight.Medium,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeriodChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .then(
                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                else Modifier.clip(CircleShape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) com.example.ui.theme.OnInk else InkSecondary
        )
    }
}

@Composable
private fun MonthComparisonCard(
    state: MoMoneyState,
    cmp: com.example.data.MonthComparison
) {
    val curLabel = MoMoneyCalculations.monthShortLabelEs(cmp.currentYm)
    val prevLabel = MoMoneyCalculations.monthShortLabelEs(cmp.prevYm)
    GlassCard(modifier = Modifier.fillMaxWidth().testTag("home_month_comparison_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Comparativa mensual", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text("$curLabel vs $prevLabel", fontSize = 11.sp, color = InkSecondary)
            }
            val netImproved = cmp.netDelta >= -0.01
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (netImproved) PositiveGreenBg else AlertRedBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${if (cmp.netDelta >= 0) "+" else ""}${MoMoneyCalculations.formatUiMoney(state, cmp.netDelta)} neto",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (netImproved) PositiveGreen else AlertRed
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonthCmpMetricTile(
                label = "Ingresos",
                value = MoMoneyCalculations.formatUiMoney(state, cmp.currentIncome),
                prevText = "$prevLabel: ${MoMoneyCalculations.formatUiMoney(state, cmp.prevIncome)}",
                pct = cmp.incomeDeltaPct,
                higherIsGood = true,
                modifier = Modifier.weight(1f)
            )
            MonthCmpMetricTile(
                label = "Gastos",
                value = MoMoneyCalculations.formatUiMoney(state, cmp.currentExpense),
                prevText = "$prevLabel: ${MoMoneyCalculations.formatUiMoney(state, cmp.prevExpense)}",
                pct = cmp.expenseDeltaPct,
                higherIsGood = false,
                modifier = Modifier.weight(1f)
            )
        }
        if (cmp.topCategoryDeltas.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val maxCatVal = cmp.topCategoryDeltas.maxOfOrNull { maxOf(it.currentSpent, it.prevSpent) }?.coerceAtLeast(1.0) ?: 1.0
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                cmp.topCategoryDeltas.take(3).forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                row.info.shortLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val pctText = row.deltaPct?.let { "${if (it > 0) "+" else ""}$it%" } ?: "Nuevo"
                            val pctGood = row.deltaAmount <= 0.01
                            Text(
                                "${MoMoneyCalculations.formatUiMoney(state, row.currentSpent)} · $pctText",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pctGood) PositiveGreen else AlertRed
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(InkPrimary.copy(alpha = 0.08f))
                        ) {
                            val prevFrac = (row.prevSpent / maxCatVal).toFloat().coerceIn(0f, 1f)
                            val curFrac = (row.currentSpent / maxCatVal).toFloat().coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(prevFrac)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(InkSecondary.copy(alpha = 0.30f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(curFrac)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(row.info.color.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCmpMetricTile(
    label: String,
    value: String,
    prevText: String,
    pct: Int?,
    higherIsGood: Boolean,
    modifier: Modifier = Modifier
) {
    val isGood = if (pct == null) true else if (higherIsGood) pct >= 0 else pct <= 0
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceChip)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
            if (pct != null) {
                Text(
                    "${if (pct > 0) "+" else ""}$pct%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGood) PositiveGreen else AlertRed
                )
            }
        }
        Text(value, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(prevText, fontSize = 10.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
