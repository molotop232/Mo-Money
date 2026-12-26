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
    background = Color(0xFFEDF0FA),
    onBackground = Color(0xFF141418),
    surface = Color(0xFFF7F4F9),
    onSurface = Color(0xFF141418),
    surfaceVariant = Color(0xFFEEEAF3),
    onSurfaceVariant = Color(0xFF5E5A66),
    error = Color(0xFFC92A2A),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFFC92A2A),
    outline = Color(0x1F141418)
)

private val MoMoneyDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF6F5F8),
    onPrimary = Color(0xFF0E0D12),
    primaryContainer = Color(0xFF28202C),
    onPrimaryContainer = Color(0xFFF6F5F8),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF06281C),
    secondaryContainer = Color(0x2910B981),
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = SavingsRose,
    onTertiary = Color.White,
    background = Color(0xFF0A090D),
    onBackground = Color(0xFFF6F5F8),
    surface = Color(0xFF121116),
    onSurface = Color(0xFFF6F5F8),
    surfaceVariant = Color(0xFF1D1B24),
    onSurfaceVariant = Color(0xFFA09CA8),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF2C0B0E),
    errorContainer = Color(0x2BF43F5E),
    onErrorContainer = Color(0xFFFDA4AF),
    outline = Color(0x28FFFFFF)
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
    content: @Composable () -> Unit
) {
    MoThemeState.palette = if (darkMode) DarkMoMoneyPalette else LightMoMoneyPalette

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
