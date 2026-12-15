package com.blackpearl.eq.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.blackpearl.eq.data.ColorPalette
import com.blackpearl.eq.data.ThemeMode

// Modern Flagship DAP: Obsidian Black + Restrained Warm Titanium-Bronze
private val BronzeDark = darkColorScheme(
    primary = Color(0xFFC9AA78),
    onPrimary = Color(0xFF14110B),
    primaryContainer = Color(0xFF282219),
    onPrimaryContainer = Color(0xFFE2CBA1),
    secondary = Color(0xFFA89F91),
    onSecondary = Color(0xFF141311),
    secondaryContainer = Color(0xFF1F1D19),
    onSecondaryContainer = Color(0xFFE2CBA1),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFF2F2F4),
    surface = Color(0xFF09090B),
    onSurface = Color(0xFFF2F2F4),
    surfaceVariant = Color(0xFF18181C),
    onSurfaceVariant = Color(0xFF8B8B93),
    surfaceContainerLowest = Color(0xFF060608),
    surfaceContainerLow = Color(0xFF111114),
    surfaceContainer = Color(0xFF141418),
    surfaceContainerHigh = Color(0xFF18181C),
    surfaceContainerHighest = Color(0xFF232329),
    outline = Color(0xFF3A3A42),
    outlineVariant = Color(0xFF222227)
)

// Modern Flagship DAP: Warm Alabaster Light + Bronze
private val BronzeLight = lightColorScheme(
    primary = Color(0xFF9A7B4C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE4D4),
    onPrimaryContainer = Color(0xFF5A4424),
    secondary = Color(0xFF6C6B66),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAE7E0),
    onSecondaryContainer = Color(0xFF24221E),
    background = Color(0xFFF5F4F1),
    onBackground = Color(0xFF141416),
    surface = Color(0xFFF5F4F1),
    onSurface = Color(0xFF141416),
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF6C6B66),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0EEE9),
    surfaceContainerHigh = Color(0xFFECEAE4),
    surfaceContainerHighest = Color(0xFFE0DDD5),
    outline = Color(0xFFC5C2B9),
    outlineVariant = Color(0xFFE2DFD8)
)

private val MonoDark = BronzeDark.copy(
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF242429),
    onPrimaryContainer = Color(0xFFFFFFFF)
)

private val MonoLight = BronzeLight.copy(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF09090B)
)

private val FallbackDynamicDark = darkColorScheme(
    primary = Color(0xFFADC6FF),
    onPrimary = Color(0xFF002E69),
    primaryContainer = Color(0xFF1A438A),
    onPrimaryContainer = Color(0xFFD8E2FF),
    secondary = Color(0xFFBFC6DC),
    onSecondary = Color(0xFF293041),
    secondaryContainer = Color(0xFF3F4759),
    onSecondaryContainer = Color(0xFFDBE2F9),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474F)
)

private val FallbackDynamicLight = lightColorScheme(
    primary = Color(0xFF3A5BA0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF575E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE2F9),
    onSecondaryContainer = Color(0xFF141B2C),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF44474F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FA),
    surfaceContainer = Color(0xFFEDEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE2E2E9),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0)
)

@Composable
fun BlackPearlTheme(
    themeMode: ThemeMode,
    colorPalette: ColorPalette,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when (colorPalette) {
        ColorPalette.BRONZE -> if (darkTheme) BronzeDark else BronzeLight
        ColorPalette.MONO -> if (darkTheme) MonoDark else MonoLight
        ColorPalette.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) FallbackDynamicDark else FallbackDynamicLight
            }
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
