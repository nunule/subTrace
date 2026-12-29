package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.SummaryCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CategorySpend
import com.example.ui.viewmodel.SummaryPeriod
import com.example.util.AppLanguage
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SummaryCardRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBreakdowns = listOf(
        CategorySpend("AI效率工具", 1200.0, 0.35f, "#10A37F"),
        CategorySpend("影视流媒体", 800.0, 0.25f, "#E50914"),
        CategorySpend("云存储", 500.0, 0.15f, "#007AFF"),
        CategorySpend("音乐音频", 400.0, 0.10f, "#1DB954"),
        CategorySpend("游戏娱乐", 300.0, 0.08f, "#8B5CF6"),
        CategorySpend("其他", 200.0, 0.07f, "#64748B")
    )

    private fun testResources() = LocalizationManager.createLocalizedResources(
        ApplicationProvider.getApplicationContext<Context>(),
        AppLanguage.EN
    )

    @Test
    fun `summary card toggles period and isolates animation recompositions`() {
        var totalAnnual by mutableDoubleStateOf(1200.0)
        var monthlyAvg by mutableDoubleStateOf(100.0)
        var period by mutableStateOf(SummaryPeriod.YEARLY)
        var outerRecompositions = 0
        val res = testResources()

        composeRule.setContent {
            CompositionLocalProvider(LocalAppResources provides res) {
                MyApplicationTheme(darkTheme = true) {
                    SideEffect { outerRecompositions++ }
                    SummaryCard(
                        totalAnnualAmount = totalAnnual,
                        monthlyAverageAmount = monthlyAvg,
                        baseCurrencyCode = "CNY",
                        activeCount = 4,
                        upcomingCount7Days = 2,
                        overdueCount = 1,
                        categoryBreakdowns = sampleBreakdowns,
                        selectedPeriod = period,
                        onPeriodChange = { period = it },
                        showCategoryBreakdown = true
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val baselineRecompositions = outerRecompositions

        // Trigger amount update — animation frames should happen inside AnimatedAmountText leaf
        composeRule.runOnUiThread {
            totalAnnual = 2400.0
            monthlyAvg = 200.0
        }
        composeRule.waitForIdle()

        // Outer host should recompose at most once for the state write (not per animation frame)
        assertTrue(
            "Expected outer host recompositions to stay bounded, got ${outerRecompositions - baselineRecompositions}",
            (outerRecompositions - baselineRecompositions) <= 2
        )

        // Toggle Monthly/Yearly period
        composeRule.onNodeWithTag("period_toggle_monthly").performClick()
        composeRule.waitForIdle()
        assertEquals(SummaryPeriod.MONTHLY, period)

        composeRule.onNodeWithTag("period_toggle_yearly").performClick()
        composeRule.waitForIdle()
        assertEquals(SummaryPeriod.YEARLY, period)
    }

    @Test
    fun `summary card exposes heading semantics and expandable legend`() {
        val res = testResources()
        composeRule.setContent {
            CompositionLocalProvider(LocalAppResources provides res) {
                MyApplicationTheme(darkTheme = false) {
                    SummaryCard(
                        totalAnnualAmount = 3400.0,
                        monthlyAverageAmount = 283.33,
                        baseCurrencyCode = "CNY",
                        activeCount = 6,
                        upcomingCount7Days = 1,
                        overdueCount = 0,
                        categoryBreakdowns = sampleBreakdowns,
                        selectedPeriod = SummaryPeriod.YEARLY,
                        onPeriodChange = {},
                        showCategoryBreakdown = true
                    )
                }
            }
        }

        // Heading semantics present on SummaryCard
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
            .let { nodes ->
                assertTrue("Expected at least one Heading node in SummaryCard", nodes.isNotEmpty())
            }

        // Expandable legend toggle exists for >4 categories
        composeRule.onNodeWithTag("toggle_category_legend_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_category_legend_button").assertIsDisplayed()
    }

    @Test
    fun `summary card renders cleanly at 200 percent font scale`() {
        val res = testResources()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalAppResources provides res,
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(darkTheme = true) {
                    SummaryCard(
                        totalAnnualAmount = 9999.99,
                        monthlyAverageAmount = 833.33,
                        baseCurrencyCode = "USD",
                        activeCount = 12,
                        upcomingCount7Days = 3,
                        overdueCount = 2,
                        categoryBreakdowns = sampleBreakdowns,
                        selectedPeriod = SummaryPeriod.MONTHLY,
                        onPeriodChange = {},
                        showCategoryBreakdown = true
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("summary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("period_toggle_monthly").assertIsDisplayed()
    }
}
