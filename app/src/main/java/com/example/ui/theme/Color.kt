package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

// Apple / Swiss Ledger Palette — Light (WCAG 2.2 AA calibrated)
val SwissCanvasLight = Color(0xFFF5F5F7)
val SwissSurfaceLight = Color(0xFFFFFFFF)
val SwissSurfaceContainerLowLight = Color(0xFFF7F7F9)
val SwissSurfaceContainerLight = Color(0xFFF0F0F3)
val SwissSurfaceContainerHighLight = Color(0xFFE6E6EA)
val SwissSurfaceSubtleLight = Color(0xFFECECEF)
val SwissPrimaryContainerLight = Color(0xFFE4E4E8)
val SwissSecondaryContainerLight = Color(0xFFECECF0)
val SwissTertiaryContainerLight = Color(0xFFD9F3E7)
val SwissOnTertiaryContainerLight = Color(0xFF03543F)
val SwissInkLight = Color(0xFF111111)
val SwissSecondaryLight = Color(0xFF5E5E63)
val SwissTertiaryLight = Color(0xFF727277)
val SwissDividerLight = Color(0xFFE5E5EA)

// Apple / Swiss Ledger Palette — Dark (Deep neutral charcoal aligned with Tilla)
val SwissCanvasDark = Color(0xFF121214)
val SwissSurfaceDark = Color(0xFF1C1C1E)
val SwissSurfaceContainerLowDark = Color(0xFF18181A)
val SwissSurfaceContainerDark = Color(0xFF222226)
val SwissSurfaceContainerHighDark = Color(0xFF2C2C30)
val SwissSurfaceSubtleDark = Color(0xFF2C2C2E)
val SwissPrimaryContainerDark = Color(0xFF2E2E34)
val SwissSecondaryContainerDark = Color(0xFF26262A)
val SwissTertiaryContainerDark = Color(0xFF123823)
val SwissOnTertiaryContainerDark = Color(0xFF86EFAC)
val SwissInkDark = Color(0xFFF5F5F7)
val SwissSecondaryDark = Color(0xFF98989D)
val SwissTertiaryDark = Color(0xFF8E8E93)
val SwissDividerDark = Color(0xFF323236)

// Signal Functional Accents (WCAG 2.2 AA calibrated)
val SignalRedLight = Color(0xFFC62828)
val SignalRedContainerLight = Color(0xFFFDE8E8)
val SignalOnRedContainerLight = Color(0xFF9B1C1C)
val SignalRedDark = Color(0xFFFF5C52)
val SignalRedContainerDark = Color(0xFF4C1414)
val SignalOnRedContainerDark = Color(0xFFFFB4AB)

val SignalAmberLight = Color(0xFFB45309)
val SignalAmberContainerLight = Color(0xFFFEF3C7)
val SignalOnAmberContainerLight = Color(0xFF78350F)
val SignalAmberDark = Color(0xFFFF9F0A)
val SignalAmberContainerDark = Color(0xFF3D2705)
val SignalOnAmberContainerDark = Color(0xFFFFD180)

val SignalGreenLight = Color(0xFF047857)
val SignalGreenContainerLight = Color(0xFFD1FAE5)
val SignalOnGreenContainerLight = Color(0xFF065F46)
val SignalGreenDark = Color(0xFF30D158)
val SignalGreenContainerDark = Color(0xFF0E331B)
val SignalOnGreenContainerDark = Color(0xFF86EFAC)

/**
 * Computes the WCAG 2.x contrast ratio between [foreground] (composited over [background] if
 * translucent) and opaque [background]. Returns a value in [1.0, 21.0].
 */
fun wcagContrastRatio(foreground: Color, background: Color): Double {
    val compositedFg = if (foreground.alpha < 1f) foreground.compositeOver(background) else foreground
    val l1 = compositedFg.luminance().toDouble()
    val l2 = background.luminance().toDouble()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

/**
 * Picks either pure [Color.Black] or [Color.White] for maximum WCAG contrast against [background],
 * guaranteeing at least 4.58:1 across the entire sRGB gamut (crossover luminance ~0.1791).
 */
fun highContrastOnColor(background: Color): Color {
    val whiteRatio = wcagContrastRatio(Color.White, background)
    val blackRatio = wcagContrastRatio(Color.Black, background)
    return if (blackRatio > whiteRatio) Color.Black else Color.White
}
