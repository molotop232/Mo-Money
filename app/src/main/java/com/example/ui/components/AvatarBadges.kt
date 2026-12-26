package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.UserProfile
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.OnInk

/**
 * Curated gradient palettes giving each user and accent theme a distinct personality.
 */
object ProfileThemeCatalog {
    val avatarColors: List<Pair<String, List<Color>>> = listOf(
        "ocean" to listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)),
        "emerald" to listOf(Color(0xFF10B981), Color(0xFF0F766E)),
        "violet" to listOf(Color(0xFF8B5CF6), Color(0xFF4F46E5)),
        "sunset" to listOf(Color(0xFFF97316), Color(0xFFDB2777)),
        "rose" to listOf(Color(0xFFF43F5E), Color(0xFF9333EA)),
        "obsidian" to listOf(Color(0xFF27272A), Color(0xFF09090B))
    )

    val avatarIcons: List<Triple<String, String, ImageVector?>> = listOf(
        Triple("initials", "Iniciales", null),
        Triple("rocket", "Impulso", Icons.Rounded.RocketLaunch),
        Triple("spark", "Estilo", Icons.Rounded.AutoAwesome),
        Triple("crown", "Pro", Icons.Rounded.WorkspacePremium),
        Triple("star", "Estrella", Icons.Rounded.Star),
        Triple("heart", "Equilibrio", Icons.Rounded.Favorite),
        Triple("bolt", "Ágil", Icons.Rounded.Bolt),
        Triple("compass", "Explorador", Icons.Rounded.Explore),
        Triple("smile", "Relax", Icons.Rounded.SentimentSatisfiedAlt),
        Triple("shield", "Seguridad", Icons.Rounded.Shield),
        Triple("trend", "Inversor", Icons.Rounded.TrendingUp)
    )

    val accentStyles: List<Triple<String, String, Color>> = listOf(
        Triple("obsidian", "Clásico", Color(0xFF18181B)),
        Triple("emerald", "Esmeralda", Color(0xFF059669)),
        Triple("sapphire", "Zafiro", Color(0xFF2563EB)),
        Triple("violet", "Violeta", Color(0xFF7C3AED)),
        Triple("amber", "Ámbar", Color(0xFFD97706))
    )

    fun gradientFor(key: String): List<Color> =
        avatarColors.firstOrNull { it.first == key }?.second ?: avatarColors.first().second

    fun iconFor(key: String): ImageVector? =
        avatarIcons.firstOrNull { it.first == key }?.third

    fun accentColorFor(key: String): Color =
        accentStyles.firstOrNull { it.first == key }?.third ?: accentStyles.first().third
}

/**
 * Renders the user's personalized character avatar (initials, expressive Material icon, or custom emoji).
 */
@Composable
fun UserAvatarBadge(
    profile: UserProfile,
    initials: String,
    size: Dp = 36.dp,
    borderWidth: Dp = 1.5.dp,
    modifier: Modifier = Modifier
) {
    val colors = ProfileThemeCatalog.gradientFor(profile.avatarColorKey)
    val icon = ProfileThemeCatalog.iconFor(profile.avatarIcon)
    val showEmoji = profile.avatarIcon == "custom" && profile.customEmoji.isNotBlank()

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .border(borderWidth, GlassBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            showEmoji -> {
                Text(
                    text = profile.customEmoji.take(2),
                    fontSize = (size.value * 0.48f).sp
                )
            }
            icon != null -> {
                Icon(
                    imageVector = icon,
                    contentDescription = "Avatar personalizado",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
            else -> {
                Text(
                    text = initials,
                    color = Color.White,
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Renders distinct male / female / neutral character badges for people in Loans.
 */
@Composable
fun LoanPersonAvatarBadge(
    person: String,
    avatarType: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val (brush, icon, desc) = when (avatarType) {
        "male" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF4F46E5))),
            Icons.Rounded.Face,
            "Hombre"
        )
        "female" -> Triple(
            Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF9333EA))),
            Icons.Rounded.Face3,
            "Mujer"
        )
        else -> Triple(
            Brush.linearGradient(listOf(InkPrimary, InkPrimary.copy(alpha = 0.85f))),
            null,
            "Persona"
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = Color.White,
                modifier = Modifier.size(size * 0.58f)
            )
        } else {
            val init = MoMoneyCalculations.initialsOf(person)
            if (init == "?") {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = desc,
                    tint = OnInk,
                    modifier = Modifier.size(size * 0.55f)
                )
            } else {
                Text(
                    text = init,
                    color = OnInk,
                    fontSize = (size.value * 0.31f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
