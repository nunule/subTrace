package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PresetFeedStore
import com.example.data.model.BillingCycle
import com.example.data.model.PresetFeed
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.PresetService
import com.example.data.model.Subscription
import com.example.data.repository.SubscriptionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubscriptionViewModelTest {

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var repository: SubscriptionRepository

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        // Mark initial seeding as already completed so tests control exact DB contents
        application.getSharedPreferences("subtrack_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .putBoolean("has_seeded_initial_data", true)
            .apply()

        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = SubscriptionRepository(database.subscriptionDao())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `startup loads saved preset feeds asynchronously on IO without blocking built-in defaults`() = runTest {
        val mainDispatcher = StandardTestDispatcher(testScheduler)
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val defaultDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(mainDispatcher)

        // Pre-populate SharedPreferences with existing custom feed and subscribed IDs
        val seedStore = PresetFeedStore(application, ioDispatcher)
        val savedFeed = PresetFeed(
            id = "custom_saved_1",
            iconKey = "code",
            accentColorHex = "#6366F1",
            items = listOf(
                PresetService(
                    name = "Linear",
                    category = "AI效率工具",
                    iconKey = "code",
                    defaultAmount = 8.0,
                    defaultCurrency = "USD",
                    defaultCycle = BillingCycle.MONTHLY,
                    colorHex = "#5E6AD2"
                )
            ),
            isBuiltIn = false,
            customTitle = "Saved Pack"
        )
        seedStore.saveCustomFeeds(listOf(savedFeed))
        seedStore.saveSubscribedIds(PresetFeedCatalog.defaultSubscribedIds + "custom_saved_1")

        val store = PresetFeedStore(application, ioDispatcher)
        val viewModel = SubscriptionViewModel(
            application = application,
            repository = repository,
            feedStore = store,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher
        )

        // Before IO coroutines run, built-in feeds are immediately available and custom feeds are not loaded yet
        assertEquals(PresetFeedCatalog.builtInFeeds, viewModel.presetFeedState.value.allFeeds)
        assertEquals(PresetFeedCatalog.defaultSubscribedIds, viewModel.presetFeedState.value.subscribedIds)

        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.presetFeedState.collect {}
        }

        advanceUntilIdle()

        // After IO completes, saved custom feeds and subscribed IDs are loaded
        assertTrue(viewModel.presetFeedState.value.allFeeds.any { it.id == "custom_saved_1" })
        assertTrue(viewModel.presetFeedState.value.subscribedIds.contains("custom_saved_1"))

        collectJob.cancel()
    }

    @Test
    fun `rapid back-to-back custom preset writes preserve all changes in order`() = runTest {
        val mainDispatcher = StandardTestDispatcher(testScheduler)
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val defaultDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(mainDispatcher)

        val store = PresetFeedStore(application, ioDispatcher)
        val viewModel = SubscriptionViewModel(
            application = application,
            repository = repository,
            feedStore = store,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher
        )

        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.presetFeedState.collect {}
        }
        advanceUntilIdle()

        val presets = (1..5).map { idx ->
            PresetService(
                name = "Service $idx",
                category = "其他",
                iconKey = "card",
                defaultAmount = idx * 10.0,
                defaultCurrency = "USD",
                defaultCycle = BillingCycle.MONTHLY,
                colorHex = "#6366F1"
            )
        }

        // Fire rapid back-to-back mutations without waiting for IO between calls
        presets.forEach { viewModel.addCustomPreset(it) }
        viewModel.toggleFeedSubscription(PresetFeedCatalog.FEED_GAMING, true)
        viewModel.toggleFeedSubscription(PresetFeedCatalog.FEED_GAMING, false)
        viewModel.toggleFeedSubscription(PresetFeedCatalog.FEED_GAMING, true)

        advanceUntilIdle()

        val persistedFeeds = store.loadCustomFeedsAsync()
        val localFeed = persistedFeeds.firstOrNull { it.id == PresetFeedCatalog.FEED_CUSTOM_LOCAL }
        assertEquals(5, localFeed?.items?.size)
        // Newest added item is prepended first
        assertEquals(
            listOf("Service 5", "Service 4", "Service 3", "Service 2", "Service 1"),
            localFeed?.items?.map { it.name }
        )

        val persistedIds = store.loadSubscribedIdsAsync()
        assertTrue(persistedIds.contains(PresetFeedCatalog.FEED_CUSTOM_LOCAL))
        assertTrue(persistedIds.contains(PresetFeedCatalog.FEED_GAMING))

        collectJob.cancel()
    }

    @Test
    fun `PresetFeedStore concurrent async writes serialize cleanly without losing latest state`() = runTest {
        val store = PresetFeedStore(application, Dispatchers.IO)

        val feedsList = (1..10).map { count ->
            listOf(
                PresetFeed(
                    id = "feed_$count",
                    iconKey = "card",
                    accentColorHex = "#6366F1",
                    items = listOf(
                        PresetService(
                            name = "Item $count",
                            category = "其他",
                            iconKey = "card",
                            defaultAmount = count.toDouble(),
                            defaultCurrency = "CNY",
                            defaultCycle = BillingCycle.MONTHLY,
                            colorHex = "#6366F1"
                        )
                    ),
                    isBuiltIn = false,
                    customTitle = "Feed $count"
                )
            )
        }

        // Launch sequential-generation writes concurrently onto Dispatchers.IO
        val jobs = feedsList.map { feeds ->
            async { store.saveCustomFeedsAsync(feeds) }
        }
        jobs.awaitAll()

        val persisted = store.loadCustomFeedsAsync()
        assertEquals(1, persisted.size)
        assertEquals("feed_10", persisted.first().id)
    }

    @Test
    fun `dialog and sheet mutators update dialogState without emitting new uiState`() = runTest {
        val mainDispatcher = StandardTestDispatcher(testScheduler)
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val defaultDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(mainDispatcher)

        val now = System.currentTimeMillis()
        val sub = Subscription(
            name = "Netflix",
            category = "影视流媒体",
            iconKey = "play",
            amount = 15.0,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY.name,
            nextBillingDate = now,
            isActive = true
        )
        val insertedId = repository.insertSubscription(sub)
        val savedSub = sub.copy(id = insertedId)

        val store = PresetFeedStore(application, ioDispatcher)
        val viewModel = SubscriptionViewModel(
            application = application,
            repository = repository,
            feedStore = store,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher
        )

        val uiStates = mutableListOf<SubscriptionUiState>()
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.toList(uiStates)
        }
        advanceUntilIdle()

        val emissionsBeforeDialogs = uiStates.size
        assertTrue(emissionsBeforeDialogs >= 1)
        assertEquals(1, viewModel.uiState.value.subscriptions.size)

        // Exercise all seven modal mutators
        viewModel.openAddSheet()
        assertTrue(viewModel.dialogState.value.isAddEditSheetOpen)
        assertNull(viewModel.dialogState.value.editingSubscription)

        viewModel.openEditSheet(savedSub)
        assertTrue(viewModel.dialogState.value.isAddEditSheetOpen)
        assertEquals(savedSub, viewModel.dialogState.value.editingSubscription)

        viewModel.closeSheet()
        assertFalse(viewModel.dialogState.value.isAddEditSheetOpen)
        assertNull(viewModel.dialogState.value.editingSubscription)

        viewModel.openCurrencyDialog()
        assertTrue(viewModel.dialogState.value.isCurrencyDialogOpen)

        viewModel.closeCurrencyDialog()
        assertFalse(viewModel.dialogState.value.isCurrencyDialogOpen)

        viewModel.openPresetFeedsSheet()
        assertTrue(viewModel.dialogState.value.isPresetFeedsSheetOpen)

        viewModel.closePresetFeedsSheet()
        assertFalse(viewModel.dialogState.value.isPresetFeedsSheetOpen)

        advanceUntilIdle()

        // Zero additional uiState emissions occurred during all seven dialog toggles
        assertEquals(emissionsBeforeDialogs, uiStates.size)

        collectJob.cancel()
    }

    @Test
    fun `uiState computes activeCount due counts analytics and annual cost sorting accurately`() = runTest {
        val mainDispatcher = StandardTestDispatcher(testScheduler)
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val defaultDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(mainDispatcher)

        fun daysFromToday(days: Int): Long {
            return Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, days)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val items = listOf(
            Subscription(
                name = "Overdue Active",
                category = "AI效率工具",
                iconKey = "ai",
                amount = 20.0,
                currency = "USD", // 20 * 12 * 7.22 = 1732.8 CNY
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = daysFromToday(-2),
                isActive = true
            ),
            Subscription(
                name = "Due Tomorrow Active",
                category = "云存储",
                iconKey = "cloud",
                amount = 100.0,
                currency = "CNY", // 100 * 12 = 1200 CNY
                billingCycle = BillingCycle.MONTHLY.name,
                nextBillingDate = daysFromToday(1),
                isActive = true
            ),
            Subscription(
                name = "Upcoming Active",
                category = "音乐音频",
                iconKey = "music",
                amount = 500.0,
                currency = "CNY", // 500 CNY/yr
                billingCycle = BillingCycle.YEARLY.name,
                nextBillingDate = daysFromToday(5),
                isActive = true
            ),
            Subscription(
                name = "Paused Expensive",
                category = "健身运动",
                iconKey = "fitness",
                amount = 5000.0,
                currency = "CNY",
                billingCycle = BillingCycle.YEARLY.name,
                nextBillingDate = daysFromToday(1),
                isActive = false
            )
        )
        repository.insertAll(items)

        val store = PresetFeedStore(application, ioDispatcher)
        val viewModel = SubscriptionViewModel(
            application = application,
            repository = repository,
            feedStore = store,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher
        )

        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.setSortOption(SortOption.ANNUAL_COST)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.subscriptions.size)
        assertEquals(3, state.activeCount)
        assertEquals(1, state.overdueCount)
        assertEquals(2, state.upcomingCount7Days)
        assertEquals(1, state.dueTodayOrTomorrowCount)
        assertEquals(1732.8 + 1200.0 + 500.0, state.totalAnnualAmountInBase, 0.1)

        // Active items sorted by annual cost descending, followed by inactive items
        assertEquals(
            listOf("Overdue Active", "Due Tomorrow Active", "Upcoming Active", "Paused Expensive"),
            state.filteredSubscriptions.map { it.name }
        )

        collectJob.cancel()
    }
}
