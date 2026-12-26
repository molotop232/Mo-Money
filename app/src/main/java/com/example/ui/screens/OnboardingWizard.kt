package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalActivity
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.ui.CloudUiState
import com.example.ui.SyncStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.MeshGradientBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip
import kotlin.math.roundToInt

/**
 * Animated multi-step onboarding adapted from the user's Sally references, styled for Mo Money.
 * Steps:
 * 0 = Intro Alerts ("Te avisa antes de que pase")
 * 1 = Intro Multi-device ("Siempre contigo")
 * 2 = Name ("¿Cómo quieres que te llame?")
 * 3 = Currency & Exchange Rate ("Antes de empezar")
 * 4 = 1/6 Main Goal
 * 5 = 2/6 Top Spending (up to 3)
 * 6 = 3/6 Pay Frequency
 * 7 = 4/6 Monthly Income Slider
 * 8 = 5/6 Preferred Expense Logging
 * 9 = 6/6 Initial Real Balances + Create Account
 */
@Composable
fun InitialSetupWizard(
    cloud: CloudUiState,
    initialProfile: UserProfile,
    onComplete: (
        currency: String,
        exchangeRate: Double,
        everydayDisplay: Double,
        savingsDisplay: Double,
        investedDisplay: Double,
        profile: UserProfile,
        loadDemoData: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var goingForward by remember { mutableStateOf(true) }

    var nickname by remember {
        mutableStateOf(
            initialProfile.nickname.ifBlank {
                cloud.user.displayName.substringBefore(" ").ifBlank { "" }
            }
        )
    }
    var currency by remember { mutableStateOf("PEN") }
    var rateText by remember { mutableStateOf("3.49") }
    var mainGoal by remember { mutableStateOf(initialProfile.mainGoal) }
    var topSpend by remember { mutableStateOf(initialProfile.topSpendCats.toSet()) }
    var payFrequency by remember { mutableStateOf(initialProfile.payFrequency.ifBlank { "monthly" }) }
    var hasNoIncome by remember { mutableStateOf(false) }
    var monthlyIncome by remember { mutableStateOf(if (initialProfile.monthlyIncomeEstimate > 0) initialProfile.monthlyIncomeEstimate.toFloat() else 1800f) }
    var logMethod by remember { mutableStateOf(initialProfile.preferredLogMethod.ifBlank { "quick" }) }
    var everydayText by remember { mutableStateOf("0") }
    var savingsText by remember { mutableStateOf("0") }
    var investedText by remember { mutableStateOf("0") }

    val curCode = currency
    val sym = if (currency == "PEN") "S/" else "$"
    val isBusy = cloud.status == SyncStatus.SYNCING
    val displayName = nickname.trim().ifBlank { "amigo" }
    val quizStepNum = if (step >= 4) step - 3 else 0

    fun goNext() {
        goingForward = true
        if (step < 9) step++
    }

    fun goBack() {
        goingForward = true.not()
        if (step > 0) step--
    }

    val canAdvance = when (step) {
        2 -> nickname.trim().isNotEmpty()
        4 -> mainGoal.isNotEmpty()
        5 -> topSpend.isNotEmpty()
        else -> true
    }

    fun finish(loadDemo: Boolean) {
        val rate = rateText.replace(',', '.').toDoubleOrNull() ?: 3.49
        val everyday = everydayText.replace(',', '.').toDoubleOrNull() ?: 0.0
        val savings = savingsText.replace(',', '.').toDoubleOrNull() ?: 0.0
        val invested = investedText.replace(',', '.').toDoubleOrNull() ?: 0.0
        val profile = initialProfile.copy(
            nickname = nickname.trim(),
            mainGoal = mainGoal,
            topSpendCats = topSpend.toList(),
            payFrequency = if (hasNoIncome) "none" else payFrequency,
            monthlyIncomeEstimate = if (hasNoIncome) 0.0 else monthlyIncome.toDouble(),
            preferredLogMethod = logMethod
        )
        onComplete(currency, rate, everyday, savings, invested, profile, loadDemo)
    }

    MeshGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: Back button + circular progress (steps 1..6) + dark mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { if (step > 0) goBack() else onSignOut() },
                    shape = CircleShape,
                    color = SurfaceChip,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().size(42.dp).testTag("onboarding_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Atrás",
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (quizStepNum in 1..6) {
                    CircularStepIndicator(current = quizStepNum, total = 6)
                } else {
                    IconButton(onClick = onToggleDarkMode, modifier = Modifier.testTag("onboarding_theme_btn")) {
                        Icon(
                            imageVector = if (IsDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Cambiar tema",
                            tint = InkPrimary
                        )
                    }
                }
            }

            // Main animated content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (goingForward) 1 else -1
                        (fadeIn(tween(260)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 3 * dir }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { -it / 4 * dir })
                    },
                    label = "onboardingStep"
                ) { s ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (s) {
                            0 -> StepIntroAlerts()
                            1 -> StepIntroDevices()
                            2 -> StepNickname(nickname, { nickname = it })
                            3 -> StepCurrency(currency, rateText, { currency = it }, { rateText = it })
                            4 -> StepMainGoal(displayName, mainGoal, { mainGoal = it })
                            5 -> StepTopSpending(topSpend) { key ->
                                topSpend = when {
                                    topSpend.contains(key) -> topSpend - key
                                    topSpend.size < 3 -> topSpend + key
                                    else -> topSpend
                                }
                            }
                            6 -> StepPayFrequency(payFrequency) { key ->
                                payFrequency = key
                                hasNoIncome = key == "none"
                            }
                            7 -> StepMonthlyIncome(
                                curCode = curCode,
                                sym = sym,
                                income = monthlyIncome,
                                noIncome = hasNoIncome,
                                onIncomeChange = {
                                    monthlyIncome = it.coerceIn(0f, 30000f)
                                    hasNoIncome = false
                                },
                                onToggleNoIncome = { hasNoIncome = !hasNoIncome }
                            )
                            8 -> StepLogMethod(logMethod) { logMethod = it }
                            9 -> StepInitialBalances(
                                sym = sym,
                                everyday = everydayText,
                                savings = savingsText,
                                invested = investedText,
                                onEveryday = { everydayText = it },
                                onSavings = { savingsText = it },
                                onInvested = { investedText = it }
                            )
                        }
                    }
                }
            }

            // Bottom CTA pill + step dots (on intro screens) or optional demo link (on final step)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step <= 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceChip)
                            .border(1.dp, GlassBorder, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        for (i in 0..1) {
                            if (i == step) {
                                Surface(shape = CircleShape, color = InkPrimary) {
                                    Text(
                                        "Paso ${i + 1}",
                                        color = OnInk,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(InkSecondary.copy(alpha = 0.35f)))
                            }
                        }
                    }
                }

                if (step < 9) {
                    Surface(
                        onClick = { if (canAdvance) goNext() },
                        shape = CircleShape,
                        color = if (canAdvance) InkPrimary else InkPrimary.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_next_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 15.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (step <= 1) "Continuar" else "Siguiente",
                                color = OnInk,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = OnInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = { if (!isBusy) finish(false) },
                        shape = CircleShape,
                        color = InkPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("setup_start_clean_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 15.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = OnInk, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isBusy) "Creando tu nube…" else "Crear mi cuenta personal",
                                color = OnInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        onClick = { if (!isBusy) finish(true) },
                        shape = CircleShape,
                        color = SurfaceChip,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("setup_load_demo_btn")
                    ) {
                        Text(
                            text = "Cargar datos de ejemplo para explorar",
                            color = InkPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoToneHeadline(first: String, muted: String, after: String = "") {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = InkPrimary, fontWeight = FontWeight.ExtraBold)) { append(first) }
            withStyle(SpanStyle(color = InkSecondary.copy(alpha = 0.65f), fontWeight = FontWeight.ExtraBold)) { append(muted) }
            if (after.isNotEmpty()) {
                withStyle(SpanStyle(color = InkPrimary, fontWeight = FontWeight.ExtraBold)) { append(after) }
            }
        },
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.1).sp
    )
}

@Composable
private fun FloatingSquircleBadge(icon: ImageVector) {
    val inf = rememberInfiniteTransition(label = "squircleFloat")
    val tilt by inf.animateFloat(
        initialValue = -7f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tilt"
    )
    val bob by inf.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    Box(modifier = Modifier.offset(y = bob.dp).size(66.dp)) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(x = 6.dp, y = 6.dp)
                .rotate(tilt + 10f)
                .clip(RoundedCornerShape(18.dp))
                .background(InkSecondary.copy(alpha = 0.25f))
        )
        Box(
            modifier = Modifier
                .size(58.dp)
                .rotate(tilt)
                .clip(RoundedCornerShape(18.dp))
                .background(if (IsDarkMode) Color.White else InkPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (IsDarkMode) Color(0xFF111114) else Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun CircularStepIndicator(current: Int, total: Int) {
    val targetSweep = (current.toFloat() / total.toFloat()) * 360f
    val sweep by animateFloatAsState(targetSweep, spring(stiffness = Spring.StiffnessLow), label = "stepSweep")
    val trackCol = InkSecondary.copy(alpha = 0.22f)
    val activeCol = InkPrimary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(trackCol, 0f, 360f, false, style = stroke)
            drawArc(activeCol, -90f, sweep, false, topLeft = Offset.Zero, size = Size(size.width, size.height), style = stroke)
        }
        Text("$current/$total", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
    }
}

@Composable
private fun StepIntroAlerts() {
    val inf = rememberInfiniteTransition(label = "alertsBob")
    val y1 by inf.animateFloat(-3f, 4f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "y1")
    val y2 by inf.animateFloat(4f, -3f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "y2")

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TwoToneHeadline("Te avisa ", "antes", " de que pase")
        Text(
            "Conoce tu día de pago, tus tarjetas y tus suscripciones antes del cobro.",
            fontSize = 14.5.sp,
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(10.dp))

        GlassCard(modifier = Modifier.fillMaxWidth().offset(y = y1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(InkPrimary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MoreHoriz, null, tint = OnInk, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text("Mo Money · Mañana", fontSize = 11.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                    Text("Mañana es tu día de pago. Separa tu ahorro primero y lo demás es tuyo.", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth().offset(y = y2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF111114)), contentAlignment = Alignment.Center) {
                    Text("N", color = Color(0xFFE50914), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
                Column {
                    Text("Mo Money · En 2 días", fontSize = 11.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                    Text("Se cobra tu suscripción de Netflix", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Internet Fibra", fontWeight = FontWeight.Bold, color = InkPrimary, fontSize = 13.sp)
                    Text("Vence en 3 días", color = PositiveGreen, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Luz / Servicios", fontWeight = FontWeight.Bold, color = InkPrimary, fontSize = 13.sp)
                    Text("Programado", color = InkSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun StepIntroDevices() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TwoToneHeadline("Siempre ", "contigo")
        Text(
            "En tu celular, tu tablet y tu PC. Tu nube privada sincronizada al instante.",
            fontSize = 14.5.sp,
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(6.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(SurfaceChip), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.PhoneAndroid, null, tint = InkPrimary, modifier = Modifier.size(28.dp))
                    }
                    Text("Celular", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(SurfaceChip), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.TabletMac, null, tint = InkPrimary, modifier = Modifier.size(28.dp))
                    }
                    Text("Tablet", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(SurfaceChip), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.LaptopMac, null, tint = InkPrimary, modifier = Modifier.size(28.dp))
                    }
                    Text("Laptop / PC", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tiempo real", "Nube privada", "Exporta Excel").forEach { tag ->
                Surface(shape = CircleShape, color = SurfaceChip, border = BorderStroke(1.dp, GlassBorder)) {
                    Text(tag, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun StepNickname(value: String, onValueChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(InkPrimary), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MoreHoriz, null, tint = OnInk, modifier = Modifier.size(22.dp))
            }
            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceChip, border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.weight(1f)) {
                Text(
                    "Hola, soy Mo Money. Voy a aprender de tus movimientos para ayudarte a cuidar tu dinero cada día.",
                    fontSize = 13.5.sp,
                    color = InkPrimary,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        TwoToneHeadline("¿Cómo quieres\nque te ", "llame", "?")
        Column {
            BasicTextField(
                value = value,
                onValueChange = { if (it.length <= 28) onValueChange(it) },
                singleLine = true,
                textStyle = TextStyle(color = InkPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(InkPrimary),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text("Tu nombre", color = InkSecondary.copy(alpha = 0.45f), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    inner()
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("onboarding_nickname_input")
            )
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(InkPrimary.copy(alpha = 0.25f)))
        }
    }
}

@Composable
private fun StepCurrency(currency: String, rateText: String, onCurrency: (String) -> Unit, onRate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TwoToneHeadline("Antes de ", "empezar")
        Text("Así te muestro tus saldos y convierto tus movimientos.", fontSize = 14.sp, color = InkSecondary)
        Text("Moneda principal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple("PEN", "S/", "Sol peruano"),
                    Triple("USD", "$", "Dólar estadounidense")
                ).forEach { (code, sym, name) ->
                    val sel = currency == code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) InkPrimary.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { onCurrency(code) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(38.dp).clip(CircleShape).background(SurfaceChip), contentAlignment = Alignment.Center) {
                                Text(sym, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkPrimary)
                            }
                            Column {
                                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                                Text(code, fontSize = 11.5.sp, color = InkSecondary)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (sel) InkPrimary else Color.Transparent)
                                .border(1.5.dp, if (sel) InkPrimary else InkSecondary.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (sel) Icon(Icons.Outlined.Check, null, tint = OnInk, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Tipo de cambio editable (1 USD = ? PEN)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("S/", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = rateText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' || ch == ',' }) onRate(it) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(color = InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(InkPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StepMainGoal(name: String, selected: String, onSelect: (String) -> Unit) {
    val options = listOf(
        Triple("control", "Saber a dónde se va mi dinero", Icons.Outlined.Search),
        Triple("save", "Ahorrar para algo que quiero", Icons.Outlined.TrackChanges),
        Triple("debt", "Salir de mis deudas", Icons.Outlined.Key),
        Triple("cushion", "Tener un colchón por si acaso", Icons.Outlined.Shield),
        Triple("invest", "Empezar a invertir", Icons.Outlined.TrendingUp)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FloatingSquircleBadge(Icons.Outlined.TrackChanges)
        TwoToneHeadline("$name, ¿qué cambiaría ", "más", " tu dinero?")
        Text("Elige una", fontSize = 13.sp, color = InkSecondary)
        QuizCardGrid(options.take(4), setOf(selected), onSelect)
        QuizOptionCard(options[4].second, options[4].third, selected == options[4].first, Modifier.fillMaxWidth()) {
            onSelect(options[4].first)
        }
    }
}

@Composable
private fun StepTopSpending(selected: Set<String>, onToggle: (String) -> Unit) {
    val options = listOf(
        Triple("comer_fuera", "Comer fuera", Icons.Outlined.Restaurant),
        Triple("antojos", "Antojos", Icons.Outlined.Coffee),
        Triple("suscripciones", "Suscripciones", Icons.Outlined.Tv),
        Triple("delivery", "Comida a domicilio", Icons.Outlined.DeliveryDining),
        Triple("compras", "Compras", Icons.Outlined.ShoppingBag),
        Triple("salidas", "Salidas", Icons.Outlined.LocalActivity)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FloatingSquircleBadge(Icons.Outlined.Paid)
        TwoToneHeadline("¿En qué ", "se te va", " más el dinero?")
        Text("Elige hasta 3 (${selected.size}/3)", fontSize = 13.sp, color = InkSecondary)
        QuizCardGrid(options, selected, onToggle)
    }
}

@Composable
private fun StepPayFrequency(selected: String, onSelect: (String) -> Unit) {
    val options = listOf(
        Triple("weekly", "Cada semana", Icons.Outlined.CalendarMonth),
        Triple("biweekly", "Cada quincena", Icons.Outlined.EventRepeat),
        Triple("monthly", "Cada mes", Icons.Outlined.CalendarMonth),
        Triple("variable", "Sin sueldo fijo", Icons.Outlined.Shuffle),
        Triple("none", "Ahora no tengo ingresos", Icons.Outlined.Block)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FloatingSquircleBadge(Icons.Outlined.AccountBalanceWallet)
        TwoToneHeadline("¿Cada cuándo te ", "pagan", "?")
        Text("Para avisarte justo cuando te llega.", fontSize = 13.sp, color = InkSecondary)
        QuizCardGrid(options.take(4), setOf(selected), onSelect)
        QuizOptionCard(options[4].second, options[4].third, selected == options[4].first, Modifier.fillMaxWidth()) {
            onSelect(options[4].first)
        }
    }
}

@Composable
private fun StepMonthlyIncome(
    curCode: String,
    sym: String,
    income: Float,
    noIncome: Boolean,
    onIncomeChange: (Float) -> Unit,
    onToggleNoIncome: () -> Unit
) {
    val stepAmt = if (curCode == "PEN") 100f else 50f
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FloatingSquircleBadge(Icons.Outlined.Savings)
        TwoToneHeadline("¿Cuánto ", "ganas", "?")
        Text("Más o menos está bien. Con esto armamos tus presupuestos.", fontSize = 13.5.sp, color = InkSecondary)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = { onIncomeChange((income - stepAmt).coerceAtLeast(0f)) },
                shape = CircleShape,
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Remove, "Restar", tint = InkPrimary) }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (noIncome) "$sym 0" else "$curCode ${income.roundToInt()}",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.2).sp,
                    color = InkPrimary
                )
                Text("cada mes", fontSize = 12.5.sp, color = InkSecondary)
            }
            Surface(
                onClick = { onIncomeChange((income + stepAmt).coerceAtMost(30000f)) },
                shape = CircleShape,
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, "Sumar", tint = InkPrimary) }
            }
        }

        Slider(
            value = if (noIncome) 0f else income,
            onValueChange = { onIncomeChange((it / 50f).roundToInt() * 50f) },
            valueRange = 0f..15000f,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = InkPrimary,
                inactiveTrackColor = InkSecondary.copy(alpha = 0.25f)
            )
        )

        Surface(
            onClick = onToggleNoIncome,
            shape = RoundedCornerShape(18.dp),
            color = if (noIncome) InkPrimary else SurfaceChip,
            border = if (noIncome) null else BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ahora mismo no tengo ingresos", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = if (noIncome) OnInk else InkPrimary)
                if (noIncome) Icon(Icons.Outlined.Check, null, tint = OnInk, modifier = Modifier.size(18.dp))
            }
        }
        Text("Solo lo ves tú. Puedes editarlo cuando quieras.", fontSize = 11.5.sp, color = InkSecondary)
    }
}

@Composable
private fun StepLogMethod(selected: String, onSelect: (String) -> Unit) {
    val options = listOf(
        Triple("quick", "Con el Widget rápido", Icons.Outlined.FlashOn),
        Triple("cards", "Al pagar con tarjeta", Icons.Outlined.CreditCard),
        Triple("manual", "Escribiéndolo rápido", Icons.Outlined.Keyboard),
        Triple("easy", "Lo que sea más fácil", Icons.Outlined.TouchApp)
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FloatingSquircleBadge(Icons.Outlined.Checklist)
        TwoToneHeadline("¿Cómo te gustaría ", "anotar", " tus gastos?")
        Text("Elige una", fontSize = 13.sp, color = InkSecondary)
        QuizCardGrid(options, setOf(selected), onSelect)
    }
}

@Composable
private fun StepInitialBalances(
    sym: String,
    everyday: String,
    savings: String,
    invested: String,
    onEveryday: (String) -> Unit,
    onSavings: (String) -> Unit,
    onInvested: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TwoToneHeadline("Tus saldos ", "iniciales")
        Text("Opcional: déjalos en 0 y empieza a registrar tus movimientos reales hoy mismo.", fontSize = 13.sp, color = InkSecondary)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BalanceField("Saldo diario (efectivo / débito / Yape)", sym, everyday, onEveryday)
                BalanceField("Ahorros", sym, savings, onSavings)
                BalanceField("Invertido", sym, invested, onInvested)
            }
        }
    }
}

@Composable
private fun BalanceField(label: String, prefix: String, value: String, onValueChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(prefix, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = { next -> if (next.all { it.isDigit() || it == '.' || it == ',' }) onValueChange(next) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(color = InkPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(InkPrimary),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuizCardGrid(
    options: List<Triple<String, String, ImageVector>>,
    selected: Set<String>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (key, label, icon) ->
                    QuizOptionCard(label, icon, selected.contains(key), Modifier.weight(1f)) { onSelect(key) }
                }
            }
        }
    }
}

@Composable
private fun QuizOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) InkPrimary else SurfaceChip,
        border = if (selected) null else BorderStroke(1.dp, GlassBorder),
        modifier = modifier.scale(scale).minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (selected) OnInk.copy(alpha = 0.16f) else InkPrimary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) OnInk else InkPrimary, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) OnInk else InkPrimary,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp
            )
        }
    }
}
