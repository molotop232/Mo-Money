package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.SubscriptionItem
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.SheetBg
import java.util.Calendar
import java.util.Locale

data class SubscriptionPreset(
    val providerKey: String,
    val label: String,
    val defaultName: String,
    val category: String,
    val colorHex: Long,
    val suggestedUsd: Double,
    val defaultNote: String
)

object SubscriptionCatalog {
    val CATEGORIES: List<Pair<String, String>> = listOf(
        "all" to "Todas",
        "streaming" to "Streaming",
        "musica" to "Música",
        "servicios" to "Luz / Agua",
        "internet" to "Internet",
        "telefonia" to "Pospago",
        "otros" to "Otras"
    )

    val FORM_CATEGORIES: List<Pair<String, String>> = listOf(
        "streaming" to "Streaming",
        "musica" to "Música",
        "servicios" to "Luz / Agua",
        "internet" to "Internet",
        "telefonia" to "Plan Pospago",
        "otros" to "Otras"
    )

    val PRESETS: List<SubscriptionPreset> = listOf(
        SubscriptionPreset("netflix", "Netflix", "Netflix", "streaming", 0xFFE50914L, 13.0, "Plan Estándar HD"),
        SubscriptionPreset("disney", "Disney+", "Disney+", "streaming", 0xFF113CCFL, 9.0, "Plan Estándar"),
        SubscriptionPreset("prime", "Prime", "Prime Video", "streaming", 0xFF00A8E1L, 6.0, "Suscripción Prime"),
        SubscriptionPreset("max", "Max", "Max", "streaming", 0xFF5822B4L, 8.5, "Plan Mensual"),
        SubscriptionPreset("youtube", "YouTube", "YouTube Premium", "streaming", 0xFFFF0000L, 6.5, "Sin anuncios + Music"),
        SubscriptionPreset("twitch", "Twitch", "Twitch Turbo", "streaming", 0xFF9146FFL, 5.0, "Suscripción canal"),
        SubscriptionPreset("crunchyroll", "Crunchy", "Crunchyroll", "streaming", 0xFFF47521L, 5.5, "Plan Fan"),
        SubscriptionPreset("spotify", "Spotify", "Spotify", "musica", 0xFF1DB954L, 6.5, "Música sin anuncios"),
        SubscriptionPreset("applemusic", "Apple", "Apple Music", "musica", 0xFFFA243CL, 6.0, "Plan Individual"),
        SubscriptionPreset("deezer", "Deezer", "Deezer", "musica", 0xFFA238FFL, 5.5, "Audio HiFi"),
        SubscriptionPreset("luz", "Luz", "Recibo de Luz", "servicios", 0xFFEAB308L, 38.0, "Suministro eléctrico"),
        SubscriptionPreset("agua", "Agua", "Recibo de Agua", "servicios", 0xFF0EA5E9L, 18.5, "Suministro de agua"),
        SubscriptionPreset("internet", "Internet", "Internet Fibra", "internet", 0xFF2563EBL, 31.0, "Fibra hogar"),
        SubscriptionPreset("pospago", "Pospago", "Plan Pospago", "telefonia", 0xFF10B981L, 16.0, "Línea móvil pospago"),
        SubscriptionPreset("icloud", "iCloud+", "iCloud+", "otros", 0xFF38BDF8L, 2.99, "Respaldo nube"),
        SubscriptionPreset("googleone", "G. One", "Google One", "otros", 0xFF4285F4L, 2.99, "Almacenamiento nube"),
        SubscriptionPreset("chatgpt", "IA / App", "Suscripción IA", "otros", 0xFF14B8A6L, 20.0, "Plan mensual Pro"),
        SubscriptionPreset("gym", "Gym", "Gimnasio", "otros", 0xFFF97316L, 35.0, "Membresía mensual"),
        SubscriptionPreset("other", "Otra", "", "otros", 0xFF475569L, 10.0, "")
    )

    val COLOR_PALETTE: List<Long> = listOf(
        0xFFE50914L, 0xFF113CCFL, 0xFF00A8E1L, 0xFF5822B4L,
        0xFF1DB954L, 0xFFEAB308L, 0xFF0EA5E9L, 0xFF2563EBL,
        0xFF10B981L, 0xFFF47521L, 0xFFFA243CL, 0xFF475569L
    )

    fun categoryLabel(key: String): String =
        FORM_CATEGORIES.firstOrNull { it.first == key }?.second ?: "Otras"

    fun matchesFilter(sub: SubscriptionItem, filterKey: String): Boolean =
        filterKey == "all" || sub.category == filterKey

    fun yearMonthKey(year: Int, month0: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month0 + 1)

    fun isDueInMonth(sub: SubscriptionItem, month0: Int): Boolean {
        if (!sub.active) return false
        return if (sub.billingCycle == "yearly") (sub.billingMonth - 1) == month0 else true
    }

    fun clampedDayForMonth(sub: SubscriptionItem, year: Int, month0: Int): Int {
        val cal = Calendar.getInstance().apply { set(year, month0, 1, 12, 0, 0) }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return sub.billingDay.coerceIn(1, maxDay)
    }

    fun dueIsoForMonth(sub: SubscriptionItem, year: Int, month0: Int): String {
        val d = clampedDayForMonth(sub, year, month0)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month0 + 1, d)
    }

    fun isPaidInMonth(sub: SubscriptionItem, year: Int, month0: Int): Boolean =
        sub.paidMonths.contains(yearMonthKey(year, month0))

    /**
     * Returns (statusLabel, isOverdue, isPaid).
     */
    fun dueStatus(sub: SubscriptionItem, year: Int, month0: Int): Triple<String, Boolean, Boolean> {
        if (isPaidInMonth(sub, year, month0)) return Triple("Pagado", false, true)
        val iso = dueIsoForMonth(sub, year, month0)
        val diff = MoMoneyCalculations.daysUntilFromToday(iso) ?: return Triple("Día ${sub.billingDay}", false, false)
        return when {
            diff < -1 -> Triple("Vencido hace ${-diff}d", true, false)
            diff == -1 -> Triple("Venció ayer", true, false)
            diff == 0 -> Triple("Vence hoy", false, false)
            diff == 1 -> Triple("Vence mañana", false, false)
            else -> Triple("En $diff días", false, false)
        }
    }
}

/**
 * Recognizable stylized logo/icon badge for each streaming, music, utility, internet,
 * mobile postpaid, or custom subscription platform. Scales cleanly down to 18.dp inside calendar cells.
 */
@Composable
fun SubscriptionLogoBadge(
    providerKey: String,
    name: String,
    colorHex: Long,
    size: Dp = 38.dp,
    isPaid: Boolean = false,
    showPaidCheck: Boolean = false,
    dimWhenPaid: Boolean = false,
    modifier: Modifier = Modifier
) {
    val baseColor = Color(colorHex)
    val darker = Color(
        red = (baseColor.red * 0.78f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.78f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.78f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val isLightBg = (baseColor.red * 0.299f + baseColor.green * 0.587f + baseColor.blue * 0.114f) > 0.72f
    val fgColor = if (isLightBg) Color(0xFF1F1600) else Color.White
    val cornerRadius = (size.value * 0.30f).dp
    val iconSize = (size.value * 0.56f).dp
    val monogramSize = (size.value * 0.40f).coerceAtLeast(7.5f).sp

    val monogram: String? = when (providerKey) {
        "netflix" -> "N"
        "disney" -> "D+"
        "prime" -> "P"
        "max" -> "M"
        "crunchyroll" -> "CR"
        "other" -> name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts ->
            when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.isNotEmpty() -> parts[0].take(2).uppercase(Locale.ROOT)
                else -> null
            }
        }
        else -> null
    }

    val icon: ImageVector? = when (providerKey) {
        "youtube" -> Icons.Outlined.PlayArrow
        "twitch" -> Icons.Outlined.LiveTv
        "spotify" -> Icons.Outlined.GraphicEq
        "applemusic" -> Icons.Outlined.MusicNote
        "deezer" -> Icons.Outlined.GraphicEq
        "luz" -> Icons.Outlined.Bolt
        "agua" -> Icons.Outlined.WaterDrop
        "internet" -> Icons.Outlined.Wifi
        "pospago" -> Icons.Outlined.Smartphone
        "icloud" -> Icons.Outlined.Cloud
        "googleone" -> Icons.Outlined.CloudDone
        "chatgpt" -> Icons.Outlined.AutoAwesome
        "gym" -> Icons.Outlined.FitnessCenter
        else -> if (monogram == null) Icons.Outlined.Subscriptions else null
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (dimWhenPaid && isPaid) 0.52f else 1f)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(listOf(baseColor, darker))),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = fgColor,
                    modifier = Modifier.size(iconSize)
                )
            } else if (monogram != null) {
                Text(
                    text = monogram,
                    color = fgColor,
                    fontSize = if (monogram.length >= 2) (monogramSize.value * 0.80f).sp else monogramSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        if (showPaidCheck && isPaid) {
            val checkSize = (size.value * 0.42f).coerceAtLeast(9f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(checkSize)
                    .clip(CircleShape)
                    .background(PositiveEmerald)
                    .border(1.dp, SheetBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Pagado",
                    tint = Color.White,
                    modifier = Modifier.size((checkSize.value * 0.72f).dp)
                )
            }
        }
    }
}
