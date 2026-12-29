package com.example

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.PresetService
import com.example.ui.components.AddEditSubscriptionSheet
import com.example.ui.components.PresetFeedSubscriptionSheet
import com.example.util.AppLanguage
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h2000dp")
class PresetTouchTargetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun customPresetForm_iconTilesAndColorSwatches_haveAtLeast48dpTouchTargetsAndUpdateSelection() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = LocalizationManager.createLocalizedResources(context, AppLanguage.EN)
        var addedPreset: PresetService? = null

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppResources provides resources) {
                MaterialTheme {
                    PresetFeedSubscriptionSheet(
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        feeds = PresetFeedCatalog.builtInFeeds,
                        subscribedIds = PresetFeedCatalog.defaultSubscribedIds,
                        newlySubscribedIds = emptySet(),
                        isFetchingUrl = false,
                        urlError = null,
                        onToggleFeed = { _, _ -> },
                        onAddCustomPreset = { addedPreset = it },
                        onSubscribeUrl = {},
                        onRefreshUrlFeed = {},
                        onDeleteCustomFeed = {},
                        onClearUrlError = {},
                        onDismiss = {}
                    )
                }
            }
        }

        // Open custom preset add panel
        composeTestRule.onNodeWithTag("toggle_add_feed_panel_button").performClick()
        composeTestRule.waitForIdle()

        // Verify all 8 icon tiles in CustomPresetForm are >= 48dp x 48dp
        PresetCatalog.iconKeyList.take(8).forEach { (key, _) ->
            val node = composeTestRule.onNodeWithTag("custom_preset_icon_$key")
            node.assertWidthIsAtLeast(48.dp)
            node.assertHeightIsAtLeast(48.dp)
        }

        // Tap an icon tile and verify selection updates
        val targetIcon = composeTestRule.onNodeWithTag("custom_preset_icon_music")
        targetIcon.performClick()
        targetIcon.assertIsSelected()

        // Verify all 7 color swatches in CustomPresetForm are >= 48dp x 48dp
        PresetCatalog.accentColors.take(7).forEach { hex ->
            val node = composeTestRule.onNodeWithTag("custom_preset_color_$hex")
            node.performScrollTo()
            node.assertWidthIsAtLeast(48.dp)
            node.assertHeightIsAtLeast(48.dp)
        }

        // Tap a color swatch and verify selection updates
        val targetColorHex = PresetCatalog.accentColors[2]
        val targetColor = composeTestRule.onNodeWithTag("custom_preset_color_$targetColorHex")
        targetColor.performScrollTo()
        targetColor.performClick()
        targetColor.assertIsSelected()
    }

    @Test
    fun addEditSheet_quickFillCardsAndIconColorSelectors_haveAtLeast48dpTouchTargets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = LocalizationManager.createLocalizedResources(context, AppLanguage.EN)
        val subscribedFeeds = PresetFeedCatalog.builtInFeeds.take(2)
        val firstFeed = subscribedFeeds.first()
        val firstPreset = firstFeed.items.first()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppResources provides resources) {
                MaterialTheme {
                    AddEditSubscriptionSheet(
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        initialSubscription = null,
                        subscribedFeeds = subscribedFeeds,
                        totalFeedCount = PresetFeedCatalog.builtInFeeds.size,
                        onDismiss = {},
                        onSave = {},
                        onDelete = {}
                    )
                }
            }
        }

        // Verify quick-fill preset card is >= 48dp x 48dp and populates fields on tap
        val firstQuickFill = composeTestRule.onNodeWithTag("quick_fill_preset_${firstFeed.id}_0")
        firstQuickFill.assertWidthIsAtLeast(48.dp)
        firstQuickFill.assertHeightIsAtLeast(48.dp)
        firstQuickFill.performClick()

        composeTestRule.onNodeWithTag("input_subscription_name")
            .assertTextContains(resources.presetDisplayName(firstPreset.name))

        // Verify icon tiles in AddEditSubscriptionSheet are >= 48dp x 48dp and toggle selection
        val musicIcon = composeTestRule.onNodeWithTag("sheet_icon_music")
        musicIcon.performScrollTo()
        musicIcon.assertWidthIsAtLeast(48.dp)
        musicIcon.assertHeightIsAtLeast(48.dp)
        musicIcon.performClick()
        musicIcon.assertIsSelected()

        // Verify color swatches in AddEditSubscriptionSheet are >= 48dp x 48dp and toggle selection
        val targetHex = PresetCatalog.accentColors[3]
        val colorSwatch = composeTestRule.onNodeWithTag("sheet_color_$targetHex")
        colorSwatch.performScrollTo()
        colorSwatch.assertWidthIsAtLeast(48.dp)
        colorSwatch.assertHeightIsAtLeast(48.dp)
        colorSwatch.performClick()
        colorSwatch.assertIsSelected()
    }
}
