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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

@Immutable
data class SubTrackColors(
    val signalGreen: Color,
    val signalGreenContainer: Color,
    val onSignalGreenContainer: Color,
    val signalAmber: Color,
    val signalAmberContainer: Color,
    val onSignalAmberContainer: Color,
    val signalRed: Color,
    val signalRedContainer: Color,
    val onSignalRedContainer: Color
)

internal val LightSubTrackColors = SubTrackColors(
    signalGreen = SignalGreenLight,
    signalGreenContainer = SignalGreenContainerLight,
    onSignalGreenContainer = SignalOnGreenContainerLight,
    signalAmber = SignalAmberLight,
    signalAmberContainer = SignalAmberContainerLight,
    onSignalAmberContainer = SignalOnAmberContainerLight,
    signalRed = SignalRedLight,
    signalRedContainer = SignalRedContainerLight,
    onSignalRedContainer = SignalOnRedContainerLight
)

internal val DarkSubTrackColors = SubTrackColors(
    signalGreen = SignalGreenDark,
    signalGreenContainer = SignalGreenContainerDark,
    onSignalGreenContainer = SignalOnGreenContainerDark,
    signalAmber = SignalAmberDark,
    signalAmberContainer = SignalAmberContainerDark,
    onSignalAmberContainer = SignalOnAmberContainerDark,
    signalRed = SignalRedDark,
    signalRedContainer = SignalRedContainerDark,
    onSignalRedContainer = SignalOnRedContainerDark
)

val LocalSubTrackColors = staticCompositionLocalOf { LightSubTrackColors }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

val DarkColorScheme = darkColorScheme(
    primary = SwissInkDark,
    onPrimary = SwissCanvasDark,
    primaryContainer = SwissPrimaryContainerDark,
    onPrimaryContainer = SwissInkDark,
    secondary = SwissSecondaryDark,
    onSecondary = SwissCanvasDark,
    secondaryContainer = SwissSecondaryContainerDark,
    onSecondaryContainer = SwissInkDark,
    tertiary = SignalGreenDark,
    onTertiary = Color.Black,
    tertiaryContainer = SwissTertiaryContainerDark,
    onTertiaryContainer = SwissOnTertiaryContainerDark,
    surface = SwissSurfaceDark,
    onSurface = SwissInkDark,
    surfaceVariant = SwissSurfaceSubtleDark,
    onSurfaceVariant = SwissSecondaryDark,
    surfaceContainerLowest = SwissCanvasDark,
    surfaceContainerLow = SwissSurfaceContainerLowDark,
    surfaceContainer = SwissSurfaceContainerDark,
    surfaceContainerHigh = SwissSurfaceContainerHighDark,
    surfaceContainerHighest = SwissSurfaceSubtleDark,
    background = SwissCanvasDark,
    onBackground = SwissInkDark,
    outline = SwissTertiaryDark,
    outlineVariant = SwissDividerDark,
    error = SignalRedDark,
    onError = Color.Black,
    errorContainer = SignalRedContainerDark,
    onErrorContainer = SignalOnRedContainerDark
)

val LightColorScheme = lightColorScheme(
    primary = SwissInkLight,
    onPrimary = Color.White,
    primaryContainer = SwissPrimaryContainerLight,
    onPrimaryContainer = SwissInkLight,
    secondary = SwissSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SwissSecondaryContainerLight,
    onSecondaryContainer = SwissInkLight,
    tertiary = SignalGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = SwissTertiaryContainerLight,
    onTertiaryContainer = SwissOnTertiaryContainerLight,
    surface = SwissSurfaceLight,
    onSurface = SwissInkLight,
    surfaceVariant = SwissSurfaceSubtleLight,
    onSurfaceVariant = SwissSecondaryLight,
    surfaceContainerLowest = SwissSurfaceLight,
    surfaceContainerLow = SwissSurfaceContainerLowLight,
    surfaceContainer = SwissSurfaceContainerLight,
    surfaceContainerHigh = SwissSurfaceContainerHighLight,
    surfaceContainerHighest = SwissSurfaceSubtleLight,
    background = SwissCanvasLight,
    onBackground = SwissInkLight,
    outline = SwissTertiaryLight,
    outlineVariant = SwissDividerLight,
    error = SignalRedLight,
    onError = Color.White,
    errorContainer = SignalRedContainerLight,
    onErrorContainer = SignalOnRedContainerLight
)

val SwissShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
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
    val subTrackColors = if (darkTheme) DarkSubTrackColors else LightSubTrackColors

    CompositionLocalProvider(
        LocalSubTrackColors provides subTrackColors,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SwissShapes,
            content = content
        )
    }
}
