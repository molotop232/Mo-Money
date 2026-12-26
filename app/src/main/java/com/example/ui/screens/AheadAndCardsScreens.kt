package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStyle
import com.example.ui.components.IosSwitch
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.categoryIconVector
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AlertRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.OnInk
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun AheadScreen(
    state: MoMoneyState,
    onHorizonChange: (Int) -> Unit,
    onCursorChange: (Int) -> Unit,
    onToggleWhatIf: (String) -> Unit
) {
    val ahead = remember(state.accounts.everyday, state.aheadHorizon, state.whatIf, state.transactions, state.subscriptions, state.loans) {
        MoMoneyCalculations.buildLookAheadData(state)
    }
    val safeIdx = state.aheadCursorIdx.coerceIn(0, ahead.points.lastIndex)
    val curPt = ahead.points[safeIdx]
    val upcoming = remember(ahead, safeIdx) { ahead.events.filter { it.idx >= safeIdx }.take(6) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Horizon pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Row(
                modifier = Modifier
                    .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                    .padding(4.dp)
            ) {
                listOf(30, 60, 90).forEach { days ->
                    val active = state.aheadHorizon == days
                    Box(
                        modifier = Modifier
                            .then(
                                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                                else Modifier.clip(CircleShape)
                            )
                            .clickable { onHorizonChange(days) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("horizon_${days}d")
                    ) {
                        Text("${days}d", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) OnInk else InkSecondary)
                    }
                }
            }
        }

        // Main Projection Chart Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text("El ${curPt.label}", fontSize = 12.sp, color = InkSecondary)
                    Text(
                        MoMoneyCalculations.formatUiMoney(state, curPt.balance),
                        fontSize = 35.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.4).sp,
                        color = InkPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Día más ajustado", fontSize = 10.5.sp, color = InkSecondary)
                    Spacer(Modifier.height(3.dp))
                    Surface(shape = CircleShape, color = AlertRedBg) {
                        Text(
                            "${ahead.minLabel}, ${MoMoneyCalculations.formatUiMoney(state, ahead.minVal)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AlertRed,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Date Stepper Pill
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onCursorChange(safeIdx - 3) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("‹", color = OnInk, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        Text(curPt.label, color = OnInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onCursorChange(safeIdx + 3) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("›", color = OnInk, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            val minV = minOf(0.0, ahead.points.minOf { it.balance }) - 100.0
            val maxV = maxOf(4500.0, ahead.points.maxOf { it.balance }) * 1.05
            val range = (maxV - minV).coerceAtLeast(1.0)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .pointerInput(ahead.points.size) {
                        detectTapGestures { off ->
                            val idx = ((off.x / size.width).coerceIn(0f, 1f) * ahead.points.lastIndex).roundToInt()
                            onCursorChange(idx)
                        }
                    }
                    .pointerInput(ahead.points.size) {
                        detectHorizontalDragGestures { change, _ ->
                            val idx = ((change.position.x / size.width).coerceIn(0f, 1f) * ahead.points.lastIndex).roundToInt()
                            onCursorChange(idx)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val padTop = 18f
                val padBot = 10f
                val usableH = h - padTop - padBot

                val pts = ahead.points.mapIndexed { i, pt ->
                    Offset(
                        x = (i.toFloat() / ahead.points.lastIndex.coerceAtLeast(1)) * w,
                        y = (padTop + usableH - ((pt.balance - minV) / range).toFloat() * usableH)
                    )
                }

                val areaPath = Path().apply {
                    pts.forEachIndexed { idx, p -> if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(areaPath, InkPrimary.copy(alpha = 0.08f))

                val solidPath = Path().apply {
                    for (i in 0..safeIdx) {
                        if (i == 0) moveTo(pts[i].x, pts[i].y) else lineTo(pts[i].x, pts[i].y)
                    }
                }
                drawPath(solidPath, InkPrimary, style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                val dashPath = Path().apply {
                    for (i in safeIdx..pts.lastIndex) {
                        if (i == safeIdx) moveTo(pts[i].x, pts[i].y) else lineTo(pts[i].x, pts[i].y)
                    }
                }
                drawPath(
                    dashPath,
                    InkPrimary.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 4.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                )

                val sel = pts[safeIdx]
                drawLine(InkPrimary, Offset(sel.x, 0f), Offset(sel.x, h), strokeWidth = 2.5f)
                drawCircle(OnInk, 14f, sel)
                drawCircle(InkPrimary, 9.5f, sel)
            }
        }

        // What-If Switches
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("¿Qué pasa si...?", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Spacer(Modifier.height(10.dp))
            val items = listOf(
                Triple("flightsMarch", "Vuelos en marzo", "plane" to state.whatIf.flightsMarch),
                Triple("tenLessDay", "${MoMoneyCalculations.formatMoney(state, 10.0)} menos/día", "utensils" to state.whatIf.tenLessDay),
                Triple("stopGym", "Pausar gimnasio", "dumbbell" to state.whatIf.stopGym),
                Triple("noStudioWork", "Sin extra", "briefcase" to state.whatIf.noStudioWork)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (key, label, iconState) ->
                            val (iconName, checked) = iconState
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(SurfaceChip),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(categoryIconVector(iconName), contentDescription = null, tint = InkPrimary, modifier = Modifier.size(14.dp))
                                    }
                                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 2, lineHeight = 13.sp)
                                }
                                IosSwitch(
                                    checked = checked,
                                    onCheckedChange = { onToggleWhatIf(key) },
                                    testTag = "whatif_$key"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4 KPI Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Saldo promedio", fontSize = 11.sp, color = InkSecondary)
                Text(MoMoneyCalculations.formatUiMoney(state, ahead.avg), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Flujo neto est.", fontSize = 11.sp, color = InkSecondary)
                Text(
                    if (state.userProfile.discreetMode) MoMoneyCalculations.formatUiMoney(state, ahead.netFlow)
                    else "${if (ahead.netFlow >= 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, ahead.netFlow)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ahead.netFlow >= 0) PositiveGreen else AlertRed
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Tasa de ahorro", fontSize = 11.sp, color = InkSecondary)
                Text("${ahead.savingsRate}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
            }
            GlassCard(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                Text("Días de colchón", fontSize = 11.sp, color = InkSecondary)
                Text("${ahead.cushionDays} días", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
        }

        // Upcoming Events
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Próximos eventos", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Spacer(Modifier.height(6.dp))
            upcoming.forEachIndexed { idx, ev ->
                if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceChip),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIconVector(ev.icon), contentDescription = null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                        }
                        Column {
                            Text(ev.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                            Text("${ev.dateLabel} · Saldo: ${MoMoneyCalculations.formatUiMoney(state, ev.after)}", fontSize = 10.5.sp, color = InkSecondary)
                        }
                    }
                    Text(
                        if (state.userProfile.discreetMode) MoMoneyCalculations.formatUiMoney(state, ev.amount)
                        else "${if (ev.amount > 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, ev.amount)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ev.amount > 0) PositiveGreen else InkPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun CardsScreen(
    state: MoMoneyState,
    holderName: String,
    onTabChange: (String) -> Unit,
    onToggleDebitReveal: () -> Unit,
    onToggleDebitFreeze: () -> Unit,
    onDebitWalletChange: (String) -> Unit = {},
    onEditDebitCard: () -> Unit = {},
    onSelectCreditCard: (Int) -> Unit,
    onToggleCreditReveal: () -> Unit,
    onToggleCreditFreeze: () -> Unit,
    onOpenPayCredit: () -> Unit,
    onOpenAddCredit: () -> Unit,
    onOpenEditCredit: (String) -> Unit = {}
) {
    val isCredit = state.cardTab == "credit"
    val cc = state.creditCards.getOrNull(state.activeCreditCardIdx) ?: state.creditCards.firstOrNull()
    val utilPct = if (cc != null && cc.limit > 0) min(100, ((cc.balance / cc.limit) * 100).roundToInt()) else 0
    val utilColor = when {
        utilPct < 35 -> Color(0xFF16A34A)
        utilPct < 70 -> WarningAmber
        else -> AlertRed
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (!isCredit) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                            else Modifier.clip(CircleShape)
                        )
                        .clickable { onTabChange("debit") }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Débito", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (!isCredit) OnInk else InkSecondary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isCredit) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                            else Modifier.clip(CircleShape)
                        )
                        .clickable { onTabChange("credit") }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Crédito (${state.creditCards.size})", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (isCredit) OnInk else InkSecondary)
                }
            }

            LiquidGlassButton(
                onClick = onOpenAddCredit,
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("add_credit_card_btn")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                Text(" Crédito", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
        }

        if (!isCredit) {
            val isPlin = state.debitWallet == "plin"
            val walletName = if (isPlin) "Plin" else "Yape"
            val walletInitial = if (isPlin) "P" else "Y"
            val walletPrimary = if (isPlin) Color(0xFF007FC6) else Color(0xFF742284)
            val walletDot = if (isPlin) Color(0xFF38F2E6) else Color(0xFF00D2B8)
            val walletAccentText = if (com.example.ui.theme.IsDarkMode) {
                walletDot
            } else if (isPlin) {
                Color(0xFF0369A1)
            } else {
                Color(0xFF0F766E)
            }
            val gradient = if (isPlin) {
                Brush.linearGradient(listOf(Color(0xFF0F2233), Color(0xFF163A4D), Color(0xFF101720)))
            } else {
                Brush.linearGradient(listOf(Color(0xFF1B1B21), Color(0xFF312D3D), Color(0xFF17171A)))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (state.cardFrozen) 0.58f else 1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(gradient)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(state.debitBank.ifBlank { "Banco principal" }, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.9f))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(walletDot))
                                Text("Débito afiliado a $walletName", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = walletDot)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { onDebitWalletChange(if (isPlin) "yape" else "plin") },
                                shape = CircleShape,
                                color = walletPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("debit_wallet_badge_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(walletDot))
                                    Text(walletName.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                                Text(
                                    if (state.cardFrozen) "Congelada" else "Activa",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "•••• •••• •••• ${state.debitLast4.ifBlank { "4821" }}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = Color.White
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("SALDO DISPONIBLE (${walletName.uppercase()} & DÉBITO)", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.65f))
                            Text(
                                MoMoneyCalculations.formatUiMoney(state, state.accounts.everyday, showCents = true),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TITULAR", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.55f))
                            Text(holderName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("VENCE", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.55f))
                            Text(state.debitExpiry.ifBlank { "—" }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(
                    modifier = Modifier.weight(1f).testTag("edit_debit_card_btn"),
                    onClick = onEditDebitCard,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Editar datos", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                GlassCard(
                    modifier = Modifier.weight(1f).testTag("freeze_debit_card_btn"),
                    onClick = onToggleDebitFreeze,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(if (state.cardFrozen) "Descongelar" else "Congelar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(walletPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(walletInitial, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Afiliada a $walletName", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(walletDot.copy(alpha = 0.2f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text("Vinculada", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = walletAccentText)
                                }
                            }
                            Text(
                                "Esta tarjeta de débito y tu aplicación $walletName comparten el mismo saldo diario. Al pagar por $walletName o POS se descuenta de tu cuenta común en tiempo real.",
                                fontSize = 11.5.sp,
                                color = InkSecondary,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(SurfaceChip)
                            .border(1.dp, GlassBorder, CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val yapeSelected = !isPlin
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (yapeSelected) Color(0xFF742284) else Color.Transparent)
                                .clickable { onDebitWalletChange("yape") }
                                .padding(vertical = 8.dp)
                                .testTag("debit_wallet_yape_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF00D2B8)))
                                Text(
                                    "Yape",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (yapeSelected) Color.White else InkSecondary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (isPlin) Color(0xFF007FC6) else Color.Transparent)
                                .clickable { onDebitWalletChange("plin") }
                                .padding(vertical = 8.dp)
                                .testTag("debit_wallet_plin_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF38F2E6)))
                                Text(
                                    "Plin",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPlin) Color.White else InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        } else if (cc == null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Aún no tienes tarjetas de crédito",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Agrega tu tarjeta para controlar línea usada, fechas de corte y pagos sincronizados con tu PC.",
                        fontSize = 12.sp,
                        color = InkSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    LiquidGlassButton(
                        onClick = onOpenAddCredit,
                        style = GlassStyle.Obsidian,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                        modifier = Modifier.testTag("empty_add_credit_card_btn")
                    ) {
                        Text("Agregar primera tarjeta", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = OnInk)
                    }
                }
            }
        } else {
            if (state.creditCards.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.creditCards.forEachIndexed { idx, card ->
                        val active = idx == state.activeCreditCardIdx
                        Surface(
                            onClick = { onSelectCreditCard(idx) },
                            shape = CircleShape,
                            color = if (active) InkPrimary else SurfaceChip
                        ) {
                            Text(
                                "${card.alias} (${if (card.cardType == "debit") "Débito" else "Crédito"}) ••${card.last4}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) OnInk else InkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            val palette = when (cc.paletteKey) {
                "emerald" -> listOf(Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF0F172A))
                "rose" -> listOf(Color(0xFF881337), Color(0xFF9F1239), Color(0xFF1E1B4B))
                "slate" -> listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF020617))
                else -> listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0F172A))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (cc.frozen) 0.58f else 1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(palette))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text(cc.bank.uppercase(), fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                            Text(cc.alias, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (cc.cardType == "debit" && (cc.linkedWallet == "yape" || cc.linkedWallet == "plin")) {
                                val isPlinLinked = cc.linkedWallet == "plin"
                                Surface(
                                    shape = CircleShape,
                                    color = if (isPlinLinked) Color(0xFF007FC6) else Color(0xFF742284)
                                ) {
                                    Text(
                                        if (isPlinLinked) "PLIN" else "YAPE",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                                Text(
                                    if (cc.frozen) "Congelada" else "${if (cc.cardType == "debit") "Débito" else "Crédito"} · ${cc.network}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (cc.revealed) cc.fullNumber else "•••• •••• •••• ${cc.last4}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = Color.White
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column {
                            Text(if (cc.cardType == "debit") "SALDO DISPONIBLE" else "SALDO USADO", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.55f))
                            Text(
                                MoMoneyCalculations.formatUiMoney(state, if (cc.cardType == "debit") (cc.limit - cc.balance).coerceAtLeast(0.0) else cc.balance, showCents = true),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Column {
                                Text("CORTE", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.55f))
                                Text("Día ${cc.cutoffDay}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                            Column {
                                Text("PAGO", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.55f))
                                Text("Día ${cc.dueDay}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCard(Modifier.weight(1f), onClick = onToggleCreditReveal, contentPadding = PaddingValues(13.dp)) {
                    Text(if (cc.revealed) "Ocultar" else "Mostrar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                GlassCard(Modifier.weight(1f), onClick = onToggleCreditFreeze, contentPadding = PaddingValues(13.dp)) {
                    Text(if (cc.frozen) "Activar" else "Congelar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                LiquidGlassButton(
                    onClick = onOpenPayCredit,
                    shape = RoundedCornerShape(22.dp),
                    style = GlassStyle.Obsidian,
                    contentPadding = PaddingValues(13.dp),
                    modifier = Modifier.weight(1f).testTag("pay_credit_card_btn")
                ) {
                    Text("Pagar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OnInk)
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Utilización", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("$utilPct%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = utilColor)
                        Surface(
                            onClick = { onOpenEditCredit(cc.id) },
                            shape = CircleShape,
                            color = SurfaceChip,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_credit_card_btn")
                        ) {
                            Text(
                                "Editar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(InkPrimary.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(utilPct / 100f).height(10.dp).clip(CircleShape).background(utilColor)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Disponible: ${MoMoneyCalculations.formatUiMoney(state, (cc.limit - cc.balance).coerceAtLeast(0.0))} de ${MoMoneyCalculations.formatUiMoney(state, cc.limit)}",
                    fontSize = 12.sp,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
