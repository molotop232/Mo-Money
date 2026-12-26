package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.categoryIconVector
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    state: MoMoneyState,
    onAddGoalClick: () -> Unit,
    onContributeQuick: (goalId: String, displayAmount: Double) -> Unit,
    onContributeCustom: (goalId: String) -> Unit,
    onWithdrawCustom: (goalId: String) -> Unit,
    onEditGoal: (goalId: String) -> Unit,
    onDeleteGoal: (goalId: String) -> Unit
) {
    val saved = state.goals.sumOf { it.current }
    val target = state.goals.sumOf { it.target }
    val pct = if (target > 0) min(100, ((saved / target) * 100).roundToInt()) else 0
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
                    Text("Progreso global", fontSize = 11.5.sp, color = InkSecondary)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(MoMoneyCalculations.formatMoney(state, saved), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text("de ${MoMoneyCalculations.formatMoney(state, target)}", fontSize = 12.sp, color = InkSecondary, modifier = Modifier.padding(bottom = 2.dp))
                    }
                }
                LiquidGlassButton(
                    onClick = onAddGoalClick,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.testTag("add_goal_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                    Text(" Añadir meta", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(InkPrimary.copy(alpha = 0.10f))) {
                Box(Modifier.fillMaxWidth(pct / 100f).height(10.dp).clip(CircleShape).background(InkPrimary))
            }
        }

        state.goals.forEach { goal ->
            val gp = if (goal.target > 0) min(100, ((goal.current / goal.target) * 100).roundToInt()) else 0
            val goalColor = Color(goal.colorHex)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(goalColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIconVector(goal.icon), contentDescription = goal.name, tint = goalColor, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(goal.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(goal.note, fontSize = 11.sp, color = InkSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$gp%", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = goalColor)
                        IconButton(onClick = { onEditGoal(goal.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar meta", tint = InkSecondary, modifier = Modifier.size(17.dp))
                        }
                        if (goal.custom) {
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar meta", tint = InkSecondary, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(InkPrimary.copy(alpha = 0.10f))) {
                    Box(Modifier.fillMaxWidth(gp / 100f).height(8.dp).clip(CircleShape).background(goalColor))
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(MoMoneyCalculations.formatMoney(state, goal.current), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("de ${MoMoneyCalculations.formatMoney(state, goal.target)}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                }
                if (goal.contributions.isNotEmpty()) {
                    val lastContrib = goal.contributions.last()
                    val isWithdrawal = lastContrib.amount < 0
                    val prefix = if (isWithdrawal) "−" else "+"
                    val labelPrefix = if (isWithdrawal) "Último retiro" else "Último aporte"
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$labelPrefix: $prefix${MoMoneyCalculations.formatMoney(state, kotlin.math.abs(lastContrib.amount))} (${MoMoneyCalculations.formatDateLabelEs(lastContrib.dateISO)}) · ${goal.contributions.size} reg.",
                        fontSize = 10.5.sp,
                        color = if (isWithdrawal) AlertRed else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCompactTile(
                        modifier = Modifier.weight(0.85f).testTag("goal_quick_50_${goal.id}"),
                        shape = CircleShape,
                        onClick = { onContributeQuick(goal.id, 50.0) },
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("+${sym}50", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                    GlassCompactTile(
                        modifier = Modifier.weight(0.85f).testTag("goal_quick_100_${goal.id}"),
                        shape = CircleShape,
                        onClick = { onContributeQuick(goal.id, 100.0) },
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("+${sym}100", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                    GlassCompactTile(
                        modifier = Modifier.weight(0.95f).testTag("goal_withdraw_${goal.id}"),
                        shape = CircleShape,
                        onClick = { onWithdrawCustom(goal.id) },
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            "− Restar",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (goal.current > 0.0) AlertRed else InkMuted,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                    LiquidGlassButton(
                        onClick = { onContributeCustom(goal.id) },
                        style = GlassStyle.Obsidian,
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier.weight(1f).testTag("goal_contribute_${goal.id}")
                    ) {
                        Text(
                            "+ Aportar",
                            color = OnInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoansScreen(
    state: MoMoneyState,
    onFilterChange: (String) -> Unit,
    onAddLoanClick: (defaultDueDate: String) -> Unit,
    onPayLoanClick: (String) -> Unit,
    onMarkPaid: (String) -> Unit,
    onDeleteLoan: (String) -> Unit
) {
    var viewMode by remember { mutableStateOf("calendar") }

    val lentPending = state.loans.filter { it.type == "lent" && !it.settled }.sumOf { max(0.0, it.amount - it.paid) }
    val borrowedPending = state.loans.filter { it.type == "borrowed" && !it.settled }.sumOf { max(0.0, it.amount - it.paid) }
    val netLoans = lentPending - borrowedPending

    val list = state.loans.filter { l ->
        when (state.loanFilter) {
            "lent" -> l.type == "lent" && !l.settled
            "borrowed" -> l.type == "borrowed" && !l.settled
            "paid" -> l.settled
            else -> true
        }
    }.sortedBy { it.dueDate }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Me deben", fontSize = 11.5.sp, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Text(MoMoneyCalculations.formatMoney(state, lentPending), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Yo debo", fontSize = 11.5.sp, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Text(MoMoneyCalculations.formatMoney(state, borrowedPending), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AlertRed)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (netLoans >= 0) PositiveGreenBg else AlertRedBg
            ) {
                Text(
                    "Posición neta: ${if (netLoans >= 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, netLoans)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (netLoans >= 0) PositiveGreen else AlertRed,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            LiquidGlassButton(
                onClick = { onAddLoanClick(MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30)) },
                style = GlassStyle.Obsidian,
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                modifier = Modifier.testTag("add_loan_btn")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                Text(" Nuevo", color = OnInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // View mode switcher: Calendario / Lista (Liquid Glass Bar)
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
                            if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                            else Modifier.clip(CircleShape)
                        )
                        .clickable { viewMode = k }
                        .padding(vertical = 8.dp)
                        .testTag("loans_view_$k"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) OnInk else InkSecondary
                    )
                }
            }
        }

        // Filter bar (applies to both calendar and list)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                .padding(4.dp)
        ) {
            listOf("all" to "Todos", "lent" to "Me deben", "borrowed" to "Yo debo", "paid" to "Pagados").forEach { (k, label) ->
                val active = state.loanFilter == k
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Regular, borderWidth = 0.8.dp)
                            else Modifier.clip(CircleShape)
                        )
                        .clickable { onFilterChange(k) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) InkPrimary else InkSecondary, maxLines = 1)
                }
            }
        }

        if (viewMode == "calendar") {
            LoanCalendarViewer(
                state = state,
                loans = list,
                onAddLoanForDate = onAddLoanClick,
                onPayLoanClick = onPayLoanClick,
                onMarkPaid = onMarkPaid,
                onDeleteLoan = onDeleteLoan
            )
        } else if (list.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                Text("No hay préstamos en esta vista.", fontSize = 13.sp, color = InkSecondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        } else {
            list.forEach { loan ->
                val rem = max(0.0, loan.amount - loan.paid)
                val pct = if (loan.amount > 0) min(100, ((loan.paid / loan.amount) * 100).roundToInt()) else 0
                val isLent = loan.type == "lent"
                val (dueLabel, isOverdue) = MoMoneyCalculations.loanDueStatus(loan)
                val badgeBg = when {
                    loan.settled -> TrackBg
                    isOverdue -> AlertRedBg
                    isLent -> PositiveGreenBg
                    else -> AlertRedBg
                }
                val badgeFg = when {
                    loan.settled -> InkSecondary
                    isOverdue -> AlertRed
                    isLent -> PositiveGreen
                    else -> AlertRed
                }
                val barColor = when {
                    loan.settled -> InkMuted
                    isLent -> PositiveEmerald
                    else -> AlertRed
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.example.ui.components.LoanPersonAvatarBadge(
                                person = loan.person,
                                avatarType = loan.personAvatar,
                                size = 40.dp
                            )
                            Column {
                                Text(loan.person, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${MoMoneyCalculations.formatDateLabelEs(loan.dueDate)} · $dueLabel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOverdue) AlertRed else InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (loan.note.isNotBlank()) {
                                    Text(
                                        loan.note,
                                        fontSize = 10.5.sp,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(
                                text = when {
                                    loan.settled -> "Pagado"
                                    isLent -> "Me deben"
                                    else -> "Yo debo"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Restante: ${MoMoneyCalculations.formatMoney(state, rem)}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text("${MoMoneyCalculations.formatMoney(state, loan.paid)} / ${MoMoneyCalculations.formatMoney(state, loan.amount)} ($pct%)", fontSize = 11.sp, color = InkSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(InkPrimary.copy(alpha = 0.10f))) {
                        Box(Modifier.fillMaxWidth(pct / 100f).height(8.dp).clip(CircleShape).background(barColor))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!loan.settled) {
                            LiquidGlassButton(
                                onClick = { onPayLoanClick(loan.id) },
                                style = GlassStyle.Obsidian,
                                contentPadding = PaddingValues(vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ Abonar", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            }
                            GlassCompactTile(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                onClick = { onMarkPaid(loan.id) },
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                Text("Marcar pagado", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        IconButton(onClick = { onDeleteLoan(loan.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar préstamo", tint = InkSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
