package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlertKind
import com.example.data.AlertSeverity
import com.example.data.AppScreen
import com.example.data.MoMoneyAlertEngine
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyState
import com.example.data.MoMoneyStateMigration
import com.example.data.MoMoneyUpdateChecker
import com.example.data.UpdateCheckResult
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.ui.platform.LocalContext
import com.example.ui.ActiveSheet
import com.example.ui.CloudUiState
import com.example.ui.MoMoneyViewModel
import com.example.ui.WidgetSystemState
import com.example.ui.auth.BiometricLockHelper
import com.example.widget.MoMoneyWidgetBridge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip

/**
 * Notifications drawer listing smart alerts (1–2 day loan & subscription due notices,
 * budget limit warnings), alert rules, and the latest 5 movements.
 */
@Composable
fun NotificationsSheet(
    state: MoMoneyState,
    vm: MoMoneyViewModel
) {
    val latestFive = remember(state.transactions) { state.transactions.take(5) }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(19.dp))
        }
        Column {
            Text("Últimos movimientos", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text("Tus 5 movimientos más recientes en tiempo real", fontSize = 12.sp, color = InkSecondary)
        }
    }

    // 3. Latest 5 transactions
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Últimos 5 movimientos", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Spacer(Modifier.height(6.dp))
        if (latestFive.isEmpty()) {
            Text(
                "Aún no tienes movimientos registrados. Cuando agregues gastos o ingresos aparecerán aquí.",
                fontSize = 12.5.sp,
                color = InkSecondary,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            latestFive.forEachIndexed { idx, tx ->
                if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                val cat = MoMoneyCategories.get(tx.cat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.openSheet(ActiveSheet.TransactionDetail(tx.id)) }
                        .padding(vertical = 9.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconBox(cat, size = 36.dp, iconSize = 16.dp, cornerRadius = 11.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${MoMoneyCalculations.formatDateLabelEs(tx.dateISO)} · ${tx.time} · ${tx.account}",
                                fontSize = 10.5.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${if (tx.amount > 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, tx.amount, showCents = state.userProfile.showCents)}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.amount > 0) PositiveGreen else InkPrimary
                    )
                }
            }
        }
    }

    Surface(
        onClick = {
            vm.closeSheet()
            vm.navigate(AppScreen.ACTIVITY)
        },
        shape = CircleShape,
        color = InkPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("notifications_view_all_btn")
    ) {
        Text(
            "Ver toda la actividad",
            color = OnInk,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}

/**
 * Settings gear sheet for customizing interface style, accent theme, currency, decimals,
 * and giving the user's profile a custom character icon/emoji & personality.
 */
@Composable
fun SettingsSheet(
    state: MoMoneyState,
    cloud: CloudUiState,
    widgetSystem: WidgetSystemState,
    vm: MoMoneyViewModel
) {
    val profile = state.userProfile
    val context = LocalContext.current
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val manifestUrl by vm.updateManifestUrl.collectAsStateWithLifecycle()
    var manifestDraft by remember { mutableStateOf(manifestUrl) }
    LaunchedEffect(manifestUrl) {
        if (manifestUrl != manifestDraft) manifestDraft = manifestUrl
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setNotifWidgetEnabled(true)
        else {
            vm.refreshWidgetSystemStatus()
            vm.showToast("Permite las notificaciones para activar la barra rápida.")
        }
    }
    var nicknameDraft by remember { mutableStateOf(profile.nickname) }
    LaunchedEffect(profile.nickname) {
        if (profile.nickname != nicknameDraft) nicknameDraft = profile.nickname
    }
    var emojiDraft by remember { mutableStateOf(profile.customEmoji) }
    LaunchedEffect(profile.customEmoji) {
        if (profile.customEmoji != emojiDraft) emojiDraft = profile.customEmoji
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Tune, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(19.dp))
        }
        Column {
            Text("Personalización y estilo", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text("Ajusta la interfaz, tu icono y tus preferencias", fontSize = 12.sp, color = InkSecondary)
        }
    }

    // 1. Custom User Character Avatar & Nickname
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatarBadge(
                profile = profile,
                initials = cloud.user.initials,
                size = 54.dp,
                borderWidth = 2.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tu apodo o saludo", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceChip)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = nicknameDraft,
                        onValueChange = { next ->
                            if (next.length <= 24) {
                                nicknameDraft = next
                                vm.updateUserProfile { it.copy(nickname = next) }
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(InkPrimary),
                        decorationBox = { inner ->
                            if (nicknameDraft.isEmpty()) Text("Ej. Cristhian", color = InkSecondary.copy(alpha = 0.5f), fontSize = 14.sp)
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_nickname_input")
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Icono de personalidad", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileThemeCatalog.avatarIcons.forEach { (key, label, icon) ->
                val sel = profile.avatarIcon == key
                Surface(
                    onClick = { vm.updateUserProfile { it.copy(avatarIcon = key) } },
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) InkPrimary else SurfaceChip,
                    border = if (sel) null else BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (icon != null) {
                            Icon(icon, contentDescription = label, tint = if (sel) OnInk else InkPrimary, modifier = Modifier.size(18.dp))
                        } else {
                            Text(cloud.user.initials, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) OnInk else InkPrimary)
                        }
                        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = if (sel) OnInk else InkSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("O emoji:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceChip)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = emojiDraft,
                    onValueChange = { next ->
                        val trimmed = next.take(4)
                        emojiDraft = trimmed
                        vm.updateUserProfile {
                            it.copy(
                                customEmoji = trimmed,
                                avatarIcon = if (trimmed.isNotBlank()) "custom" else "initials"
                            )
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = InkPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(InkPrimary),
                    decorationBox = { inner ->
                        if (emojiDraft.isEmpty()) Text("Ej. 🚀 🦁 😎 ✨", color = InkSecondary.copy(alpha = 0.55f), fontSize = 12.5.sp)
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_emoji_input")
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Color del avatar", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileThemeCatalog.avatarColors.forEach { (key, grad) ->
                val sel = profile.avatarColorKey == key
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(grad))
                        .border(if (sel) 2.5.dp else 1.dp, if (sel) InkPrimary else GlassBorder, CircleShape)
                        .clickable { vm.updateUserProfile { it.copy(avatarColorKey = key) } },
                    contentAlignment = Alignment.Center
                ) {
                    if (sel) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    // 2. Interface Style & Accent
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Apariencia e interfaz", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (IsDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Text("Modo nocturno", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
            IosSwitch(checked = IsDarkMode, onCheckedChange = vm::toggleDarkMode, testTag = "settings_dark_mode_switch")
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Text("Mostrar céntimos", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
            IosSwitch(
                checked = profile.showCents,
                onCheckedChange = { vm.updateUserProfile { it.copy(showCents = !it.showCents) } },
                testTag = "settings_cents_switch"
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("Acento visual", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileThemeCatalog.accentStyles.forEach { (key, label, col) ->
                val sel = profile.accentKey == key
                Surface(
                    onClick = { vm.updateUserProfile { it.copy(accentKey = key) } },
                    shape = CircleShape,
                    color = if (sel) col else SurfaceChip,
                    border = if (sel) null else BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (sel) Color.White else col))
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else InkPrimary)
                    }
                }
            }
        }
    }

    // 2.2 Privacy & Biometric App Lock
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Seguridad y privacidad", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.VisibilityOff, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Column {
                    Text("Modo discreto", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Oculta saldos y montos con un toque", fontSize = 10.5.sp, color = InkSecondary)
                }
            }
            IosSwitch(
                checked = profile.discreetMode,
                onCheckedChange = { vm.toggleDiscreetMode() },
                testTag = "settings_discreet_mode_switch"
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Fingerprint, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Column {
                    Text("Bloqueo biométrico / PIN", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Solicita huella, rostro o PIN al abrir", fontSize = 10.5.sp, color = InkSecondary)
                }
            }
            IosSwitch(
                checked = profile.biometricLockEnabled,
                onCheckedChange = {
                    val next = !profile.biometricLockEnabled
                    if (!next) {
                        vm.setBiometricLockEnabled(false)
                    } else {
                        val activity = BiometricLockHelper.findFragmentActivity(context)
                        if (activity != null && BiometricLockHelper.canAuthenticate(context)) {
                            BiometricLockHelper.authenticate(
                                activity = activity,
                                title = "Activar bloqueo biométrico",
                                subtitle = "Confirma tu identidad para proteger Mo Money",
                                onSuccess = { vm.setBiometricLockEnabled(true) },
                                onError = { msg -> vm.showToast(msg) }
                            )
                        } else {
                            vm.showToast("Configura una huella o PIN de bloqueo en tu teléfono primero.")
                        }
                    }
                },
                testTag = "settings_biometric_lock_switch"
            )
        }
    }

    // 2.3 Subcarpeta: Ajustes de alertas y avisos
    AlertsSettingsSection(state, vm)

    // 2.5 Home Screen, Lock Screen & Notification Bar Widget
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Widget en inicio y notificaciones", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.NotificationsActive, null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Column {
                    Text("Barra de notificaciones", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Visible también en pantalla de encendido", fontSize = 10.5.sp, color = InkSecondary)
                }
            }
            IosSwitch(
                checked = widgetSystem.notifEnabled && widgetSystem.hasPermission,
                onCheckedChange = {
                    val next = !widgetSystem.notifEnabled
                    if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !MoMoneyWidgetBridge.hasNotificationPermission(context)
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.setNotifWidgetEnabled(next)
                    }
                },
                testTag = "settings_notif_widget_switch"
            )
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            onClick = {
                vm.closeSheet()
                vm.navigate(AppScreen.WIDGET)
            },
            shape = CircleShape,
            color = SurfaceChip,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("settings_open_widget_screen_btn")
        ) {
            Row(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Widgets, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text("Anclar widget en inicio o bloqueo", color = InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // 3. Version & Continuous Updates
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mo_money_fg_crop),
                    contentDescription = "Icono de Mo Money",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                )
                Column {
                    Text(
                        "Versión v${MoMoneyUpdateChecker.currentVersionName()}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        MoMoneyUpdateChecker.apkDisplayFileName(MoMoneyUpdateChecker.currentVersionName()),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSecondary
                    )
                    Text(
                        "Build ${MoMoneyUpdateChecker.currentVersionCode()} · Esquema v${MoMoneyStateMigration.CURRENT_SCHEMA_VERSION} · Autor: Novoa",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary,
                        modifier = Modifier.testTag("settings_author_label")
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(PositiveGreen.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    "Datos protegidos",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PositiveGreen
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        val statusMsg = when (val st = updateState) {
            UpdateCheckResult.Idle -> "Al actualizar sobre esta app conservarás todo tu historial y cuentas."
            UpdateCheckResult.Checking -> "Consultando última versión..."
            is UpdateCheckResult.UpToDate -> "Estás en la versión más reciente (v${st.localVersion})."
            is UpdateCheckResult.NoManifestConfigured ->
                "Versión local v${st.localVersion} activa. Opcionalmente enlaza tu version.json remoto abajo."
            is UpdateCheckResult.UpdateAvailable ->
                "Disponible v${st.manifest.version} (${MoMoneyUpdateChecker.apkDisplayFileName(st.manifest.version)}): ${st.manifest.notes.ifBlank { "Nueva versión lista para instalar sin perder datos." }}"
            is UpdateCheckResult.Error -> st.message
        }
        Text(
            statusMsg,
            fontSize = 11.5.sp,
            color = if (updateState is UpdateCheckResult.UpdateAvailable) PositiveGreen else InkSecondary
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = manifestDraft,
                onValueChange = { next ->
                    manifestDraft = next
                    vm.saveUpdateManifestUrl(next)
                },
                singleLine = true,
                textStyle = TextStyle(color = InkPrimary, fontSize = 12.sp),
                cursorBrush = SolidColor(InkPrimary),
                decorationBox = { inner ->
                    if (manifestDraft.isEmpty()) {
                        Text(
                            "URL de version.json (opcional)",
                            color = InkSecondary.copy(alpha = 0.55f),
                            fontSize = 11.5.sp
                        )
                    }
                    inner()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_url_input")
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { vm.checkForUpdates(silent = false) },
                shape = CircleShape,
                color = InkPrimary,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_check_updates_btn")
            ) {
                Text(
                    if (updateState is UpdateCheckResult.Checking) "Buscando..." else "Buscar actualizaciones",
                    color = OnInk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp)
                )
            }
            if (updateState is UpdateCheckResult.UpdateAvailable) {
                val avail = updateState as UpdateCheckResult.UpdateAvailable
                Surface(
                    onClick = { vm.openUpdateDownload(context) },
                    shape = CircleShape,
                    color = PositiveGreen,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_apply_update_btn")
                ) {
                    Text(
                        "Actualizar v${avail.manifest.version}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp)
                    )
                }
            }
        }
    }

    // 3.5 Edit Account Balances directly
    Surface(
        onClick = { vm.openSheet(ActiveSheet.EditAccounts) },
        shape = CircleShape,
        color = SurfaceChip,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("settings_edit_accounts_btn")
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Ajustar saldos de cuentas", color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    // 4. Re-run onboarding quiz
    Surface(
        onClick = { vm.reopenOnboarding() },
        shape = CircleShape,
        color = SurfaceChip,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("settings_reopen_onboarding_btn")
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Replay, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Volver a configurar mi perfil", color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AlertsSettingsSection(
    state: MoMoneyState,
    vm: MoMoneyViewModel
) {
    val context = LocalContext.current
    val profile = state.userProfile
    var expanded by remember { mutableStateOf(false) }
    val activeAlerts = remember(
        state.loans,
        state.subscriptions,
        state.creditCards,
        state.transactions,
        state.budgetLimits,
        state.userProfile
    ) {
        MoMoneyAlertEngine.evaluateAlerts(state)
    }
    val alertPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.triggerAlertCheckNow()
        else {
            vm.refreshWidgetSystemStatus()
            vm.showToast("Permite las notificaciones para recibir alertas.")
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                Column {
                    Text("Ajustes de alertas y avisos", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        if (activeAlerts.isNotEmpty()) "${activeAlerts.size} alertas activas · Toca para configurar"
                        else "Configura recordatorios y límites de presupuesto",
                        fontSize = 10.5.sp,
                        color = if (activeAlerts.isNotEmpty()) AlertRed else InkSecondary
                    )
                }
            }
            Surface(shape = CircleShape, color = SurfaceChip) {
                Text(
                    if (expanded) "Ocultar" else "Abrir",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = InkPrimary.copy(alpha = 0.08f))
            Spacer(Modifier.height(10.dp))

            if (activeAlerts.isNotEmpty()) {
                Text("Alertas actuales detectadas", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                Spacer(Modifier.height(6.dp))
                activeAlerts.forEachIndexed { idx, alert ->
                    if (idx > 0) HorizontalDivider(color = InkPrimary.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                vm.closeSheet()
                                vm.navigate(alert.targetScreen)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AlertRed.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = AlertRed, modifier = Modifier.size(15.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(alert.subtitle, fontSize = 10.5.sp, color = InkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = InkPrimary.copy(alpha = 0.08f))
                Spacer(Modifier.height(10.dp))
            }

            Text("Reglas de aviso automático", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Préstamos (1–2 días antes)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Avisar antes de cuotas por pagar o cobrar", fontSize = 10.sp, color = InkSecondary)
                }
                IosSwitch(
                    checked = profile.alertLoansDue,
                    onCheckedChange = { vm.updateUserProfile { it.copy(alertLoansDue = !it.alertLoansDue) } },
                    testTag = "alert_toggle_loans"
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Suscripciones y pagos fijos (1–2 días antes)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Recordatorio de renovaciones, sueldos y pagos fijos", fontSize = 10.sp, color = InkSecondary)
                }
                IosSwitch(
                    checked = profile.alertSubscriptionsDue,
                    onCheckedChange = { vm.updateUserProfile { it.copy(alertSubscriptionsDue = !it.alertSubscriptionsDue) } },
                    testTag = "alert_toggle_subs"
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tarjetas de crédito (1–2 días antes)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Recordar fechas límite de pago con saldo pendiente", fontSize = 10.sp, color = InkSecondary)
                }
                IosSwitch(
                    checked = profile.alertCreditCardsDue,
                    onCheckedChange = { vm.updateUserProfile { it.copy(alertCreditCardsDue = !it.alertCreditCardsDue) } },
                    testTag = "alert_toggle_cards"
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Límite de presupuestos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("Alertar al llegar al tope de gasto", fontSize = 10.sp, color = InkSecondary)
                }
                IosSwitch(
                    checked = profile.alertBudgetNearLimit,
                    onCheckedChange = { vm.updateUserProfile { it.copy(alertBudgetNearLimit = !it.alertBudgetNearLimit) } },
                    testTag = "alert_toggle_budgets"
                )
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !MoMoneyWidgetBridge.hasNotificationPermission(context)
                    ) {
                        alertPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.triggerAlertCheckNow()
                    }
                },
                shape = CircleShape,
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("alerts_send_now_btn")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Enviar avisos al teléfono ahora",
                        color = InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
