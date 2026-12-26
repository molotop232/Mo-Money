package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ActiveSheet
import com.example.ui.CloudUiState
import com.example.ui.MoMoneyViewModel
import com.example.ui.SyncStatus
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip

@Composable
fun ProfileSyncSheet(
    state: com.example.data.MoMoneyState,
    cloud: CloudUiState,
    vm: MoMoneyViewModel
) {
    val context = LocalContext.current
    val isSignedIn = cloud.user.isSignedIn
    val isBusy = cloud.status == SyncStatus.SIGNING_IN || cloud.status == SyncStatus.SYNCING

    Text(
        text = "Perfil, Google & Sync PC",
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = InkPrimary
    )
    Text(
        text = "Sincroniza tus movimientos en tiempo real entre Android y PC con tu cuenta de Google.",
        fontSize = 12.5.sp,
        color = InkSecondary
    )

    // 1. Google Account card
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatarBadge(
                profile = state.userProfile,
                initials = cloud.user.initials,
                size = 48.dp,
                borderWidth = 2.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isSignedIn -> cloud.user.displayName.ifBlank { "Cuenta Google" }
                        cloud.isDemo -> state.userProfile.nickname.ifBlank { "Modo Demo" }
                        else -> "Sin cuenta conectada"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isSignedIn -> cloud.user.email
                        cloud.isDemo -> "Modo Demo · Conecta Google para guardar tus datos reales"
                        else -> "Modo local automático en este dispositivo"
                    },
                    fontSize = 12.sp,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            onClick = { vm.openSheet(ActiveSheet.Settings) },
            shape = CircleShape,
            color = SurfaceChip,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_customize_avatar_btn")
        ) {
            Text(
                text = "Personalizar icono y estilo",
                color = InkPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 9.dp)
            )
        }
        Spacer(Modifier.height(10.dp))

        if (!isSignedIn) {
            Surface(
                onClick = { if (!isBusy) vm.signInWithGoogle(context) },
                shape = CircleShape,
                color = InkPrimary,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("google_sign_in_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (cloud.status == SyncStatus.SIGNING_IN) {
                        CircularProgressIndicator(
                            color = OnInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Conectando…", color = OnInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color(0xFF2563EB), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Conectar con Google",
                            color = OnInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { if (!isBusy) vm.syncNow() },
                    shape = CircleShape,
                    color = InkPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sync_now_button")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = "Sincronizar ahora",
                            tint = OnInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (cloud.status == SyncStatus.SYNCING) "Sync…" else "Sincronizar",
                            color = OnInk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    onClick = { vm.signOutGoogle(context) },
                    shape = CircleShape,
                    color = SurfaceChip,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("google_sign_out_button")
                ) {
                    Text(
                        text = "Cerrar sesión",
                        color = InkPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 11.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    // 2. Real-time sync status card
    val (statusLabel, statusColor, statusIcon) = when (cloud.status) {
        SyncStatus.SYNCED -> Triple(
            if (cloud.lastSyncedLabel.isNotBlank()) "En vivo · Última sync ${cloud.lastSyncedLabel}" else "Sincronizado en vivo",
            PositiveGreen,
            Icons.Outlined.CloudDone
        )
        SyncStatus.SYNCING -> Triple("Sincronizando con la nube…", Color(0xFF2563EB), Icons.Outlined.CloudSync)
        SyncStatus.SIGNING_IN -> Triple("Iniciando sesión con Google…", Color(0xFF2563EB), Icons.Outlined.CloudSync)
        SyncStatus.ERROR -> Triple(cloud.lastError ?: "Error de sincronización", AlertRed, Icons.Outlined.CloudOff)
        SyncStatus.LOCAL_ONLY -> Triple("Guardado local activo (sin nube)", InkSecondary, Icons.Outlined.CloudOff)
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Estado de la nube", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(statusLabel, fontSize = 11.5.sp, color = statusColor, fontWeight = FontWeight.Medium)
            }
            if (isSignedIn && cloud.status == SyncStatus.SYNCED) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(PositiveEmerald)
                )
            }
        }
    }

    // 3. Google Drive Backup actions
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Respaldo en Google Drive", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Guarda una copia completa en tu Drive o compártela. La sincronización instantánea Android ↔ PC funciona en la nube.",
            fontSize = 11.5.sp,
            color = InkSecondary
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { vm.exportJsonBackup(context) },
                shape = RoundedCornerShape(14.dp),
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("drive_backup_json_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("JSON Drive", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                }
            }
            Surface(
                onClick = { vm.exportExcel(context) },
                shape = RoundedCornerShape(14.dp),
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("drive_backup_excel_button")
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = PositiveGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Excel Drive", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                }
            }
        }
    }

    // 4. PC Companion export
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Computer, contentDescription = null, tint = if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5), modifier = Modifier.size(18.dp))
            Text("App para PC en tiempo real", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Envía el archivo MoMoney_PC_Sync.html a tu computadora e inicia sesión con la misma cuenta de Google para ver y registrar movimientos al instante.",
            fontSize = 11.5.sp,
            color = InkSecondary
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            onClick = { vm.exportPcCompanion(context) },
            shape = CircleShape,
            color = if (IsDarkMode) Color(0xFF282B52) else Color(0xFFE0E7FF),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("export_pc_companion_button")
        ) {
            Row(
                modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.Computer, contentDescription = null, tint = if (IsDarkMode) Color(0xFFC7D2FE) else Color(0xFF3730A3), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Compartir app PC (.html)",
                    color = if (IsDarkMode) Color(0xFFC7D2FE) else Color(0xFF3730A3),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Appearance card (Night Mode)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (IsDarkMode) Color(0x33FBBF24) else Color(0x1F4F46E5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (IsDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = if (IsDarkMode) Color(0xFFFBBF24) else Color(0xFF4F46E5),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text("Modo nocturno", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        if (IsDarkMode) "Cristal oscuro optimizado" else "Cristal pastel luminoso",
                        fontSize = 11.sp,
                        color = InkSecondary
                    )
                }
            }
            IosSwitch(
                checked = IsDarkMode,
                onCheckedChange = vm::toggleDarkMode,
                testTag = "profile_dark_mode_switch"
            )
        }
    }

    // 5. Optional demo preview & clean wipe-to-zero
    Surface(
        onClick = { vm.loadDemoData() },
        shape = CircleShape,
        color = SurfaceChip,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("profile_load_demo_button")
    ) {
        Text(
            text = "Cargar datos de ejemplo (opcional)",
            color = InkPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 11.dp)
        )
    }

    Surface(
        onClick = { vm.openSheet(ActiveSheet.ConfirmReset) },
        shape = CircleShape,
        color = AlertRedBg,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("profile_open_reset_button")
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Empezar desde cero (borrar datos)", color = AlertRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
