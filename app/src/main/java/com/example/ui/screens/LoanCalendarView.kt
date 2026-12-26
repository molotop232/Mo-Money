package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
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
import com.example.data.LoanItem
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassCompactTile
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassButton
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive monthly calendar viewer dedicated to loans and due dates.
 */
@Composable
fun LoanCalendarViewer(
    state: MoMoneyState,
    loans: List<LoanItem>,
    onAddLoanForDate: (String) -> Unit,
    onPayLoanClick: (String) -> Unit,
    onMarkPaid: (String) -> Unit,
    onDeleteLoan: (String) -> Unit
) {
    // Default to the month of the earliest unpaid loan, or today if none
    val initialDate = remember {
        val nextUnpaid = loans.filter { !it.settled }.minByOrNull { it.dueDate }?.dueDate
        nextUnpaid ?: MoMoneyCalculations.todayIso()
    }
    val initParts = initialDate.split("-")
    var year by remember { mutableIntStateOf(initParts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()) }
    var month by remember { mutableIntStateOf((initParts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1) } // 0-indexed
    var selectedDate by remember { mutableStateOf(initialDate) }

    fun jumpToDate(iso: String) {
        val p = iso.split("-")
        if (p.size == 3) {
            val ny = p[0].toIntOrNull()
            val nm = p[1].toIntOrNull()
            if (ny != null && nm != null) {
                year = ny
                month = (nm - 1).coerceIn(0, 11)
                selectedDate = iso
            }
        }
    }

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
        selectedDate = String.format(Locale.US, "%04d-%02d-01", y, m + 1)
    }

    val cal = remember(year, month) {
        Calendar.getInstance().apply { set(year, month, 1, 12, 0, 0) }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday-first
    val monthPrefix = String.format(Locale.US, "%04d-%02d", year, month + 1)

    val byDate = remember(loans) { loans.groupBy { it.dueDate } }
    val monthLoans = remember(loans, monthPrefix) { loans.filter { it.dueDate.startsWith(monthPrefix) } }
    val monthLent = monthLoans.filter { it.type == "lent" && !it.settled }.sumOf { max(0.0, it.amount - it.paid) }
    val monthBorrowed = monthLoans.filter { it.type == "borrowed" && !it.settled }.sumOf { max(0.0, it.amount - it.paid) }
    val selLoans = byDate[selectedDate].orEmpty()

    val totalCells = startOffset + daysInMonth
    val rowsCount = (totalCells + 6) / 7

    val upcoming = remember(loans) {
        loans.filter { !it.settled }.sortedBy { it.dueDate }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            // Month header + quick jump buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    onClick = { shiftMonth(-1) },
                    style = GlassStyle.Clear,
                    contentPadding = PaddingValues(10.dp),
                    modifier = Modifier.testTag("loan_cal_prev_month")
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
                        text = "${monthLoans.size} ${if (monthLoans.size == 1) "vencimiento" else "vencimientos"} este mes",
                        fontSize = 10.5.sp,
                        color = InkSecondary
                    )
                }
                LiquidGlassButton(
                    onClick = { shiftMonth(1) },
                    style = GlassStyle.Clear,
                    contentPadding = PaddingValues(10.dp),
                    modifier = Modifier.testTag("loan_cal_next_month")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mes siguiente", tint = InkPrimary, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick jump pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassButton(
                    onClick = { jumpToDate(MoMoneyCalculations.todayIso()) },
                    style = GlassStyle.Clear,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Hoy",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary
                    )
                }
                val nextDue = upcoming.firstOrNull()?.dueDate
                if (nextDue != null) {
                    Surface(
                        onClick = { jumpToDate(nextDue) },
                        shape = CircleShape,
                        color = if (IsDarkMode) Color(0xFF282B52) else Color(0xFFE0E7FF),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("loan_cal_jump_next")
                    ) {
                        Text(
                            text = "Próximo: ${MoMoneyCalculations.formatDateLabelEs(nextDue)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (IsDarkMode) Color(0xFFC7D2FE) else Color(0xFF3730A3),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Monthly loan summary pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PositiveGreenBg.copy(alpha = 0.90f))
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Por cobrar", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = PositiveGreen)
                    Text(MoMoneyCalculations.formatMoney(state, monthLent), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PositiveGreen, maxLines = 1)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AlertRedBg.copy(alpha = 0.90f))
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Por pagar", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = AlertRed)
                    Text(MoMoneyCalculations.formatMoney(state, monthBorrowed), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AlertRed, maxLines = 1)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceChip)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Activos", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                    Text("${monthLoans.count { !it.settled }}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }

            Spacer(Modifier.height(12.dp))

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

            // 7-col grid
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (r in 0 until rowsCount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val dayNum = r * 7 + c - startOffset + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(Modifier.weight(1f).height(54.dp))
                            } else {
                                val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                val dayLoans = byDate[iso].orEmpty()
                                val isSel = iso == selectedDate
                                val isToday = iso == MoMoneyCalculations.todayIso()
                                val hasLent = dayLoans.any { it.type == "lent" && !it.settled }
                                val hasBorrowed = dayLoans.any { it.type == "borrowed" && !it.settled }
                                val hasSettled = dayLoans.any { it.settled }
                                val hasOverdue = dayLoans.any { MoMoneyCalculations.loanDueStatus(it).second }

                                val cellBg = when {
                                    isSel -> InkPrimary
                                    hasOverdue -> AlertRedBg
                                    hasBorrowed -> AlertRedBg.copy(alpha = if (IsDarkMode) 0.65f else 0.80f)
                                    hasLent -> PositiveGreenBg.copy(alpha = if (IsDarkMode) 0.65f else 0.85f)
                                    isToday -> SurfaceChip
                                    hasSettled -> TrackBg
                                    else -> SurfaceChip.copy(alpha = if (IsDarkMode) 0.35f else 0.32f)
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cellBg)
                                        .then(
                                            when {
                                                hasOverdue && !isSel -> Modifier.border(1.5.dp, AlertRed, RoundedCornerShape(14.dp))
                                                isToday && !isSel -> Modifier.border(1.5.dp, InkPrimary.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { selectedDate = iso }
                                        .padding(vertical = 5.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) OnInk else if (hasOverdue) AlertRed else InkPrimary
                                    )
                                    if (dayLoans.isNotEmpty()) {
                                        val totalDay = dayLoans.filter { !it.settled }.sumOf { max(0.0, it.amount - it.paid) }
                                        if (totalDay > 0) {
                                            Text(
                                                text = MoMoneyCalculations.formatCompactMoney(
                                                    state,
                                                    if (hasBorrowed && !hasLent) -totalDay else totalDay
                                                ),
                                                fontSize = 7.8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSel) OnInk else if (hasBorrowed && !hasLent) AlertRed else PositiveGreen,
                                                maxLines = 1
                                            )
                                        } else {
                                            Text(
                                                text = "OK",
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) OnInk.copy(alpha = 0.85f) else InkSecondary
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasLent) Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSel) Color(0xFF6EE7B7) else PositiveEmerald))
                                            if (hasBorrowed) Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSel) Color(0xFFFCA5A5) else AlertRed))
                                            if (hasSettled && !hasLent && !hasBorrowed) Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color(0xFF9CA3AF)))
                                        }
                                    } else {
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot(PositiveEmerald, "Me deben")
                CalendarLegendDot(AlertRed, "Yo debo")
                CalendarLegendDot(Color(0xFF9CA3AF), "Pagado")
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
                        text = MoMoneyCalculations.formatFullDateEs(selectedDate),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selLoans.isEmpty()) "Sin vencimientos en esta fecha"
                        else "${selLoans.size} ${if (selLoans.size == 1) "préstamo" else "préstamos"} en esta fecha",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
                LiquidGlassButton(
                    onClick = { onAddLoanForDate(selectedDate) },
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("loan_cal_add_for_date")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                    Text(" Programar", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (selLoans.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                selLoans.forEachIndexed { idx, loan ->
                    if (idx > 0) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                        Spacer(Modifier.height(8.dp))
                    }
                    CompactLoanDueRow(
                        state = state,
                        loan = loan,
                        onPayLoanClick = { onPayLoanClick(loan.id) },
                        onMarkPaid = { onMarkPaid(loan.id) },
                        onDeleteLoan = { onDeleteLoan(loan.id) }
                    )
                }
            }
        }

        // Chronological Upcoming Due Dates Timeline
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Text("Próximos vencimientos", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
            Spacer(Modifier.height(8.dp))
            if (upcoming.isEmpty()) {
                Text(
                    "¡Todo al día! No tienes préstamos pendientes.",
                    fontSize = 12.5.sp,
                    color = InkSecondary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                upcoming.forEachIndexed { idx, loan ->
                    if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.05f))
                    val (statusLabel, isOverdue) = MoMoneyCalculations.loanDueStatus(loan)
                    val isLent = loan.type == "lent"
                    val rem = max(0.0, loan.amount - loan.paid)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { jumpToDate(loan.dueDate) }
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isOverdue) AlertRedBg else if (isLent) PositiveGreenBg else if (IsDarkMode) Color(0xFF422817) else Color(0xFFFFEDD5)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (isOverdue) AlertRed else if (isLent) PositiveGreen else if (IsDarkMode) Color(0xFFFB923C) else Color(0xFFEA580C),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(loan.person, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${MoMoneyCalculations.formatDateLabelEs(loan.dueDate)} · $statusLabel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isOverdue) AlertRed else InkSecondary
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoMoneyCalculations.formatMoney(state, rem),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLent) PositiveGreen else AlertRed
                            )
                            Text(
                                text = if (isLent) "Me deben" else "Yo debo",
                                fontSize = 10.sp,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
    }
}

@Composable
private fun CompactLoanDueRow(
    state: MoMoneyState,
    loan: LoanItem,
    onPayLoanClick: () -> Unit,
    onMarkPaid: () -> Unit,
    onDeleteLoan: () -> Unit
) {
    val rem = max(0.0, loan.amount - loan.paid)
    val pct = if (loan.amount > 0) min(100, ((loan.paid / loan.amount) * 100).roundToInt()) else 0
    val isLent = loan.type == "lent"
    val (statusLabel, isOverdue) = MoMoneyCalculations.loanDueStatus(loan)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                com.example.ui.components.LoanPersonAvatarBadge(
                    person = loan.person,
                    avatarType = loan.personAvatar,
                    size = 36.dp
                )
                Column {
                    Text(loan.person, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${if (loan.note.isNotBlank()) "${loan.note} · " else ""}$statusLabel",
                        fontSize = 11.sp,
                        color = if (isOverdue) AlertRed else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    MoMoneyCalculations.formatMoney(state, rem),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (loan.settled) InkSecondary else if (isLent) PositiveGreen else AlertRed
                )
                Text("$pct% pagado", fontSize = 10.sp, color = InkSecondary)
            }
        }
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(InkPrimary.copy(alpha = 0.08f))) {
            Box(
                Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(if (loan.settled) Color(0xFF9CA3AF) else if (isLent) PositiveEmerald else AlertRed)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!loan.settled) {
                LiquidGlassButton(
                    onClick = onPayLoanClick,
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Abonar", color = OnInk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
                GlassCompactTile(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    onClick = onMarkPaid,
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text("Pagado", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            IconButton(onClick = onDeleteLoan) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar préstamo", tint = InkSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
