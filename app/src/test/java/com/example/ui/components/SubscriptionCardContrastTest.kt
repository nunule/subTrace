package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeedCatalog
import com.example.ui.theme.DarkColorScheme
import com.example.ui.theme.DarkSubTrackColors
import com.example.ui.theme.LightColorScheme
import com.example.ui.theme.LightSubTrackColors
import com.example.ui.theme.highContrastOnColor
import com.example.ui.theme.wcagContrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubscriptionCardContrastTest {

    @Test
    fun `light color scheme text pairs meet WCAG AA 4_5 to 1`() {
        val pairs = listOf(
            "onBackground/background" to (LightColorScheme.onBackground to LightColorScheme.background),
            "onSurface/surface" to (LightColorScheme.onSurface to LightColorScheme.surface),
            "onSurfaceVariant/surface" to (LightColorScheme.onSurfaceVariant to LightColorScheme.surface),
            "onSurfaceVariant/surfaceContainerLow" to (LightColorScheme.onSurfaceVariant to LightColorScheme.surfaceContainerLow),
            "onSurfaceVariant/surfaceContainerHigh" to (LightColorScheme.onSurfaceVariant to LightColorScheme.surfaceContainerHigh),
            "onPrimary/primary" to (LightColorScheme.onPrimary to LightColorScheme.primary),
            "onPrimaryContainer/primaryContainer" to (LightColorScheme.onPrimaryContainer to LightColorScheme.primaryContainer),
            "onSecondaryContainer/secondaryContainer" to (LightColorScheme.onSecondaryContainer to LightColorScheme.secondaryContainer),
            "onTertiary/tertiary" to (LightColorScheme.onTertiary to LightColorScheme.tertiary),
            "onTertiaryContainer/tertiaryContainer" to (LightColorScheme.onTertiaryContainer to LightColorScheme.tertiaryContainer),
            "onError/error" to (LightColorScheme.onError to LightColorScheme.error),
            "onErrorContainer/errorContainer" to (LightColorScheme.onErrorContainer to LightColorScheme.errorContainer),
            "lightAmber" to (LightSubTrackColors.onSignalAmberContainer to LightSubTrackColors.signalAmberContainer),
            "lightGreen" to (LightSubTrackColors.onSignalGreenContainer to LightSubTrackColors.signalGreenContainer)
        )
        pairs.forEach { (name, pair) ->
            val ratio = wcagContrastRatio(pair.first, pair.second)
            assertTrue(
                "Light pair $name contrast $ratio < 4.5:1",
                ratio >= 4.5f
            )
        }
    }

    @Test
    fun `dark color scheme text pairs meet WCAG AA 4_5 to 1`() {
        val pairs = listOf(
            "onBackground/background" to (DarkColorScheme.onBackground to DarkColorScheme.background),
            "onSurface/surface" to (DarkColorScheme.onSurface to DarkColorScheme.surface),
            "onSurfaceVariant/surface" to (DarkColorScheme.onSurfaceVariant to DarkColorScheme.surface),
            "onSurfaceVariant/surfaceContainerLow" to (DarkColorScheme.onSurfaceVariant to DarkColorScheme.surfaceContainerLow),
            "onSurfaceVariant/surfaceContainerHigh" to (DarkColorScheme.onSurfaceVariant to DarkColorScheme.surfaceContainerHigh),
            "onPrimary/primary" to (DarkColorScheme.onPrimary to DarkColorScheme.primary),
            "onPrimaryContainer/primaryContainer" to (DarkColorScheme.onPrimaryContainer to DarkColorScheme.primaryContainer),
            "onSecondaryContainer/secondaryContainer" to (DarkColorScheme.onSecondaryContainer to DarkColorScheme.secondaryContainer),
            "onTertiary/tertiary" to (DarkColorScheme.onTertiary to DarkColorScheme.tertiary),
            "onTertiaryContainer/tertiaryContainer" to (DarkColorScheme.onTertiaryContainer to DarkColorScheme.tertiaryContainer),
            "onError/error" to (DarkColorScheme.onError to DarkColorScheme.error),
            "onErrorContainer/errorContainer" to (DarkColorScheme.onErrorContainer to DarkColorScheme.errorContainer),
            "darkAmber" to (DarkSubTrackColors.onSignalAmberContainer to DarkSubTrackColors.signalAmberContainer),
            "darkGreen" to (DarkSubTrackColors.onSignalGreenContainer to DarkSubTrackColors.signalGreenContainer)
        )
        pairs.forEach { (name, pair) ->
            val ratio = wcagContrastRatio(pair.first, pair.second)
            assertTrue(
                "Dark pair $name contrast $ratio < 4.5:1",
                ratio >= 4.5f
            )
        }
    }

    @Test
    fun `interactive outline borders meet WCAG 3_0 to 1 non-text contrast`() {
        val lightOutlineRatio = wcagContrastRatio(LightColorScheme.outline, LightColorScheme.surface)
        val darkOutlineRatio = wcagContrastRatio(DarkColorScheme.outline, DarkColorScheme.surface)
        assertTrue("Light outline contrast $lightOutlineRatio < 3.0", lightOutlineRatio >= 3.0f)
        assertTrue("Dark outline contrast $darkOutlineRatio < 3.0", darkOutlineRatio >= 3.0f)
    }

    @Test
    fun `highContrastOnColor guarantees WCAG AA for all preset accent and boundary colors`() {
        val allHexColors = buildSet {
            addAll(PresetCatalog.accentColors)
            PresetFeedCatalog.builtInFeeds.forEach { feed ->
                add(feed.accentColorHex)
                feed.items.forEach { add(it.colorHex) }
            }
            addAll(
                listOf(
                    "#000000",
                    "#FFFFFF",
                    "#767676",
                    "#6366F1",
                    "#8B5CF6",
                    "#10A37F",
                    "#F59E0B",
                    "#E50914"
                )
            )
        }

        assertTrue("Expected at least 15 distinct colors", allHexColors.size >= 15)

        allHexColors.forEach { hex ->
            val bg = Color(AndroidColor.parseColor(hex))
            val fg = highContrastOnColor(bg)
            val ratio = wcagContrastRatio(fg, bg)
            assertTrue(
                "highContrastOnColor for $hex produced contrast $ratio < 4.5:1",
                ratio >= 4.5f
            )
        }
    }
}
