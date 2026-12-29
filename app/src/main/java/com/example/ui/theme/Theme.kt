package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = SwissInkDark,
    onPrimary = SwissCanvasDark,
    primaryContainer = SwissSurfaceSubtleDark,
    onPrimaryContainer = SwissInkDark,
    secondary = SwissSecondaryDark,
    onSecondary = SwissCanvasDark,
    secondaryContainer = SwissSurfaceSubtleDark,
    onSecondaryContainer = SwissInkDark,
    tertiary = SignalGreenDark,
    onTertiary = Color.Black,
    tertiaryContainer = SwissSurfaceSubtleDark,
    onTertiaryContainer = SwissInkDark,
    surface = SwissSurfaceDark,
    onSurface = SwissInkDark,
    surfaceVariant = SwissSurfaceSubtleDark,
    onSurfaceVariant = SwissSecondaryDark,
    background = SwissCanvasDark,
    onBackground = SwissInkDark,
    outline = SwissTertiaryDark,
    outlineVariant = SwissDividerDark,
    error = SignalRedDark,
    onError = Color.Black
)

private val LightColorScheme = lightColorScheme(
    primary = SwissInkLight,
    onPrimary = Color.White,
    primaryContainer = SwissSurfaceSubtleLight,
    onPrimaryContainer = SwissInkLight,
    secondary = SwissSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SwissSurfaceSubtleLight,
    onSecondaryContainer = SwissInkLight,
    tertiary = SignalGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = SwissSurfaceSubtleLight,
    onTertiaryContainer = SwissInkLight,
    surface = SwissSurfaceLight,
    onSurface = SwissInkLight,
    surfaceVariant = SwissSurfaceSubtleLight,
    onSurfaceVariant = SwissSecondaryLight,
    background = SwissCanvasLight,
    onBackground = SwissInkLight,
    outline = SwissTertiaryLight,
    outlineVariant = SwissDividerLight,
    error = SignalRedLight,
    onError = Color.White
)

private val SwissShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SwissShapes,
        content = content
    )
}
