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
    inkSecondary = Color(0xFF4C4858),
    inkMuted = Color(0xFF6B677A),
    onInk = Color(0xFFFFFFFF),
    glassBg = Color(0x9EFFFFFF),        // ~62% luminous milky frosted glass with crisp text readability
    glassBgStrong = Color(0xCCFFFFFF),  // ~80%
    glassBgCompact = Color(0x8FFFFFFF), // ~56% inner nested frosted tiles
    glassBorder = Color(0xEBFFFFFF),    // Crisp pearl white window edge
    glassDockBg = Color(0x47FFFFFF),    // Preserves top/bottom Liquid Glass bar style
    surfaceChip = Color(0xADFFFFFF),    // ~68% readable translucent chips/inputs
    sheetBg = Color(0xFFF7F5FA),
    trackBg = Color(0x1C141418),
    meshBase = Color(0xFFEEF1FC),       // Airy ice-periwinkle base
    meshPeriwinkle = Color(0xFFC9D7FC), // Crisp pastel periwinkle (top-left)
    meshLavender = Color(0xFFE7D3F5),   // Delicate orchid-lavender
    meshPeach = Color(0xFFFBDCC4),      // Warm sunlit peach-apricot (upper-center)
    meshBlush = Color(0xFFF7CEE2),      // Soft petal rose-blush (center-right)
    meshSky = Color(0xFFCCE1FD),        // Cool sky mist (lower-left)
    meshOrchid = Color(0xFFEBD6F5),     // Pastel lilac-pink swirl (bottom-right)
    positiveGreen = Color(0xFF0E6343),
    positiveGreenBg = Color(0xC9CCF5E2),
    alertRed = Color(0xFFC02626),
    alertRedBg = Color(0xD1FEE2E2)
)

fun adaptiveLightMeshPalette(accentKey: String): MoMoneyPalette = when (accentKey) {
    "emerald" -> LightMoMoneyPalette.copy(
        meshBase = Color(0xFFECF7F3),
        meshPeriwinkle = Color(0xFFC2ECE0),
        meshPeach = Color(0xFFE9F4DC),
        meshBlush = Color(0xFFCBEFE9),
        meshSky = Color(0xFFC7E6F5),
        meshLavender = Color(0xFFD6EFE8),
        meshOrchid = Color(0xFFDCF3E6)
    )
    "sapphire" -> LightMoMoneyPalette.copy(
        meshBase = Color(0xFFECF2FC),
        meshPeriwinkle = Color(0xFFC2D7FD),
        meshPeach = Color(0xFFDFEBFF),
        meshBlush = Color(0xFFD4E4FC),
        meshSky = Color(0xFFBBE0FB),
        meshLavender = Color(0xFFDBD8FA),
        meshOrchid = Color(0xFFDCE6FD)
    )
    "violet" -> LightMoMoneyPalette.copy(
        meshBase = Color(0xFFF2EEFC),
        meshPeriwinkle = Color(0xFFD7CAF9),
        meshPeach = Color(0xFFF3DAF5),
        meshBlush = Color(0xFFE9CEF6),
        meshSky = Color(0xFFD4DDFC),
        meshLavender = Color(0xFFE0C8F7),
        meshOrchid = Color(0xFFEBD3F8)
    )
    "amber" -> LightMoMoneyPalette.copy(
        meshBase = Color(0xFFFAF3EA),
        meshPeriwinkle = Color(0xFFFBE2C4),
        meshPeach = Color(0xFFFCE7C8),
        meshBlush = Color(0xFFF9D5CE),
        meshSky = Color(0xFFF4E4D8),
        meshLavender = Color(0xFFF7DFDC),
        meshOrchid = Color(0xFFF8E6D2)
    )
    else -> LightMoMoneyPalette
}

/**
 * Dark Mode palette:
 * deep obsidian-midnight canvas paired with adaptive nocturnal aurora gradients,
 * elevated smoked-slate translucent glass windows, crisp directional rim highlights,
 * and WCAG-AA+ contrast for secondary & muted ink tones.
 */
val DarkMoMoneyPalette = MoMoneyPalette(
    isDark = true,
    inkPrimary = Color(0xFFF8F9FC),
    inkSecondary = Color(0xFFB9B6C6),
    inkMuted = Color(0xFF8C899C),
    onInk = Color(0xFF090A0F),
    glassBg = Color(0xBD12141E),        // ~74% deep smoked obsidian glass
    glassBgStrong = Color(0xE0181A26),  // ~88% elevated sheet/panel glass
    glassBgCompact = Color(0x9C1A1D2B), // ~61% inner nested glass tiles
    glassBorder = Color(0x3BFFFFFF),    // ~23% crisp titanium-pearl edge
    glassDockBg = Color(0x3D121317),    // Preserves top/bottom Liquid Glass bar style
    surfaceChip = Color(0xA61D2030),    // ~65% high-contrast chip/input surface
    sheetBg = Color(0xFF10121A),
    trackBg = Color(0x2EFFFFFF),
    meshBase = Color(0xFF05060A),       // Deep nocturnal obsidian base
    meshPeriwinkle = Color(0xFF1E2D5C), // Deep sapphire aurora
    meshLavender = Color(0xFF331B4B),   // Nocturnal amethyst bloom
    meshPeach = Color(0xFF422130),      // Warm ember-rose glow
    meshBlush = Color(0xFF173647),      // Aurora teal-cyan mist
    meshSky = Color(0xFF10203F),        // Midnight cobalt horizon
    meshOrchid = Color(0xFF28183D),     // Deep dusk violet
    positiveGreen = Color(0xFF6EE7B7),
    positiveGreenBg = Color(0x3810B981),
    alertRed = Color(0xFFFDA4AF),
    alertRedBg = Color(0x38F43F5E)
)

fun adaptiveDarkMeshPalette(accentKey: String): MoMoneyPalette = when (accentKey) {
    "emerald" -> DarkMoMoneyPalette.copy(
        meshPeriwinkle = Color(0xFF10423B),
        meshPeach = Color(0xFF173D2E),
        meshBlush = Color(0xFF114B47),
        meshSky = Color(0xFF0B2732),
        meshLavender = Color(0xFF1A2B45)
    )
    "sapphire" -> DarkMoMoneyPalette.copy(
        meshPeriwinkle = Color(0xFF19376D),
        meshPeach = Color(0xFF1D2856),
        meshBlush = Color(0xFF123C59),
        meshSky = Color(0xFF0D2246),
        meshLavender = Color(0xFF261E54)
    )
    "violet" -> DarkMoMoneyPalette.copy(
        meshPeriwinkle = Color(0xFF321E61),
        meshPeach = Color(0xFF471E47),
        meshBlush = Color(0xFF271F52),
        meshSky = Color(0xFF17183B),
        meshLavender = Color(0xFF3D194F)
    )
    "amber" -> DarkMoMoneyPalette.copy(
        meshPeriwinkle = Color(0xFF4B2B18),
        meshPeach = Color(0xFF452126),
        meshBlush = Color(0xFF34243D),
        meshSky = Color(0xFF171E36),
        meshLavender = Color(0xFF381E2D)
    )
    else -> DarkMoMoneyPalette
}

object MoThemeState {
    var palette by mutableStateOf(LightMoMoneyPalette)
    var accentKey by mutableStateOf("obsidian")
}

val IsDarkMode: Boolean get() = MoThemeState.palette.isDark
val ActiveAccentKey: String get() = MoThemeState.accentKey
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
