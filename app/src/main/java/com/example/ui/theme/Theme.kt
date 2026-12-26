package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val MoMoneyLightColorScheme = lightColorScheme(
    primary = Color(0xFF141418),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE8F2),
    onPrimaryContainer = Color(0xFF141418),
    secondary = Color(0xFF116B48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDF5E2),
    onSecondaryContainer = Color(0xFF116B48),
    tertiary = SavingsRose,
    onTertiary = Color.White,
    background = Color(0xFFEEF1FC),
    onBackground = Color(0xFF141418),
    surface = Color(0xFFF7F5FA),
    onSurface = Color(0xFF141418),
    surfaceVariant = Color(0xFFECE9F4),
    onSurfaceVariant = Color(0xFF4C4858),
    error = Color(0xFFC02626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFFC02626),
    outline = Color(0x28141418)
)

private val MoMoneyDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF8F9FC),
    onPrimary = Color(0xFF090A0F),
    primaryContainer = Color(0xFF24273A),
    onPrimaryContainer = Color(0xFFF8F9FC),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF06281C),
    secondaryContainer = Color(0x3810B981),
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = SavingsRose,
    onTertiary = Color.White,
    background = Color(0xFF05060A),
    onBackground = Color(0xFFF8F9FC),
    surface = Color(0xFF10121A),
    onSurface = Color(0xFFF8F9FC),
    surfaceVariant = Color(0xFF1D2030),
    onSurfaceVariant = Color(0xFFB9B6C6),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF2C0B0E),
    errorContainer = Color(0x38F43F5E),
    onErrorContainer = Color(0xFFFDA4AF),
    outline = Color(0x3BFFFFFF)
)

private val MoMoneyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MoMoneyTheme(
    darkMode: Boolean = false,
    accentKey: String = "obsidian",
    content: @Composable () -> Unit
) {
    MoThemeState.accentKey = accentKey
    MoThemeState.palette = if (darkMode) adaptiveDarkMeshPalette(accentKey) else adaptiveLightMeshPalette(accentKey)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkMode
            controller.isAppearanceLightNavigationBars = !darkMode
        }
    }

    MaterialTheme(
        colorScheme = if (darkMode) MoMoneyDarkColorScheme else MoMoneyLightColorScheme,
        typography = MoMoneyTypography,
        shapes = MoMoneyShapes,
        content = content
    )
}
