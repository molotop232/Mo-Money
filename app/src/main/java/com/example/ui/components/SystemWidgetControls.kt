package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyState
import com.example.ui.WidgetSystemState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip
import com.example.widget.MoMoneyWidgetBridge

/**
 * Controls for pinning native Mo Money App Widgets to the Home Screen / Lock Screen
 * and toggling the persistent Notification Bar / Lock Screen quick-control widget.
 */
@Composable
fun SystemWidgetPlacementCards(
    state: MoMoneyState,
    widgetSystem: WidgetSystemState,
    onToggleNotifWidget: (Boolean) -> Unit,
    onToggleLockScreenPublic: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedOnce = false
            onToggleNotifWidget(true)
        } else {
            permissionDeniedOnce = true
            onRefreshStatus()
            onShowMessage("Activa el permiso de notificaciones para mostrar el widget en la barra.")
        }
    }

    val handleNotifToggle = {
        val next = !widgetSystem.notifEnabled
        if (next) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !MoMoneyWidgetBridge.hasNotificationPermission(context)
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onToggleNotifWidget(true)
            }
        } else {
            onToggleNotifWidget(false)
        }
    }

    // 1. Home Screen & Lock Screen (Pantalla de inicio / encendido)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(SurfaceChip)
                        .border(1.dp, GlassBorder, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Widgets, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        "Pantalla de inicio y bloqueo",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        "Widgets nativos 2×2 y 4×2 en vivo",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (widgetSystem.placedWidgetsCount > 0) PositiveEmerald.copy(alpha = 0.14f) else SurfaceChip)
                    .border(
                        1.dp,
                        if (widgetSystem.placedWidgetsCount > 0) PositiveEmerald.copy(alpha = 0.35f) else GlassBorder,
                        CircleShape
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    if (widgetSystem.placedWidgetsCount > 0) "${widgetSystem.placedWidgetsCount} activo(s)" else "Sin añadir",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (widgetSystem.placedWidgetsCount > 0) PositiveGreen else InkSecondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Al tocar − Gasto o + Ingreso se abre una mini ventana flotante sobre tu pantalla con monto, categoría y método de pago, sin abrir la app ni mostrar saldos.",
            fontSize = 11.5.sp,
            color = InkSecondary,
            lineHeight = 16.5.sp
        )

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassButton(
                onClick = {
                    val requested = MoMoneyWidgetBridge.requestPinWidget(context, wide = false)
                    onShowMessage(
                        if (requested) "Confirma para anclar el widget 2×2 en tu inicio"
                        else "Mantén presionada tu pantalla de inicio → Widgets → Mo Money (2×2)"
                    )
                    onRefreshStatus()
                },
                style = GlassStyle.Obsidian,
                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 10.dp),
                modifier = Modifier.weight(1f).testTag("widget_pin_compact_btn")
            ) {
                Icon(Icons.Outlined.PushPin, contentDescription = null, tint = OnInk, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "Añadir 2×2",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            LiquidGlassButton(
                onClick = {
                    val requested = MoMoneyWidgetBridge.requestPinWidget(context, wide = true)
                    onShowMessage(
                        if (requested) "Confirma para anclar el widget 4×2 en tu inicio"
                        else "Mantén presionada tu pantalla de inicio → Widgets → Mo Money (4×2)"
                    )
                    onRefreshStatus()
                },
                style = GlassStyle.Clear,
                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 10.dp),
                modifier = Modifier.weight(1f).testTag("widget_pin_wide_btn")
            ) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "Añadir 4×2",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Consejo: si tu lanzador no muestra la ventana automática, mantén pulsado un espacio vacío del inicio → Widgets → Mo Money.",
            fontSize = 10.5.sp,
            color = InkSecondary,
            lineHeight = 14.5.sp
        )
    }

    // 2. Notification Bar & Lock Screen (Barra de notificaciones y pantalla de encendido)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(SurfaceChip)
                        .border(1.dp, GlassBorder, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        "Barra de notificaciones",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        "Escribe monto y nota directo sin abrir nada",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
            }
            IosSwitch(
                checked = widgetSystem.notifEnabled && widgetSystem.hasPermission,
                onCheckedChange = handleNotifToggle,
                testTag = "widget_notif_bar_switch"
            )
        }

        Spacer(Modifier.height(10.dp))

        // Live preview of the notification bar / lock screen widget
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(13.dp))
                    Text("Mo Money · Barra y bloqueo", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
                }
                Text(
                    if (widgetSystem.notifEnabled && widgetSystem.hasPermission) "ACTIVO" else "VISTA PREVIA",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (widgetSystem.notifEnabled && widgetSystem.hasPermission) PositiveGreen else InkSecondary
                )
            }
            Text("Mo Money · Registro rápido", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text("Toca Gasto o Ingreso y escribe monto + nota aquí mismo", fontSize = 10.5.sp, color = InkSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 2.dp)) {
                Text("− Gasto", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text("+ Ingreso", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PositiveGreen)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                Column {
                    Text(
                        "Visible en pantalla de encendido",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary
                    )
                    Text(
                        if (widgetSystem.lockScreenPublic) "Muestra los botones rápidos al encender"
                        else "Oculto hasta desbloquear",
                        fontSize = 10.5.sp,
                        color = InkSecondary
                    )
                }
            }
            IosSwitch(
                checked = widgetSystem.lockScreenPublic,
                onCheckedChange = { onToggleLockScreenPublic(!widgetSystem.lockScreenPublic) },
                testTag = "widget_lockscreen_public_switch"
            )
        }

        if (permissionDeniedOnce || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !widgetSystem.hasPermission)) {
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        onShowMessage("Abre Ajustes → Aplicaciones → Mo Money → Notificaciones")
                    }
                },
                shape = CircleShape,
                color = AlertRed.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("widget_open_notif_settings_btn")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, tint = AlertRed, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Activar permiso en Ajustes",
                        color = AlertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // 3. Android Top Quick Settings Control Panel ("Panel de control superior")
    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(SurfaceChip)
                        .border(1.dp, GlassBorder, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.DashboardCustomize, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        "Panel de control superior",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        "Icono rápido junto a Wi‑Fi y Linterna",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Agrega el botón de Mo Money a tu panel de controles rápidos superior. Al tocarlo desde cualquier pantalla abre la mini ventana flotante sin abrir la app.",
            fontSize = 11.5.sp,
            color = InkSecondary,
            lineHeight = 16.5.sp
        )

        Spacer(Modifier.height(12.dp))
        LiquidGlassButton(
            onClick = {
                MoMoneyWidgetBridge.requestAddQuickSettingsTile(context) { msg ->
                    onShowMessage(msg)
                }
            },
            style = GlassStyle.Obsidian,
            contentPadding = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_add_qs_tile_btn")
        ) {
            Icon(Icons.Outlined.DashboardCustomize, contentDescription = null, tint = OnInk, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Añadir al panel de control",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = OnInk
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "También disponible deslizando el panel superior → Editar → Añadir un control → Mo Money.",
            fontSize = 10.5.sp,
            color = InkSecondary,
            lineHeight = 14.5.sp
        )
    }
}
