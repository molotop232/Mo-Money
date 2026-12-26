package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppScreen
import com.example.data.CategoryInfo
import com.example.data.MoMoneyAlertEngine
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDockBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MoMoneyTopHeader(
    state: MoMoneyState,
    userInitials: String = "MO",
    isCloudSynced: Boolean = false,
    onBack: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onEditExchangeRate: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleDiscreetMode: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greetName = state.userProfile.nickname.trim()
    val homeTitle = if (greetName.isNotBlank()) "Hola, $greetName" else "Buenos días"
    val activeBudgetYm = state.resolvedBudgetMonth()
    val activeFlowYm = state.resolvedFlowMonth()
    val currentYm = MoMoneyCalculations.currentYearMonth()
    val budgetOverline = if (activeBudgetYm == currentYm) {
        "${MoMoneyCalculations.monthLabelEs(activeBudgetYm)}, quedan ${MoMoneyCalculations.daysLeftInMonth()} días"
    } else {
        MoMoneyCalculations.monthLabelEs(activeBudgetYm)
    }
    val (overline, title, showBack) = when (state.currentScreen) {
        AppScreen.HOME -> Triple(MoMoneyCalculations.currentHeaderDateLabel(), homeTitle, false)
        AppScreen.BUDGETS -> Triple(budgetOverline, "Presupuestos", true)
        AppScreen.FLOW -> Triple(MoMoneyCalculations.monthLabelEs(activeFlowYm), "Flujo de dinero", true)
        AppScreen.ACTIVITY -> Triple("${state.transactions.size} movimientos", "Actividad", false)
        AppScreen.CALENDAR -> Triple("Resumen por día", "Calendario", false)
        AppScreen.AHEAD -> Triple("Próximos ${state.aheadHorizon} días", "Proyección", false)
        AppScreen.CARDS -> Triple("Débito y crédito", "Tarjetas", false)
        AppScreen.GOALS -> Triple("${MoMoneyCalculations.formatUiMoney(state, state.accounts.savings)} ahorrados", "Metas", false)
        AppScreen.LOANS -> Triple("Control de deudas", "Préstamos", false)
        AppScreen.SUBSCRIPTIONS -> Triple("Pagos y recibos del mes", "Suscripciones", false)
        AppScreen.EXPORT -> Triple("Excel (.xlsx) y CSV", "Exportar datos", false)
        AppScreen.WIDGET -> Triple("Acceso rápido de consumo", "Widget", false)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        LiquidGlassBar(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            style = GlassStyle.Regular,
            blurRadius = 22.dp,
            borderWidth = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBack) {
                        val backInteraction = remember { MutableInteractionSource() }
                        val backPressed by backInteraction.collectIsPressedAsState()
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    style = GlassStyle.Clear,
                                    pressed = backPressed
                                )
                                .liquidGlassClickable(
                                    interactionSource = backInteraction,
                                    onClick = onBack
                                )
                                .size(36.dp)
                                .testTag("header_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Volver",
                                tint = InkPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = overline,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    modifier = Modifier
                        .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CurrencyToggleChip("S/", state.currency == "PEN", "currency_pen") { onSelectCurrency("PEN") }
                    CurrencyToggleChip("$", state.currency == "USD", "currency_usd") { onSelectCurrency("USD") }
                }
                Text(
                    text = "TC: S/ ${String.format(Locale.US, "%.2f", state.exchangeRate)}",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary,
                    modifier = Modifier
                        .clickable(onClick = onEditExchangeRate)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("exchange_rate_button")
                )
            }

            IconButton(
                onClick = onToggleDiscreetMode,
                modifier = Modifier.testTag("discreet_mode_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.userProfile.discreetMode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (state.userProfile.discreetMode) "Mostrar montos" else "Ocultar montos (Modo discreto)",
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("settings_gear_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Configuración y estilo",
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (showBack) {
                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("profile_sync_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Perfil y sincronización",
                            tint = InkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                val activeAlertsCount = remember(
                    state.loans,
                    state.subscriptions,
                    state.creditCards,
                    state.transactions,
                    state.budgetLimits,
                    state.userProfile
                ) {
                    MoMoneyAlertEngine.evaluateAlerts(state).size
                }
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlassSurface(shape = CircleShape, style = GlassStyle.Clear),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = if (activeAlertsCount > 0) {
                                "Notificaciones ($activeAlertsCount alertas)"
                            } else {
                                "Notificaciones"
                            },
                            tint = InkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        if (activeAlertsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-3).dp, y = 3.dp)
                                    .clip(CircleShape)
                                    .background(AlertRed)
                                    .border(1.dp, GlassBorder, CircleShape)
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (activeAlertsCount > 9) "9+" else activeAlertsCount.toString(),
                                    color = Color.White,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onProfileClick)
                        .testTag("avatar_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatarBadge(
                        profile = state.userProfile,
                        initials = userInitials,
                        size = 34.dp,
                        borderWidth = 1.5.dp
                    )
                    if (isCloudSynced) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-5).dp, y = (-5).dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                                .border(1.5.dp, GlassBorder, CircleShape)
                        )
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun CurrencyToggleChip(
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val fg by animateColorAsState(if (active) OnInk else InkSecondary, label = "currFg")

    Box(
        modifier = Modifier
            .then(
                if (active) Modifier.liquidGlassSurface(shape = CircleShape, style = GlassStyle.Obsidian, borderWidth = 0.8.dp)
                else Modifier.clip(CircleShape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private data class NavTabItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector
)

private val PRIMARY_NAV_TABS = listOf(
    NavTabItem(AppScreen.HOME, "Inicio", Icons.Outlined.Home),
    NavTabItem(AppScreen.ACTIVITY, "Actividad", Icons.AutoMirrored.Outlined.FormatListBulleted),
    NavTabItem(AppScreen.CARDS, "Tarjetas", Icons.Outlined.CreditCard),
    NavTabItem(AppScreen.GOALS, "Metas", Icons.Outlined.Place)
)

@Composable
fun FloatingBottomDock(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val inSecondaryMenu = currentScreen !in setOf(
        AppScreen.HOME,
        AppScreen.ACTIVITY,
        AppScreen.CARDS,
        AppScreen.GOALS
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassBar(
            modifier = Modifier.weight(1f),
            shape = CircleShape,
            style = GlassStyle.Regular,
            blurRadius = 24.dp,
            borderWidth = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PRIMARY_NAV_TABS.forEach { tab ->
                    val isSelected = tab.screen == currentScreen
                    val fg by animateColorAsState(if (isSelected) InkPrimary else InkSecondary, label = "tabFg")

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .then(
                                if (isSelected) {
                                    Modifier.liquidGlassSurface(
                                        shape = CircleShape,
                                        style = GlassStyle.Clear,
                                        borderWidth = 1.dp
                                    )
                                } else Modifier.clip(CircleShape)
                            )
                            .clickable { onSelectScreen(tab.screen) }
                            .padding(horizontal = 4.dp, vertical = 7.dp)
                            .testTag("nav_${tab.screen.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = tab.label,
                            color = fg,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 5th item: Sectioned Menu button
                val menuFg by animateColorAsState(if (inSecondaryMenu) InkPrimary else InkSecondary, label = "menuFg")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (inSecondaryMenu) {
                                Modifier.liquidGlassSurface(
                                    shape = CircleShape,
                                    style = GlassStyle.Clear,
                                    borderWidth = 1.dp
                                )
                            } else Modifier.clip(CircleShape)
                        )
                        .clickable { onOpenMenu() }
                        .padding(horizontal = 4.dp, vertical = 7.dp)
                        .testTag("nav_menu"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = "Abrir menú de secciones",
                        tint = menuFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "Menú",
                        color = menuFg,
                        fontSize = 9.5.sp,
                        fontWeight = if (inSecondaryMenu) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        LiquidGlassBar(
            shape = CircleShape,
            style = GlassStyle.Obsidian,
            blurRadius = 16.dp,
            borderWidth = 1.2.dp,
            isInteractive = true,
            onClick = onQuickAddClick,
            modifier = Modifier
                .size(54.dp)
                .testTag("fab_quick_add")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Registrar nuevo movimiento",
                tint = OnInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun FloatingWidgetPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassBar(
        shape = CircleShape,
        style = GlassStyle.Clear,
        blurRadius = 20.dp,
        borderWidth = 1.dp,
        isInteractive = true,
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("floating_widget_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = InkPrimary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Widget",
                color = InkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun InteractiveAreaChart(
    data: List<Double>,
    state: MoMoneyState,
    modifier: Modifier = Modifier
) {
    if (data.size < 2) return
    var activeIdx by remember(data.size) { mutableIntStateOf(data.lastIndex) }
    val safeIdx = activeIdx.coerceIn(0, data.lastIndex)
    val factor = MoMoneyCalculations.currencyFactor(state)
    val sym = MoMoneyCalculations.currencySymbol(state)
    val pillText = String.format(Locale.US, "%s%.1fK", sym, data[safeIdx] * factor)

    val minVal = (data.minOrNull() ?: 0.0) * 0.96
    val maxVal = (data.maxOrNull() ?: 1.0) * 1.02
    val range = (maxVal - minVal).coerceAtLeast(0.01)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        val chartWidth = maxWidth
        val ratio = safeIdx.toFloat() / data.lastIndex.toFloat()
        val pillFraction = ratio.coerceIn(0.14f, 0.80f)
        val pillOffsetX = chartWidth * pillFraction - 32.dp

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                Surface(
                    shape = CircleShape,
                    color = InkPrimary,
                    shadowElevation = 0.dp,
                    modifier = Modifier.offset(x = pillOffsetX.coerceIn(0.dp, (chartWidth - 72.dp).coerceAtLeast(0.dp)))
                ) {
                    Text(
                        text = pillText,
                        color = OnInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            val gridLineColor = InkPrimary.copy(alpha = 0.08f)
            val baseLineColor = InkPrimary.copy(alpha = 0.14f)
            val lineColor = InkPrimary
            val dotHalo = OnInk
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .pointerInput(data) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            activeIdx = (frac * data.lastIndex).roundToInt()
                        }
                    }
                    .pointerInput(data) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            activeIdx = (frac * data.lastIndex).roundToInt()
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val padTop = 10f
                val padBot = 6f
                val usableH = h - padTop - padBot

                // Grid lines
                drawLine(gridLineColor, Offset(0f, padTop), Offset(w, padTop), 1.5f)
                drawLine(gridLineColor, Offset(0f, padTop + usableH * 0.5f), Offset(w, padTop + usableH * 0.5f), 1.5f)
                drawLine(baseLineColor, Offset(0f, h), Offset(w, h), 1.5f)

                val points = data.mapIndexed { i, v ->
                    Offset(
                        x = (i.toFloat() / data.lastIndex.toFloat()) * w,
                        y = (padTop + usableH - ((v - minVal) / range).toFloat() * usableH)
                    )
                }

                val linePath = Path().apply {
                    points.forEachIndexed { idx, p ->
                        if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.16f), lineColor.copy(alpha = 0.01f))
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val dot = points[safeIdx]
                drawCircle(color = dotHalo, radius = 14f, center = dot)
                drawCircle(color = lineColor, radius = 9.5f, center = dot)
            }
        }
    }
}

@Composable
fun SpendingDonutChart(
    items: List<Pair<CategoryInfo, Double>>,
    totalLabel: String,
    chartSize: Dp = 86.dp,
    strokeWidth: Dp = 10.dp
) {
    val total = items.sumOf { it.second }.coerceAtLeast(0.01)

    Box(
        modifier = Modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(chartSize)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val trackRingColor = TrackBg
            drawArc(
                color = trackRingColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            var startAngle = -90f
            items.forEach { (cat, amt) ->
                val sweep = ((amt / total) * 360f).toFloat()
                if (sweep > 1.5f) {
                    drawArc(
                        color = cat.color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Total", fontSize = 9.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
            Text(text = totalLabel, fontSize = 10.5.sp, color = InkPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
