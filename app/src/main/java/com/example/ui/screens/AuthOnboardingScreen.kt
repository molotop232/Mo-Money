package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CloudUiState
import com.example.ui.SyncStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.MeshGradientBackground
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip

@Composable
fun AuthCheckingScreen() {
    MeshGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MoBrandEmblem()
                CircularProgressIndicator(
                    color = InkPrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Preparando tu nube privada…",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
fun AuthSignInScreen(
    cloud: CloudUiState,
    onSignInClick: () -> Unit,
    onEnterDemo: (nickname: String, currency: String, mainGoal: String) -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val isBusy = cloud.status == SyncStatus.SIGNING_IN
    var step by remember { mutableStateOf(0) } // 0 = Bienvenida, 1 = Conociéndote, 2 = Demo o Google
    var nickname by remember { mutableStateOf("") }
    var preferredCurrency by remember { mutableStateOf("PEN") }
    var selectedGoal by remember { mutableStateOf("Controlar mis gastos") }

    val goalOptions = listOf(
        "Controlar mis gastos",
        "Ahorrar para una meta",
        "Ordenar deudas y préstamos",
        "Vigilar tarjetas y Yape"
    )

    androidx.activity.compose.BackHandler(enabled = step > 0) {
        step -= 1
    }

    MeshGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val passed = idx < step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> InkPrimary
                                        passed -> PositiveGreen
                                        else -> InkSecondary.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("auth_dark_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (IsDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (IsDarkMode) "Activar modo claro" else "Activar modo nocturno",
                        tint = InkPrimary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            MoBrandEmblem()
            Spacer(Modifier.height(16.dp))

            androidx.compose.animation.AnimatedContent(
                targetState = step,
                label = "introStep"
            ) { currentStep ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                text = "Mo Money",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.2).sp,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tu dinero, tus metas, tus tarjetas (incluyendo Yape) y tu nube privada en un solo lugar.",
                                fontSize = 14.5.sp,
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Spacer(Modifier.height(22.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    FeatureRow(
                                        icon = Icons.Outlined.Sync,
                                        tint = if (IsDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        title = "Todo sincronizado al instante",
                                        subtitle = "Movimientos, préstamos, suscripciones, metas con retiros editables y fondos personalizados."
                                    )
                                    FeatureRow(
                                        icon = Icons.Outlined.Computer,
                                        tint = if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                                        title = "Demo interactivo incluido",
                                        subtitle = "Prueba la app completa antes de vincular tu cuenta de Google o usar el monitor de PC."
                                    )
                                    FeatureRow(
                                        icon = Icons.Outlined.Lock,
                                        tint = PositiveGreen,
                                        title = "Privacidad total por cuenta",
                                        subtitle = "Cuando decidas conectarte con Google, tus datos reales se guardan bajo tu propia nube privada."
                                    )
                                }
                            }
                            Spacer(Modifier.height(22.dp))
                            Surface(
                                onClick = { step = 1 },
                                shape = CircleShape,
                                color = InkPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("intro_start_btn")
                            ) {
                                Text(
                                    text = "Conocerme y empezar",
                                    color = OnInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 15.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                onClick = { step = 2 },
                                shape = CircleShape,
                                color = SurfaceChip,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("intro_skip_to_connect_btn")
                            ) {
                                Text(
                                    text = "Ir directo a Demo o Google",
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }

                        1 -> {
                            Text(
                                text = "Queremos conocerte",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.8).sp,
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Personaliza tu experiencia inicial en segundos.",
                                fontSize = 13.5.sp,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "¿Cómo te gustaría que te llamemos?",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkSecondary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(SurfaceChip)
                                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicTextField(
                                            value = nickname,
                                            onValueChange = { if (it.length <= 32) nickname = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = InkPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            cursorBrush = SolidColor(InkPrimary),
                                            decorationBox = { inner ->
                                                if (nickname.isEmpty()) {
                                                    Text(
                                                        "Tu nombre o apodo (ej. Alex)",
                                                        color = InkSecondary.copy(alpha = 0.6f),
                                                        fontSize = 14.sp
                                                    )
                                                }
                                                inner()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("intro_nickname_input")
                                        )
                                    }

                                    Text(
                                        text = "Moneda principal",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CurrencyChoiceChip(
                                            label = "S/ Soles (PEN)",
                                            selected = preferredCurrency == "PEN",
                                            onClick = { preferredCurrency = "PEN" },
                                            modifier = Modifier.weight(1f).testTag("intro_currency_pen")
                                        )
                                        CurrencyChoiceChip(
                                            label = "$ Dólares (USD)",
                                            selected = preferredCurrency == "USD",
                                            onClick = { preferredCurrency = "USD" },
                                            modifier = Modifier.weight(1f).testTag("intro_currency_usd")
                                        )
                                    }

                                    Text(
                                        text = "¿Cuál es tu enfoque principal?",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkSecondary
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        goalOptions.forEach { goal ->
                                            val act = selectedGoal == goal
                                            Surface(
                                                onClick = { selectedGoal = goal },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (act) InkPrimary else SurfaceChip,
                                                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("intro_goal_${goal.hashCode()}")
                                            ) {
                                                Text(
                                                    text = goal,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (act) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (act) OnInk else InkPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = { step = 0 },
                                    shape = CircleShape,
                                    color = SurfaceChip,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("intro_back_step1_btn")
                                ) {
                                    Text(
                                        "Atrás",
                                        color = InkPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 14.dp)
                                    )
                                }
                                Surface(
                                    onClick = { step = 2 },
                                    shape = CircleShape,
                                    color = InkPrimary,
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("intro_next_step1_btn")
                                ) {
                                    Text(
                                        "Siguiente",
                                        color = OnInk,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 14.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            val greeting = nickname.trim().ifBlank { "amigo" }
                            Text(
                                text = "¡Listo, $greeting!",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.9).sp,
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Enfoque: $selectedGoal · Moneda: ${if (preferredCurrency == "USD") "$ USD" else "S/ PEN"}",
                                fontSize = 13.sp,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Paso final: elige cómo comenzar",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Puedes explorar primero el Demo interactivo con datos de ejemplo y conectar tu cuenta de Google cuando estés listo para guardar tus finanzas reales en la nube.",
                                        fontSize = 12.5.sp,
                                        color = InkSecondary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            if (!cloud.lastError.isNullOrBlank()) {
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertRedBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = cloud.lastError,
                                        color = AlertRed,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            // Option A: Connect Google Account
                            Surface(
                                onClick = { if (!isBusy) onSignInClick() },
                                shape = CircleShape,
                                color = InkPrimary,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("auth_google_sign_in_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 15.dp, horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = OnInk,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Conectando con Google…",
                                            color = OnInk,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "G",
                                                color = Color(0xFF2563EB),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "Conectar cuenta de Google",
                                            color = OnInk,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Option B: Interactive Demo Mode
                            Surface(
                                onClick = {
                                    if (!isBusy) {
                                        onEnterDemo(nickname, preferredCurrency, selectedGoal)
                                    }
                                },
                                shape = CircleShape,
                                color = PositiveGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, PositiveGreen.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("intro_enter_demo_btn")
                            ) {
                                Text(
                                    text = "Explorar Demo interactivo primero",
                                    color = PositiveGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 13.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "← Volver a personalizar",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkSecondary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { step = 1 }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Mo Money v${com.example.data.MoMoneyUpdateChecker.currentVersionName()} · Autor: Novoa",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                    modifier = Modifier.testTag("intro_author_footer")
                )
            }
        }
    }
}

@Composable
fun InitialSetupScreen(
    cloud: CloudUiState,
    onComplete: (
        currency: String,
        exchangeRate: Double,
        everydayDisplay: Double,
        savingsDisplay: Double,
        investedDisplay: Double,
        loadDemoData: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val context = LocalContext.current
    var currency by remember { mutableStateOf("PEN") }
    var rateText by remember { mutableStateOf("3.49") }
    var everydayText by remember { mutableStateOf("0") }
    var savingsText by remember { mutableStateOf("0") }
    var investedText by remember { mutableStateOf("0") }
    val sym = if (currency == "PEN") "S/" else "$"
    val isBusy = cloud.status == SyncStatus.SYNCING

    MeshGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hola, ${cloud.user.displayName.substringBefore(" ").ifBlank { "bienvenido" }}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.7).sp,
                        color = InkPrimary
                    )
                    Text(
                        text = cloud.user.email,
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("setup_dark_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (IsDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Cambiar tema",
                        tint = InkPrimary
                    )
                }
            }

            Text(
                text = "Configura tu cuenta personal para comenzar con tus propios datos. Todo se guardará en tu nube privada y estará listo para monitorear en PC.",
                fontSize = 13.5.sp,
                color = InkSecondary,
                lineHeight = 19.sp
            )

            // Currency & exchange rate
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Moneda principal y tipo de cambio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyChoiceChip(
                        label = "S/ Soles (PEN)",
                        selected = currency == "PEN",
                        onClick = { currency = "PEN" },
                        modifier = Modifier.weight(1f).testTag("setup_currency_pen")
                    )
                    CurrencyChoiceChip(
                        label = "$ Dólares (USD)",
                        selected = currency == "USD",
                        onClick = { currency = "USD" },
                        modifier = Modifier.weight(1f).testTag("setup_currency_usd")
                    )
                }
                Spacer(Modifier.height(12.dp))
                SetupAmountField(
                    label = "Tipo de cambio (1 USD = ? PEN)",
                    prefix = "S/",
                    value = rateText,
                    onValueChange = { rateText = it },
                    testTag = "setup_exchange_rate_input"
                )
            }

            // Starting real balances
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Saldos iniciales reales", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(
                    text = "Puedes dejarlos en 0 y editarlos cuando quieras.",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
                Spacer(Modifier.height(10.dp))
                SetupAmountField(
                    label = "Saldo diario (efectivo / débito / Yape)",
                    prefix = sym,
                    value = everydayText,
                    onValueChange = { everydayText = it },
                    testTag = "setup_everyday_input"
                )
                Spacer(Modifier.height(10.dp))
                SetupAmountField(
                    label = "Ahorros",
                    prefix = sym,
                    value = savingsText,
                    onValueChange = { savingsText = it },
                    testTag = "setup_savings_input"
                )
                Spacer(Modifier.height(10.dp))
                SetupAmountField(
                    label = "Invertido",
                    prefix = sym,
                    value = investedText,
                    onValueChange = { investedText = it },
                    testTag = "setup_invested_input"
                )
            }

            if (!cloud.lastError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AlertRedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = cloud.lastError,
                        color = AlertRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // Primary clean start button
            Surface(
                onClick = {
                    if (!isBusy) {
                        val rate = rateText.replace(',', '.').toDoubleOrNull() ?: 3.49
                        val everyday = everydayText.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val savings = savingsText.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val invested = investedText.replace(',', '.').toDoubleOrNull() ?: 0.0
                        onComplete(currency, rate, everyday, savings, invested, false)
                    }
                },
                shape = CircleShape,
                color = InkPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("setup_start_clean_btn")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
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

            // Optional sample data exploration button
            Surface(
                onClick = {
                    if (!isBusy) {
                        val rate = rateText.replace(',', '.').toDoubleOrNull() ?: 3.49
                        onComplete(currency, rate, 0.0, 0.0, 0.0, true)
                    }
                },
                shape = CircleShape,
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("setup_load_demo_btn")
            ) {
                Text(
                    text = "Cargar datos de ejemplo para explorar",
                    color = InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Usar otra cuenta de Google",
                    color = InkSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSignOut() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("setup_switch_account_btn")
                )
            }
            // Keep context lint clean if needed later
            Spacer(Modifier.height(if (context.packageName.isNotEmpty()) 8.dp else 8.dp))
        }
    }
}

@Composable
private fun MoBrandEmblem() {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    if (IsDarkMode) listOf(Color(0xFF1F2937), Color(0xFF111827))
                    else listOf(Color(0xFF17171A), Color(0xFF2D2A3A))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Mo",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.2).sp
        )
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = InkSecondary,
                lineHeight = 16.5.sp
            )
        }
    }
}

@Composable
private fun CurrencyChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) InkPrimary else SurfaceChip,
        border = if (selected) null else BorderStroke(1.dp, GlassBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) OnInk else InkPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp)
        )
    }
}

@Composable
private fun SetupAmountField(
    label: String,
    prefix: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(prefix, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    if (next.all { it.isDigit() || it == '.' || it == ',' }) {
                        onValueChange(next)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = InkPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(InkPrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
        }
    }
}
