package com.example

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BillingCycle
import com.example.data.model.PresetCatalog
import com.example.data.model.Subscription
import com.example.ui.components.AccessibleColorSwatch
import com.example.ui.components.AccessibleIconTile
import com.example.ui.components.AccessibleSelectableChip
import com.example.ui.components.AccessibleSelectableRow
import com.example.ui.components.AccessibleSwitchRow
import com.example.ui.components.AddEditSubscriptionSheet
import com.example.ui.components.CurrencyDialog
import com.example.ui.components.SubscriptionItemCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SwissShapes
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.Typography
import com.example.ui.viewmodel.CategoryColorPalette
import com.example.ui.viewmodel.SummaryPeriod
import com.example.util.AppLanguage
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccessibilityAndLocaleTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun testResources(lang: AppLanguage = AppLanguage.EN) =
        LocalizationManager.createLocalizedResources(
            ApplicationProvider.getApplicationContext<Context>(),
            lang
        )

    @Test
    fun `all 15 typography slots are at least 11sp and shapes are configured`() {
        val slots = listOf(
            Typography.displayLarge,
            Typography.displayMedium,
            Typography.displaySmall,
            Typography.headlineLarge,
            Typography.headlineMedium,
            Typography.headlineSmall,
            Typography.titleLarge,
            Typography.titleMedium,
            Typography.titleSmall,
            Typography.bodyLarge,
            Typography.bodyMedium,
            Typography.bodySmall,
            Typography.labelLarge,
            Typography.labelMedium,
            Typography.labelSmall
        )
        slots.forEachIndexed { idx, style ->
            assertTrue("Typography slot $idx fontSize ${style.fontSize} < 11.sp", style.fontSize >= 11.sp)
            assertNotNull("Typography slot $idx fontFamily should not be null", style.fontFamily)
        }
        assertNotNull(SwissShapes.extraSmall)
        assertNotNull(SwissShapes.small)
        assertNotNull(SwissShapes.medium)
        assertNotNull(SwissShapes.large)
        assertNotNull(SwissShapes.extraLarge)
    }

    @Test
    @Config(sdk = [32])
    fun `AppCompatDelegate locale sync handles ZH EN and SYSTEM`() {
        LocalizationManager.applyApplicationLocale(AppLanguage.ZH)
        assertEquals("zh", AppCompatDelegate.getApplicationLocales()[0]?.language)

        LocalizationManager.applyApplicationLocale(AppLanguage.EN)
        assertEquals("en", AppCompatDelegate.getApplicationLocales()[0]?.language)

        LocalizationManager.applyApplicationLocale(AppLanguage.SYSTEM)
        assertTrue(AppCompatDelegate.getApplicationLocales().isEmpty)
    }

    @Test
    fun `theme mode summary period and deterministic category palette`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromCode("unknown"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromCode("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode("light"))

        assertEquals(SummaryPeriod.YEARLY, SummaryPeriod.fromCode(null))
        assertEquals(SummaryPeriod.MONTHLY, SummaryPeriod.fromCode("monthly"))

        val aiColor1 = CategoryColorPalette.colorHexFor("AI效率工具")
        val aiColor2 = CategoryColorPalette.colorHexFor("AI效率工具")
        assertEquals(aiColor1, aiColor2)
        assertTrue(aiColor1.startsWith("#"))
    }

    @Test
    fun `all accent colors have localized EN and ZH names`() {
        val en = testResources(AppLanguage.EN)
        val zh = testResources(AppLanguage.ZH)

        PresetCatalog.accentColors.forEach { hex ->
            val enName = en.colorName(hex)
            val zhName = zh.colorName(hex)
            assertFalse("EN color name blank for $hex", enName.isBlank())
            assertFalse("ZH color name blank for $hex", zhName.isBlank())
            assertFalse("EN color name fell back to generic for $hex", enName == en.getString(R.string.color_custom))
        }
    }

    @Test
    fun `accessible controls expose selectable and toggleable semantics`() {
        var switchState by mutableStateOf(false)
        var chipSelected by mutableStateOf(true)
        var iconSelected by mutableStateOf(true)
        var swatchSelected by mutableStateOf(true)
        var rowSelected by mutableStateOf(true)

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Column(modifier = Modifier.selectableGroup()) {
                    AccessibleSelectableChip(
                        label = "Streaming",
                        selected = chipSelected,
                        onClick = { chipSelected = !chipSelected },
                        modifier = Modifier.testTag("test_chip")
                    )
                    AccessibleSwitchRow(
                        title = "Reminders",
                        description = "Notify before billing",
                        checked = switchState,
                        onCheckedChange = { switchState = it },
                        modifier = Modifier.testTag("test_switch_row")
                    )
                    AccessibleIconTile(
                        icon = Icons.Default.Cloud,
                        label = "Cloud",
                        selected = iconSelected,
                        onClick = { iconSelected = !iconSelected },
                        modifier = Modifier.testTag("test_icon_tile")
                    )
                    AccessibleColorSwatch(
                        color = Color(0xFF6366F1),
                        colorName = "Indigo",
                        selected = swatchSelected,
                        onClick = { swatchSelected = !swatchSelected },
                        modifier = Modifier.testTag("test_swatch")
                    )
                    AccessibleSelectableRow(
                        selected = rowSelected,
                        onClick = { rowSelected = !rowSelected },
                        modifier = Modifier.testTag("test_selectable_row")
                    ) {}
                }
            }
        }

        composeRule.onNodeWithTag("test_chip").assertIsSelected()
        composeRule.onNodeWithTag("test_switch_row").assertIsOff().performClick().assertIsOn()
        composeRule.onNodeWithContentDescription("Cloud").assertIsSelected()
        composeRule.onNodeWithContentDescription("Indigo").assertIsSelected()
        composeRule.onNodeWithTag("test_selectable_row").assertIsSelected()
    }

    @Test
    fun `subscription item card exposes custom actions and renders at 200 percent font scale`() {
        val sample = Subscription(
            id = 42,
            name = "ChatGPT Plus",
            category = "AI效率工具",
            iconKey = "ai",
            amount = 20.0,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY.name,
            nextBillingDate = System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000,
            colorHex = "#10A37F"
        )
        val res = testResources()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalAppResources provides res,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(darkTheme = true) {
                    SubscriptionItemCard(
                        subscription = sample,
                        baseCurrencyCode = "CNY",
                        onClick = {},
                        onEditClick = {},
                        onRenewClick = {},
                        onToggleActiveClick = {},
                        onTestReminderClick = {},
                        onDeleteClick = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val cardNode = composeRule.onNodeWithTag("subscription_item_42").fetchSemanticsNode()
        val customActions = cardNode.config[SemanticsActions.CustomActions]
        assertTrue("Expected at least 2 custom actions (Renew, Delete) on SubscriptionItemCard", customActions.size >= 2)
        assertTrue(
            "Expected contentDescription or text on card",
            cardNode.config.contains(SemanticsProperties.Text) ||
                cardNode.config.contains(SemanticsProperties.ContentDescription)
        )
    }

    @Test
    fun `currency dialog renders at 200 percent font scale`() {
        val res = testResources()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalAppResources provides res,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(darkTheme = false) {
                    CurrencyDialog(
                        currentBaseCurrency = "CNY",
                        onSelectCurrency = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("currency_option_USD").assertIsDisplayed()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `add edit sheet exposes pinned save button at 200 percent font scale`() {
        val res = testResources()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalAppResources provides res,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(darkTheme = true) {
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    AddEditSubscriptionSheet(
                        sheetState = sheetState,
                        initialSubscription = null,
                        onDismiss = {},
                        onSave = {},
                        onDelete = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_subscription_button").assertIsDisplayed()
    }
}
