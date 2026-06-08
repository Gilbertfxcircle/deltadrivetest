package com.deltaplax.nettools.ui.theme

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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = DeltaBlue,
    onPrimary = Color.White,
    primaryContainer = DeltaBlueContainer,
    onPrimaryContainer = DeltaBlueDark,
    secondary = DeltaTeal,
    onSecondary = Color.White,
    secondaryContainer = DeltaTealContainer,
    tertiary = DeltaBlueLight,
    background = LightBackground,
    onBackground = Color(0xFF111418),
    surface = LightSurface,
    onSurface = Color(0xFF111418),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF44505F),
    outline = Color(0xFFB6C2D1),
    error = StatusBad
)

private val DarkColors = darkColorScheme(
    primary = DeltaBlueLight,
    onPrimary = Color(0xFF002A52),
    primaryContainer = DeltaBlueDark,
    onPrimaryContainer = DeltaSky,
    secondary = DeltaTealContainer,
    onSecondary = Color(0xFF00363D),
    tertiary = DeltaBlue,
    background = DarkBackground,
    onBackground = Color(0xFFE3E8EF),
    surface = DarkSurface,
    onSurface = Color(0xFFE3E8EF),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3BECC),
    outline = Color(0xFF3A4654),
    error = Color(0xFFFF8A80)
)

/**
 * App theme. Defaults to the Light Blue Professional palette but supports
 * dynamic color on Android 12+ when enabled in settings.
 */
@Composable
fun DeltaNetToolsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DeltaTypography,
        content = content
    )
}
