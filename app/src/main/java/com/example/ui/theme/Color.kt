package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

@Immutable
data class MoMoneyPalette(
    val isDark: Boolean,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val onInk: Color,
    val glassBg: Color,
    val glassBgStrong: Color,
    val glassBgCompact: Color,
    val glassBorder: Color,
    val glassDockBg: Color,
    val surfaceChip: Color,
    val sheetBg: Color,
    val trackBg: Color,
    val meshBase: Color,
    val meshPeriwinkle: Color,
    val meshLavender: Color,
    val meshPeach: Color,
    val meshBlush: Color,
    val meshSky: Color,
    val meshOrchid: Color,
    val positiveGreen: Color,
    val positiveGreenBg: Color,
    val alertRed: Color,
    val alertRedBg: Color
)

/**
 * Light Mode palette inspired directly by the reference overview screenshot:
 * airy pastel periwinkle / sunlit peach / petal blush / cool sky mist background
 * with softly frosted milky-white glass windows and crisp 1dp white hairline rims.
 */
val LightMoMoneyPalette = MoMoneyPalette(
    isDark = false,
    inkPrimary = Color(0xFF141418),
    inkSecondary = Color(0xFF5E5A66),
    inkMuted = Color(0xFF8C8894),
    onInk = Color(0xFFFFFFFF),
    glassBg = Color(0x78FFFFFF),        // ~47% softly frosted window showing pastel mesh beneath
    glassBgStrong = Color(0xB3FFFFFF),  // ~70%
    glassBgCompact = Color(0x66FFFFFF), // ~40% inner nested pills
    glassBorder = Color(0xD6FFFFFF),    // Crisp pearl white window edge
    glassDockBg = Color(0x47FFFFFF),    // Preserves clear Liquid Glass dock base
    surfaceChip = Color(0x88FFFFFF),    // ~53% translucent chips/inputs
    sheetBg = Color(0xFFF7F4F9),
    trackBg = Color(0x14141418),
    meshBase = Color(0xFFEDF0FA),       // Airy ice-periwinkle base
    meshPeriwinkle = Color(0xFFD2DDFB), // Soft lavender-blue (top-left)
    meshLavender = Color(0xFFECDAF4),   // Delicate orchid-lavender
    meshPeach = Color(0xFFF9E2CE),      // Warm sunlit peach-apricot (upper-center)
    meshBlush = Color(0xFFF8D6E6),      // Soft petal rose-blush (center-right)
    meshSky = Color(0xFFD6E6FC),        // Cool sky mist (lower-left)
    meshOrchid = Color(0xFFEEDBF5),     // Pastel lilac-pink swirl (bottom-right)
    positiveGreen = Color(0xFF116B48),
    positiveGreenBg = Color(0xB8CCF5E2),
    alertRed = Color(0xFFC92A2A),
    alertRedBg = Color(0xBDFEE2E2)
)

/**
 * Dark Mode palette inspired directly by the dark reference overview screenshot:
 * deep midnight obsidian with warm smoked espresso/bronze upper aurora and muted
 * plum/indigo lower glow, paired with translucent smoked charcoal glass windows
 * and crisp hairline titanium borders.
 */
val DarkMoMoneyPalette = MoMoneyPalette(
    isDark = true,
    inkPrimary = Color(0xFFF6F5F8),
    inkSecondary = Color(0xFFA09CA8),
    inkMuted = Color(0xFF6B6874),
    onInk = Color(0xFF0E0D12),
    glassBg = Color(0xAD15141A),        // ~68% smoked charcoal glass window
    glassBgStrong = Color(0xD61B1A22),  // ~84%
    glassBgCompact = Color(0x881A1820), // ~53% nested dark pills
    glassBorder = Color(0x28FFFFFF),    // Crisp hairline titanium window rim
    glassDockBg = Color(0x3D121317),    // Preserves clear Liquid Glass dock base
    surfaceChip = Color(0x781D1B24),    // ~47% translucent dark chips/inputs
    sheetBg = Color(0xFF121116),
    trackBg = Color(0x24FFFFFF),
    meshBase = Color(0xFF0A090D),       // Deep obsidian midnight base
    meshPeriwinkle = Color(0xFF422B1E), // Warm smoked espresso/bronze (top-center)
    meshLavender = Color(0xFF331B2E),   // Deep velvet plum-burgundy (lower-right)
    meshPeach = Color(0xFF2B1C18),      // Warm cocoa-amber glow (upper-left)
    meshBlush = Color(0xFF361C2C),      // Smoked berry-plum bloom (center-right)
    meshSky = Color(0xFF141B2E),        // Deep midnight slate-indigo (lower-left)
    meshOrchid = Color(0xFF23172B),     // Velvet dusk violet
    positiveGreen = Color(0xFF6EE7B7),
    positiveGreenBg = Color(0x2910B981),
    alertRed = Color(0xFFFDA4AF),
    alertRedBg = Color(0x2BF43F5E)
)

object MoThemeState {
    var palette by mutableStateOf(LightMoMoneyPalette)
}

val IsDarkMode: Boolean get() = MoThemeState.palette.isDark
val InkPrimary: Color get() = MoThemeState.palette.inkPrimary
val InkSecondary: Color get() = MoThemeState.palette.inkSecondary
val InkMuted: Color get() = MoThemeState.palette.inkMuted
val OnInk: Color get() = MoThemeState.palette.onInk

val GlassBg: Color get() = MoThemeState.palette.glassBg
val GlassBgStrong: Color get() = MoThemeState.palette.glassBgStrong
val GlassBgCompact: Color get() = MoThemeState.palette.glassBgCompact
val GlassBorder: Color get() = MoThemeState.palette.glassBorder
val GlassDockBg: Color get() = MoThemeState.palette.glassDockBg
val SurfaceChip: Color get() = MoThemeState.palette.surfaceChip
val SheetBg: Color get() = MoThemeState.palette.sheetBg
val TrackBg: Color get() = MoThemeState.palette.trackBg

val MeshBase: Color get() = MoThemeState.palette.meshBase
val MeshPeriwinkle: Color get() = MoThemeState.palette.meshPeriwinkle
val MeshLavender: Color get() = MoThemeState.palette.meshLavender
val MeshPeach: Color get() = MoThemeState.palette.meshPeach
val MeshBlush: Color get() = MoThemeState.palette.meshBlush
val MeshSky: Color get() = MoThemeState.palette.meshSky
val MeshOrchid: Color get() = MoThemeState.palette.meshOrchid

val PositiveGreen: Color get() = MoThemeState.palette.positiveGreen
val PositiveGreenBg: Color get() = MoThemeState.palette.positiveGreenBg
val PositiveEmerald = Color(0xFF10B981)
val AlertRed: Color get() = MoThemeState.palette.alertRed
val AlertRedBg: Color get() = MoThemeState.palette.alertRedBg
val WarningAmber = Color(0xFFD97706)
val EverydayBlue = Color(0xFF3B82F6)
val SavingsRose = Color(0xFFF43F5E)
