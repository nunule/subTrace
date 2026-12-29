package com.example

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PresetFeedStore
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.PresetService
import com.example.data.model.Subscription
import com.example.ui.components.AccessibleColorSwatch
import com.example.ui.components.AccessibleIconTile
import com.example.ui.components.PresetFeedsContent
import com.example.util.AppLanguage
import com.example.util.ExcelExporter
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import com.example.util.NotificationHelper
import org.junit.Rule
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SubTrack 订阅记", appName)
    }

    @Test
    fun `currency conversion symbols and formatting`() {
        val sub = Subscription(
            name = "Netflix",
            category = "影视流媒体",
            iconKey = "play",
            amount = 10.0,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY.name,
            nextBillingDate = System.currentTimeMillis()
        )
        val annualCost = sub.calculateAnnualCost()
        assertEquals(120.0, annualCost, 0.01)

        val cnyConverted = CurrencyManager.convert(annualCost, "USD", "CNY")
        assertEquals(866.4, cnyConverted, 0.1)

        // Ensure JPY and CNY symbols are visually distinct
        assertNotEquals(CurrencyManager.getSymbol("CNY"), CurrencyManager.getSymbol("JPY"))
        // Ensure thousand separators and safe formatting for non-finite values
        assertEquals("¥ 1,234.50", CurrencyManager.formatAmount(1234.5, "CNY"))
        assertEquals("JP¥ 2,500.00", CurrencyManager.formatAmount(2500.0, "JPY"))
        assertEquals("¥ 0.00", CurrencyManager.formatAmount(Double.NaN, "CNY"))
        assertEquals(0.0, CurrencyManager.convert(Double.POSITIVE_INFINITY, "USD", "CNY"), 0.001)
    }

    @Test
    fun `annual cost across all billing cycles`() {
        val now = System.currentTimeMillis()
        val base = Subscription(
            name = "Test", category = "其他", iconKey = "card",
            amount = 10.0, currency = "CNY", nextBillingDate = now
        )
        assertEquals(520.0, base.copy(billingCycle = BillingCycle.WEEKLY.name).calculateAnnualCost(), 0.01)
        assertEquals(120.0, base.copy(billingCycle = BillingCycle.MONTHLY.name).calculateAnnualCost(), 0.01)
        assertEquals(40.0, base.copy(billingCycle = BillingCycle.QUARTERLY.name).calculateAnnualCost(), 0.01)
        assertEquals(10.0, base.copy(billingCycle = BillingCycle.YEARLY.name).calculateAnnualCost(), 0.01)
        assertEquals(0.0, base.copy(amount = -5.0).calculateAnnualCost(), 0.01)
    }

    @Test
    fun `date picker utc round trip preserves calendar date`() {
        val originalTz = TimeZone.getDefault()
        try {
            listOf("Asia/Shanghai", "America/Los_Angeles", "UTC").forEach { tzId ->
                TimeZone.setDefault(TimeZone.getTimeZone(tzId))
                val localCal = Calendar.getInstance().apply {
                    clear()
                    set(2026, Calendar.OCTOBER, 20, 15, 45, 0)
                }
                val utcMillis = Subscription.localMillisToUtcMidnight(localCal.timeInMillis)
                val roundTripped = Subscription.utcMidnightToLocalMillis(utcMillis)
                val resultCal = Calendar.getInstance().apply { timeInMillis = roundTripped }
                assertEquals("Year mismatch in $tzId", 2026, resultCal.get(Calendar.YEAR))
                assertEquals("Month mismatch in $tzId", Calendar.OCTOBER, resultCal.get(Calendar.MONTH))
                assertEquals("Day mismatch in $tzId", 20, resultCal.get(Calendar.DAY_OF_MONTH))
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `daysUntilBilling and calculateNextCycleDate work accurately`() {
        val nowCal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 25, 10, 0, 0)
        }
        val futureCal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 28, 22, 0, 0)
        }
        val pastCal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 23, 8, 0, 0)
        }
        val subFuture = Subscription(
            name = "Future", category = "其他", iconKey = "card",
            amount = 10.0, currency = "CNY", nextBillingDate = futureCal.timeInMillis
        )
        assertEquals(3, subFuture.daysUntilBilling(nowCal.timeInMillis))

        val subPast = subFuture.copy(nextBillingDate = pastCal.timeInMillis)
        assertEquals(-2, subPast.daysUntilBilling(nowCal.timeInMillis))

        val nextMonth = Calendar.getInstance().apply { timeInMillis = subFuture.calculateNextCycleDate() }
        assertEquals(2027, nextMonth.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, nextMonth.get(Calendar.MONTH))
        assertEquals(28, nextMonth.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `reminder trigger time never fires 5s later and cancels overdue`() {
        val nowCal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 25, 14, 0, 0)
        }
        val twoDaysLater = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 27, 0, 0, 0)
        }.timeInMillis

        // reminderDaysBefore=3 means target Dec 24 09:30 already passed -> schedule Dec 26 09:30
        val trigger = NotificationHelper.calculateReminderTriggerTime(
            nextBillingDate = twoDaysLater,
            reminderDaysBefore = 3,
            nowMillis = nowCal.timeInMillis
        )
        assertNotNull(trigger)
        val triggerCal = Calendar.getInstance().apply { timeInMillis = trigger!! }
        assertEquals(26, triggerCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, triggerCal.get(Calendar.MINUTE))

        // Overdue billing date returns null
        val yesterday = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 24, 0, 0, 0)
        }.timeInMillis
        assertNull(
            NotificationHelper.calculateReminderTriggerTime(
                nextBillingDate = yesterday,
                reminderDaysBefore = 3,
                nowMillis = nowCal.timeInMillis
            )
        )
    }

    @Test
    fun `reminder copy accurately reflects days left in zh and en`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val (zhTodayTitle, zhTodayBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", 0, AppLanguage.ZH
        )
        assertTrue(zhTodayTitle.contains("今日"))
        assertTrue(zhTodayBody.contains("今日扣费"))

        val (zhTomorrowTitle, zhTomorrowBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", 1, AppLanguage.ZH
        )
        assertTrue(zhTomorrowTitle.contains("续费提醒"))
        assertTrue(zhTomorrowBody.contains("明日扣费"))

        val (zhOverdueTitle, zhOverdueBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", -4, AppLanguage.ZH
        )
        assertTrue(zhOverdueTitle.contains("逾期"))
        assertTrue(zhOverdueBody.contains("4 天"))

        val (enTodayTitle, enTodayBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", 0, AppLanguage.EN
        )
        assertTrue(enTodayTitle.contains("Due Today"))
        assertTrue(enTodayBody.contains("today"))

        val (enTomorrowTitle, enTomorrowBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", 1, AppLanguage.EN
        )
        assertTrue(enTomorrowTitle.contains("Reminder"))
        assertTrue(enTomorrowBody.contains("tomorrow"))

        val (enOverdueTitle, enOverdueBody) = NotificationHelper.buildReminderContent(
            context, "Netflix", 15.49, "USD", -4, AppLanguage.EN
        )
        assertTrue(enOverdueTitle.contains("Overdue"))
        assertTrue(enOverdueBody.contains("4 days"))
    }

    @Test
    fun `localization supports chinese and english strings mappings and persistence`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val zhRes = LocalizationManager.createLocalizedResources(context, AppLanguage.ZH)
        assertTrue(zhRes.isChinese())
        assertEquals("订阅记", zhRes.getString(R.string.app_title))
        assertEquals("AI效率工具", zhRes.categoryLabel("AI效率工具"))
        assertEquals("每月", zhRes.cycleLabel(BillingCycle.MONTHLY))
        assertEquals("健身房年卡", zhRes.presetDisplayName("健身房年卡"))
        assertEquals("美元 (USD)", zhRes.currencyDisplayName("USD"))
        assertTrue(zhRes.formatDate(0L).contains("年"))

        val enRes = LocalizationManager.createLocalizedResources(context, AppLanguage.EN)
        assertTrue(!enRes.isChinese())
        assertEquals("SubTrack", enRes.getString(R.string.app_title))
        assertEquals("AI & Tools", enRes.categoryLabel("AI效率工具"))
        assertEquals("Monthly", enRes.cycleLabel(BillingCycle.MONTHLY))
        assertEquals("Gym Membership", enRes.presetDisplayName("健身房年卡"))
        assertEquals("US Dollar (USD)", enRes.currencyDisplayName("USD"))
        assertTrue(!enRes.formatDate(0L).contains("年"))

        LocalizationManager.saveLanguage(context, AppLanguage.EN)
        assertEquals(AppLanguage.EN, LocalizationManager.getSavedLanguage(context))
        LocalizationManager.saveLanguage(context, AppLanguage.ZH)
        assertEquals(AppLanguage.ZH, LocalizationManager.getSavedLanguage(context))
        LocalizationManager.saveLanguage(context, AppLanguage.SYSTEM)
        assertEquals(AppLanguage.SYSTEM, LocalizationManager.getSavedLanguage(context))
    }

    @Test
    fun `preset catalog integrity`() {
        assertTrue(PresetCatalog.categories.contains("其他"))
        PresetCatalog.presets.forEach { preset ->
            assertTrue(
                "Category missing for ${preset.name}",
                PresetCatalog.categories.contains(preset.category)
            )
            assertTrue(
                "Currency unsupported for ${preset.name}",
                CurrencyManager.supportedCurrencies.any { it.code == preset.defaultCurrency }
            )
            assertNotEquals("#000000", preset.colorHex)
        }
    }

    @Test
    fun `room insertAll returns distinct generated ids`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val now = System.currentTimeMillis()
            val items = listOf(
                Subscription(name = "A", category = "其他", iconKey = "card", amount = 10.0, currency = "CNY", nextBillingDate = now),
                Subscription(name = "B", category = "其他", iconKey = "card", amount = 20.0, currency = "USD", nextBillingDate = now)
            )
            val ids = db.subscriptionDao().insertAll(items)
            assertEquals(2, ids.size)
            assertTrue(ids[0] > 0L)
            assertTrue(ids[1] > 0L)
            assertNotEquals(ids[0], ids[1])
        } finally {
            db.close()
        }
    }

    @Test
    fun `excel exporter produces valid xlsx workbook with zh and en localization`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val subs = listOf(
            Subscription(
                name = "ChatGPT & Friends <Pro>",
                category = "AI效率工具",
                iconKey = "ai",
                amount = 20.0,
                currency = "USD",
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = 1767225600000L,
                reminderDaysBefore = 3,
                notes = "Card \"8888\" & Team"
            ),
            Subscription(
                name = "健身房年卡",
                category = "健身运动",
                iconKey = "fitness",
                amount = 1980.0,
                currency = "CNY",
                billingCycle = BillingCycle.YEARLY.name,
                nextBillingDate = 1767225600000L,
                isActive = false
            )
        )

        listOf(AppLanguage.ZH, AppLanguage.EN).forEach { lang ->
            val res = LocalizationManager.createLocalizedResources(context, lang)
            val baos = ByteArrayOutputStream()
            ExcelExporter.writeWorkbook(baos, subs, "CNY", res, nowMillis = 1767225600000L)
            val bytes = baos.toByteArray()
            assertTrue(bytes.isNotEmpty())

            val entries = mutableMapOf<String, String>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                    entry = zis.nextEntry
                }
            }

            assertTrue(entries.containsKey("[Content_Types].xml"))
            assertTrue(entries.containsKey("_rels/.rels"))
            assertTrue(entries.containsKey("xl/workbook.xml"))
            assertTrue(entries.containsKey("xl/styles.xml"))
            assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
            assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))

            val sheet1 = entries["xl/worksheets/sheet1.xml"]!!
            assertTrue(sheet1.contains("ChatGPT &amp; Friends &lt;Pro&gt;"))
            assertTrue(sheet1.contains("Card &quot;8888&quot; &amp; Team"))
            assertTrue(sheet1.contains("20.0"))
            assertTrue(sheet1.contains(res.getString(R.string.excel_col_name)))
            assertTrue(sheet1.contains(res.getString(R.string.excel_status_paused)))

            val sheet2 = entries["xl/worksheets/sheet2.xml"]!!
            assertTrue(sheet2.contains(res.getString(R.string.excel_summary_annual_total)))
        }
    }

    @Test
    fun `preset feeds catalog store persistence and json parsing work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PresetFeedStore(context)

        // Built-in catalog integrity
        assertTrue(PresetFeedCatalog.builtInFeeds.size >= 6)
        PresetFeedCatalog.builtInFeeds.forEach { feed ->
            assertTrue("Feed ${feed.id} should not be empty", feed.items.isNotEmpty())
            feed.items.forEach { item ->
                assertTrue(
                    "Invalid category for ${item.name}",
                    PresetCatalog.categories.contains(item.category) && item.category != "全部"
                )
                assertTrue(
                    "Unsupported currency for ${item.name}",
                    CurrencyManager.supportedCurrencies.any { it.code == item.defaultCurrency }
                )
            }
        }

        // Subscribed IDs persistence
        val initial = store.loadSubscribedIds()
        assertEquals(PresetFeedCatalog.defaultSubscribedIds, initial)
        val updated = initial + PresetFeedCatalog.FEED_GAMING
        store.saveSubscribedIds(updated)
        assertTrue(store.loadSubscribedIds().contains(PresetFeedCatalog.FEED_GAMING))

        // Valid JSON feed parsing (with HTTPS iconUrl on feed and item)
        val sampleJson = """
            {
              "name": "Dev Tools Pack",
              "description": "Engineering subscriptions",
              "iconKey": "code",
              "iconUrl": "https://cdn.example.com/icons/devtools.png",
              "accentColorHex": "#6366F1",
              "items": [
                {
                  "name": "Linear",
                  "category": "AI效率工具",
                  "iconKey": "code",
                  "iconUrl": "https://cdn.example.com/icons/linear.png",
                  "amount": 8.0,
                  "currency": "USD",
                  "cycle": "MONTHLY",
                  "colorHex": "#5E6AD2"
                },
                {
                  "name": "InsecureItem",
                  "category": "其他",
                  "iconKey": "card",
                  "iconUrl": "http://insecure.example.com/icon.png",
                  "amount": 5.0,
                  "currency": "USD",
                  "cycle": "MONTHLY",
                  "colorHex": "#64748B"
                }
              ]
            }
        """.trimIndent()
        val parsed = PresetFeedStore.parseFeedJson(sampleJson, feedUrl = "https://example.com/feed.json")
        assertTrue(parsed.isSuccess)
        val feed = parsed.getOrThrow()
        assertEquals("Dev Tools Pack", feed.customTitle)
        assertEquals("https://cdn.example.com/icons/devtools.png", feed.iconUrl)
        assertEquals(2, feed.items.size)
        assertEquals("Linear", feed.items[0].name)
        assertEquals("https://cdn.example.com/icons/linear.png", feed.items[0].iconUrl)
        assertNull(feed.items[1].iconUrl)

        // Serialization round-trip preserves iconUrl
        store.saveCustomFeeds(listOf(feed))
        val reloaded = store.loadCustomFeeds()
        assertEquals(1, reloaded.size)
        assertEquals("https://cdn.example.com/icons/devtools.png", reloaded[0].iconUrl)
        assertEquals("https://cdn.example.com/icons/linear.png", reloaded[0].items[0].iconUrl)

        // sanitizeIconUrl rejects non-HTTPS and blank inputs
        assertEquals("https://a.com/x.webp", PresetFeedStore.sanitizeIconUrl(" https://a.com/x.webp "))
        assertNull(PresetFeedStore.sanitizeIconUrl("http://a.com/x.png"))
        assertNull(PresetFeedStore.sanitizeIconUrl("javascript:alert(1)"))
        assertNull(PresetFeedStore.sanitizeIconUrl(""))

        // Invalid JSON fails cleanly
        val invalid = PresetFeedStore.parseFeedJson("""{"name": "", "items": []}""")
        assertTrue(invalid.isFailure)

        // Clean up custom prefs state
        store.saveCustomFeeds(emptyList())
        store.saveSubscribedIds(PresetFeedCatalog.defaultSubscribedIds)
        val dummy = PresetService("Test", "其他", "card", 1.0, "CNY", BillingCycle.MONTHLY, "#6366F1")
        assertEquals("Test", dummy.name)
    }

    @Test
    fun `room preserves iconUrl and migration 1 to 2 adds iconUrl column`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val id = db.subscriptionDao().insertSubscription(
                Subscription(
                    name = "Linear",
                    category = "AI效率工具",
                    iconKey = "code",
                    amount = 8.0,
                    currency = "USD",
                    nextBillingDate = System.currentTimeMillis(),
                    iconUrl = "https://cdn.example.com/icons/linear.png"
                )
            )
            val saved = db.subscriptionDao().getSubscriptionById(id)
            assertNotNull(saved)
            assertEquals("https://cdn.example.com/icons/linear.png", saved?.iconUrl)
        } finally {
            db.close()
        }

        // Smoke-check MIGRATION_1_2 SQL against a v1 schema table
        val helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE subscriptions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)"
                        )
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldV: Int, newV: Int) {}
                })
                .build()
        )
        try {
            val rawDb = helper.writableDatabase
            AppDatabase.MIGRATION_1_2.migrate(rawDb)
            rawDb.query("PRAGMA table_info(subscriptions)").use { cursor ->
                val cols = mutableListOf<String>()
                while (cursor.moveToNext()) {
                    cols.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
                }
                assertTrue("Expected iconUrl column after MIGRATION_1_2", cols.contains("iconUrl"))
            }
        } finally {
            helper.close()
        }
    }

    @Test
    fun `custom preset form renders all five localized section headings in english`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = LocalizationManager.createLocalizedResources(context, AppLanguage.EN)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppResources provides resources) {
                MaterialTheme {
                    PresetFeedsContent(
                        feeds = PresetFeedCatalog.builtInFeeds,
                        subscribedIds = PresetFeedCatalog.defaultSubscribedIds,
                        newlySubscribedIds = emptySet(),
                        isFetchingUrl = false,
                        urlError = null,
                        onToggleFeed = { _, _ -> },
                        onAddCustomPreset = {},
                        onSubscribeUrl = {},
                        onRefreshUrlFeed = {},
                        onDeleteCustomFeed = {},
                        onClearUrlError = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("toggle_add_feed_panel_button").performClick()
        composeTestRule.waitForIdle()

        listOf(
            R.string.sheet_currency_label,
            R.string.sheet_cycle_label,
            R.string.sheet_category_label,
            R.string.sheet_icon_label,
            R.string.sheet_color_label
        ).forEach { resId ->
            composeTestRule.onNodeWithText(resources.getString(resId)).assertExists()
        }
    }

    @Test
    fun `custom preset form renders all five localized section headings in chinese`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = LocalizationManager.createLocalizedResources(context, AppLanguage.ZH)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppResources provides resources) {
                MaterialTheme {
                    PresetFeedsContent(
                        feeds = PresetFeedCatalog.builtInFeeds,
                        subscribedIds = PresetFeedCatalog.defaultSubscribedIds,
                        newlySubscribedIds = emptySet(),
                        isFetchingUrl = false,
                        urlError = null,
                        onToggleFeed = { _, _ -> },
                        onAddCustomPreset = {},
                        onSubscribeUrl = {},
                        onRefreshUrlFeed = {},
                        onDeleteCustomFeed = {},
                        onClearUrlError = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("toggle_add_feed_panel_button").performClick()
        composeTestRule.waitForIdle()

        listOf(
            R.string.sheet_currency_label,
            R.string.sheet_cycle_label,
            R.string.sheet_category_label,
            R.string.sheet_icon_label,
            R.string.sheet_color_label
        ).forEach { resId ->
            composeTestRule.onNodeWithText(resources.getString(resId)).assertExists()
        }
    }

    @Test
    fun `shared icon and color selectors meet 48dp touch target bounds and toggle selection`() {
        composeTestRule.setContent {
            MaterialTheme {
                var iconSelected by remember { mutableStateOf(false) }
                var colorSelected by remember { mutableStateOf(false) }
                Row {
                    AccessibleIconTile(
                        icon = Icons.Default.MusicNote,
                        label = "Music",
                        selected = iconSelected,
                        onClick = { iconSelected = true },
                        modifier = Modifier.testTag("shared_icon_tile")
                    )
                    AccessibleColorSwatch(
                        color = Color(0xFF6366F1),
                        colorName = "Indigo",
                        selected = colorSelected,
                        onClick = { colorSelected = true },
                        modifier = Modifier.testTag("shared_color_swatch")
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("shared_icon_tile")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
            .assertIsSelected()

        composeTestRule.onNodeWithTag("shared_color_swatch")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
            .assertIsSelected()
    }
}
