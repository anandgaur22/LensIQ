package com.anandgaur.lensiq.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// A single, deliberately-branded LIGHT scheme. We skip dynamic color so the
// frosted-glass identity is consistent across devices.
private val LensIQLightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = CloudTint,
    onPrimaryContainer = IndigoDeep,
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F7F8),
    onSecondaryContainer = Color(0xFF00363A),
    tertiary = Violet,
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDF0FA),
    onSurfaceVariant = InkSoft,
    outline = Line,
    outlineVariant = Color(0xFFE7EAF4),
)

@Composable
fun LensIQTheme(
    // Intentionally light-only for the frosted-glass look.
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = LensIQLightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Transparent status bar with dark icons on the light UI.
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
