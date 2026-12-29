package com.example

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PresetFeedCatalog
import com.example.ui.components.AddEditSubscriptionSheet
import com.example.ui.components.PresetFeedSubscriptionSheet
import com.example.ui.components.SubscriptionIcon
import com.example.util.AppLanguage
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PresetSheetsPerformanceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun addEditSheet_lazyPresetSelectionAndDecimalAmountFilteringWorkCorrectly() {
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

        // LazyRow renders quick presets and tapping populates name & amount
        composeTestRule.onNodeWithTag("quick_presets_lazy_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_fill_preset_${firstFeed.id}_0").performClick()
        composeTestRule.onNodeWithTag("input_subscription_name")
            .assertTextContains(resources.presetDisplayName(firstPreset.name))

        // Decimal amount filtering accepts up to 2 decimal places and rejects invalid inputs
        val amountField = composeTestRule.onNodeWithTag("input_subscription_amount")
        amountField.performTextClearance()
        amountField.performTextInput("42.75")
        amountField.assertTextContains("42.75")

        // Attempting to add a 3rd decimal digit or non-numeric chars is ignored
        amountField.performTextInput("9")
        amountField.assertTextContains("42.75")
        amountField.performTextInput("abc")
        amountField.assertTextContains("42.75")
    }

    @Test
    fun presetFeedSheet_lazyColumnFeedToggleAndCustomAmountFilteringWorkCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = LocalizationManager.createLocalizedResources(context, AppLanguage.EN)
        val feeds = PresetFeedCatalog.builtInFeeds
        var subscribedIds by mutableStateOf(PresetFeedCatalog.defaultSubscribedIds)
        var lastToggledId: String? = null
        var lastToggledState: Boolean? = null

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppResources provides resources) {
                MaterialTheme {
                    PresetFeedSubscriptionSheet(
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        feeds = feeds,
                        subscribedIds = subscribedIds,
                        newlySubscribedIds = emptySet(),
                        isFetchingUrl = false,
                        urlError = null,
                        onToggleFeed = { feed, checked ->
                            lastToggledId = feed.id
                            lastToggledState = checked
                            subscribedIds = if (checked) subscribedIds + feed.id else subscribedIds - feed.id
                        },
                        onAddCustomPreset = {},
                        onSubscribeUrl = {},
                        onRefreshUrlFeed = {},
                        onDeleteCustomFeed = {},
                        onClearUrlError = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("preset_feeds_lazy_column").assertIsDisplayed()

        // Toggle first feed switch
        val firstFeed = feeds.first()
        val initiallySubscribed = PresetFeedCatalog.defaultSubscribedIds.contains(firstFeed.id)
        val switchNode = composeTestRule.onNodeWithTag("feed_switch_${firstFeed.id}")
        if (initiallySubscribed) switchNode.assertIsOn() else switchNode.assertIsOff()

        switchNode.performClick()
        assertEquals(firstFeed.id, lastToggledId)
        assertEquals(!initiallySubscribed, lastToggledState)
        if (!initiallySubscribed) switchNode.assertIsOn() else switchNode.assertIsOff()

        // Verify decimal regex filtering in CustomPresetForm
        composeTestRule.onNodeWithTag("toggle_add_feed_panel_button").performClick()
        val customAmount = composeTestRule.onNodeWithTag("custom_preset_amount_input")
        customAmount.performTextClearance()
        customAmount.performTextInput("9.99")
        customAmount.assertTextContains("9.99")
        customAmount.performTextInput("5")
        customAmount.assertTextContains("9.99")
    }

    @Test
    fun subscriptionIcon_rendersVectorFallbackAndAsyncImageCleanly() {
        composeTestRule.setContent {
            MaterialTheme {
                SubscriptionIcon(
                    iconKey = "ai",
                    iconUrl = null,
                    contentDescription = "Local AI Icon",
                    tint = Color(0xFF6366F1),
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("local_icon")
                )
                SubscriptionIcon(
                    iconKey = "code",
                    iconUrl = "https://cdn.example.com/icons/linear.png",
                    contentDescription = "Remote Code Icon",
                    tint = Color(0xFF10B981),
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("remote_icon")
                )
            }
        }

        composeTestRule.onNodeWithTag("local_icon").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Local AI Icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_icon").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Remote Code Icon").assertIsDisplayed()
    }
}
