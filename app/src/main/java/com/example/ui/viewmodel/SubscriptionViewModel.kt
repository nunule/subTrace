package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PresetFeedStore
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetFeed
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.PresetService
import com.example.data.model.Subscription
import com.example.data.repository.SubscriptionRepository
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.ExcelExporter
import com.example.util.LocalizationManager
import com.example.util.LocalizedResources
import com.example.util.NotificationHelper
import com.example.util.RemoteIconCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class CategorySpend(
    val category: String,
    val annualAmount: Double,
    val percentage: Float,
    val colorHex: String
)

enum class SummaryPeriod(val code: String) {
    MONTHLY("monthly"),
    YEARLY("yearly");

    companion object {
        fun fromCode(code: String?): SummaryPeriod {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: YEARLY
        }
    }
}

object CategoryColorPalette {
    private val fixedColors = mapOf(
        "AI效率工具" to "#10A37F",
        "影视流媒体" to "#E50914",
        "音乐音频" to "#1DB954",
        "云存储" to "#007AFF",
        "游戏娱乐" to "#8B5CF6",
        "健身运动" to "#F59E0B",
        "生活日常" to "#14B8A6",
        "安全隐私" to "#3B82F6",
        "其他" to "#64748B"
    )

    fun colorHexFor(category: String): String = fixedColors[category] ?: "#6366F1"
}

enum class SortOption(val label: String) {
    NEXT_DATE("到期时间"),
    ANNUAL_COST("年支出从高到低"),
    NAME("名称排序")
}

data class DialogState(
    val isAddEditSheetOpen: Boolean = false,
    val editingSubscription: Subscription? = null,
    val detailSubscription: Subscription? = null,
    val isCurrencyDialogOpen: Boolean = false,
    val isPresetFeedsSheetOpen: Boolean = false
)

private data class FilterSortState(
    val baseCurrency: String,
    val selectedCategory: String,
    val sortOption: SortOption,
    val searchQuery: String,
    val summaryPeriod: SummaryPeriod
)

data class PresetFeedUiState(
    val allFeeds: List<PresetFeed> = PresetFeedCatalog.builtInFeeds,
    val subscribedIds: Set<String> = PresetFeedCatalog.defaultSubscribedIds,
    val newlySubscribedIds: Set<String> = emptySet(),
    val isFetchingUrl: Boolean = false,
    val urlError: String? = null
) {
    val subscribedFeeds: List<PresetFeed>
        get() = allFeeds.filter { subscribedIds.contains(it.id) }
}

data class SubscriptionUiState(
    val subscriptions: List<Subscription> = emptyList(),
    val filteredSubscriptions: List<Subscription> = emptyList(),
    val activeSubscriptions: List<Subscription> = emptyList(),
    val pausedSubscriptions: List<Subscription> = emptyList(),
    val baseCurrency: String = "CNY",
    val selectedCategory: String = "全部",
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.NEXT_DATE,
    val summaryPeriod: SummaryPeriod = SummaryPeriod.YEARLY,
    val totalAnnualAmountInBase: Double = 0.0,
    val monthlyAverageAmountInBase: Double = 0.0,
    val upcomingCount7Days: Int = 0,
    val overdueCount: Int = 0,
    val dueTodayOrTomorrowCount: Int = 0,
    val categoryBreakdowns: List<CategorySpend> = emptyList(),
    val isAddEditSheetOpen: Boolean = false,
    val editingSubscription: Subscription? = null,
    val detailSubscription: Subscription? = null,
    val isCurrencyDialogOpen: Boolean = false,
    val isPresetFeedsSheetOpen: Boolean = false
)

class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "subtrack_prefs"
        private const val KEY_BASE_CURRENCY = "base_currency"
        private const val KEY_HAS_SEEDED = "has_seeded_initial_data"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SUMMARY_PERIOD = "summary_period"
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val feedStore = PresetFeedStore(application)
    private val repository: SubscriptionRepository
    private val _baseCurrency = MutableStateFlow(
        prefs.getString(KEY_BASE_CURRENCY, "CNY") ?: "CNY"
    )
    private val _appLanguage = MutableStateFlow(
        LocalizationManager.syncLanguageWithSystem(application)
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.code))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _summaryPeriod = MutableStateFlow(
        SummaryPeriod.fromCode(prefs.getString(KEY_SUMMARY_PERIOD, SummaryPeriod.YEARLY.code))
    )

    private val _pendingLanguageSnackbar = MutableStateFlow<AppLanguage?>(null)
    val pendingLanguageSnackbar: StateFlow<AppLanguage?> = _pendingLanguageSnackbar.asStateFlow()

    private val _customFeeds = MutableStateFlow(feedStore.loadCustomFeeds())
    private val _subscribedFeedIds = MutableStateFlow(feedStore.loadSubscribedIds())
    private val _newlySubscribedFeedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _isFetchingUrlFeed = MutableStateFlow(false)
    private val _urlFeedError = MutableStateFlow<String?>(null)

    val presetFeedState: StateFlow<PresetFeedUiState> = combine(
        _customFeeds,
        _subscribedFeedIds,
        _newlySubscribedFeedIds,
        _isFetchingUrlFeed,
        _urlFeedError
    ) { customFeeds, subIds, newIds, isFetching, error ->
        PresetFeedUiState(
            allFeeds = PresetFeedCatalog.builtInFeeds + customFeeds,
            subscribedIds = subIds,
            newlySubscribedIds = newIds,
            isFetchingUrl = isFetching,
            urlError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PresetFeedUiState(
            allFeeds = PresetFeedCatalog.builtInFeeds + feedStore.loadCustomFeeds(),
            subscribedIds = feedStore.loadSubscribedIds()
        )
    )

    private val _selectedCategory = MutableStateFlow("全部")
    private val _searchQuery = MutableStateFlow("")
    private val _sortOption = MutableStateFlow(SortOption.NEXT_DATE)
    private val _dialogState = MutableStateFlow(DialogState())

    private val filterSortFlow = combine(
        _baseCurrency,
        _selectedCategory,
        _sortOption,
        _searchQuery,
        _summaryPeriod
    ) { baseCurr, category, sortOpt, query, period ->
        FilterSortState(baseCurr, category, sortOpt, query, period)
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SubscriptionRepository(database.subscriptionDao())
        seedInitialDataIfNeeded()
    }

    private fun seedInitialDataIfNeeded() {
        viewModelScope.launch {
            val hasSeeded = prefs.getBoolean(KEY_HAS_SEEDED, false)
            if (hasSeeded) return@launch

            if (repository.getCount() == 0) {
                val now = System.currentTimeMillis()
                val cal = Calendar.getInstance()

                fun daysFromNow(days: Int): Long {
                    return cal.apply {
                        timeInMillis = now
                        add(Calendar.DAY_OF_YEAR, days)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }

                val defaultItems = listOf(
                    Subscription(
                        name = "ChatGPT Plus",
                        category = "AI效率工具",
                        iconKey = "ai",
                        amount = 20.0,
                        currency = "USD",
                        billingCycle = BillingCycle.MONTHLY.name,
                        nextBillingDate = daysFromNow(2),
                        reminderDaysBefore = 3,
                        colorHex = "#10A37F",
                        notes = "GPT-4o / Advanced analysis"
                    ),
                    Subscription(
                        name = "iCloud+ 200GB",
                        category = "云存储",
                        iconKey = "cloud",
                        amount = 21.0,
                        currency = "CNY",
                        billingCycle = BillingCycle.MONTHLY.name,
                        nextBillingDate = daysFromNow(5),
                        reminderDaysBefore = 3,
                        colorHex = "#007AFF",
                        notes = "Family photo backup"
                    ),
                    Subscription(
                        name = "Spotify Premium",
                        category = "音乐音频",
                        iconKey = "music",
                        amount = 10.99,
                        currency = "USD",
                        billingCycle = BillingCycle.MONTHLY.name,
                        nextBillingDate = daysFromNow(12),
                        reminderDaysBefore = 3,
                        colorHex = "#1DB954",
                        notes = "Family music plan"
                    ),
                    Subscription(
                        name = "健身房年卡",
                        category = "健身运动",
                        iconKey = "fitness",
                        amount = 1980.0,
                        currency = "CNY",
                        billingCycle = BillingCycle.YEARLY.name,
                        nextBillingDate = daysFromNow(45),
                        reminderDaysBefore = 7,
                        colorHex = "#F59E0B",
                        notes = "Pool & gym annual pass"
                    ),
                    Subscription(
                        name = "Nintendo Switch Online",
                        category = "游戏娱乐",
                        iconKey = "game",
                        amount = 2500.0,
                        currency = "JPY",
                        billingCycle = BillingCycle.YEARLY.name,
                        nextBillingDate = daysFromNow(88),
                        reminderDaysBefore = 7,
                        colorHex = "#E60012",
                        notes = "Online play & classics"
                    )
                )

                val generatedIds = repository.insertAll(defaultItems)
                defaultItems.zip(generatedIds).forEach { (sub, id) ->
                    NotificationHelper.scheduleReminder(getApplication(), sub.copy(id = id))
                }
            }
            prefs.edit().putBoolean(KEY_HAS_SEEDED, true).apply()
        }
    }

    val uiState: StateFlow<SubscriptionUiState> = combine(
        repository.allSubscriptions,
        filterSortFlow,
        _dialogState
    ) { subs: List<Subscription>, fs: FilterSortState, dialogState: DialogState ->
        val baseCurr = fs.baseCurrency
        val category = fs.selectedCategory
        val sortOpt = fs.sortOption
        val query = fs.searchQuery
        val activeSubs = subs.filter { it.isActive }

        var totalAnnual = 0.0
        val categoryTotals = mutableMapOf<String, Double>()

        activeSubs.forEach { sub ->
            val subAnnualInOrig = sub.calculateAnnualCost()
            val subAnnualInBase = CurrencyManager.convert(subAnnualInOrig, sub.currency, baseCurr)
            totalAnnual += subAnnualInBase
            categoryTotals[sub.category] = (categoryTotals[sub.category] ?: 0.0) + subAnnualInBase
        }

        val monthlyAvg = if (totalAnnual > 0) totalAnnual / 12.0 else 0.0

        val breakdowns = categoryTotals.map { (cat, amount) ->
            val pct = if (totalAnnual > 0) (amount / totalAnnual).toFloat() else 0f
            CategorySpend(
                category = cat,
                annualAmount = amount,
                percentage = pct,
                colorHex = CategoryColorPalette.colorHexFor(cat)
            )
        }.sortedByDescending { it.annualAmount }

        var upcomingCount = 0
        var overdueCount = 0
        var dueSoonCount = 0
        activeSubs.forEach { sub ->
            val days = sub.daysUntilBilling()
            when {
                days < 0 -> overdueCount++
                days in 0..7 -> upcomingCount++
            }
            if (days in 0..1) dueSoonCount++
        }

        var filtered = if (category == "全部") {
            subs
        } else {
            subs.filter { it.category == category }
        }

        val trimmedQuery = query.trim()
        if (trimmedQuery.isNotEmpty()) {
            filtered = filtered.filter { sub ->
                sub.name.contains(trimmedQuery, ignoreCase = true) ||
                    sub.category.contains(trimmedQuery, ignoreCase = true) ||
                    sub.notes.contains(trimmedQuery, ignoreCase = true)
            }
        }

        filtered = when (sortOpt) {
            SortOption.NEXT_DATE -> filtered.sortedWith(
                compareByDescending<Subscription> { it.isActive }.thenBy { it.nextBillingDate }
            )
            SortOption.ANNUAL_COST -> filtered.sortedWith(
                compareByDescending<Subscription> { it.isActive }.thenByDescending {
                    CurrencyManager.convert(it.calculateAnnualCost(), it.currency, baseCurr)
                }
            )
            SortOption.NAME -> filtered.sortedWith(
                compareByDescending<Subscription> { it.isActive }.thenBy { it.name.lowercase() }
            )
        }

        val (filteredActive, filteredPaused) = filtered.partition { it.isActive }
        val refreshedDetail = dialogState.detailSubscription?.let { current ->
            subs.firstOrNull { it.id == current.id }
        }

        SubscriptionUiState(
            subscriptions = subs,
            filteredSubscriptions = filtered,
            activeSubscriptions = filteredActive,
            pausedSubscriptions = filteredPaused,
            baseCurrency = baseCurr,
            selectedCategory = category,
            searchQuery = query,
            sortOption = sortOpt,
            summaryPeriod = fs.summaryPeriod,
            totalAnnualAmountInBase = totalAnnual,
            monthlyAverageAmountInBase = monthlyAvg,
            upcomingCount7Days = upcomingCount,
            overdueCount = overdueCount,
            dueTodayOrTomorrowCount = dueSoonCount,
            categoryBreakdowns = breakdowns,
            isAddEditSheetOpen = dialogState.isAddEditSheetOpen,
            editingSubscription = dialogState.editingSubscription,
            detailSubscription = refreshedDetail,
            isCurrencyDialogOpen = dialogState.isCurrencyDialogOpen,
            isPresetFeedsSheetOpen = dialogState.isPresetFeedsSheetOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SubscriptionUiState(
            baseCurrency = _baseCurrency.value,
            summaryPeriod = _summaryPeriod.value
        )
    )

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        _pendingLanguageSnackbar.value = language
        LocalizationManager.saveLanguage(getApplication(), language)
        NotificationHelper.createNotificationChannel(getApplication(), language)
        LocalizationManager.applyApplicationLocale(language)
    }

    fun consumePendingLanguageSnackbar() {
        _pendingLanguageSnackbar.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun setSummaryPeriod(period: SummaryPeriod) {
        _summaryPeriod.value = period
        prefs.edit().putString(KEY_SUMMARY_PERIOD, period.code).apply()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openDetailSheet(subscription: Subscription) {
        _dialogState.value = _dialogState.value.copy(detailSubscription = subscription)
    }

    fun closeDetailSheet() {
        _dialogState.value = _dialogState.value.copy(detailSubscription = null)
    }

    fun openAddSheet() {
        _dialogState.value = _dialogState.value.copy(
            isAddEditSheetOpen = true,
            editingSubscription = null,
            detailSubscription = null
        )
    }

    fun openEditSheet(subscription: Subscription) {
        _dialogState.value = _dialogState.value.copy(
            isAddEditSheetOpen = true,
            editingSubscription = subscription,
            detailSubscription = null
        )
    }

    fun closeSheet() {
        _dialogState.value = _dialogState.value.copy(
            isAddEditSheetOpen = false,
            editingSubscription = null
        )
    }

    fun openCurrencyDialog() {
        _dialogState.value = _dialogState.value.copy(isCurrencyDialogOpen = true)
    }

    fun closeCurrencyDialog() {
        _dialogState.value = _dialogState.value.copy(isCurrencyDialogOpen = false)
    }

    fun openPresetFeedsSheet() {
        _urlFeedError.value = null
        _dialogState.value = _dialogState.value.copy(
            isAddEditSheetOpen = false,
            isPresetFeedsSheetOpen = true
        )
    }

    fun closePresetFeedsSheet() {
        _dialogState.value = _dialogState.value.copy(isPresetFeedsSheetOpen = false)
    }

    fun toggleFeedSubscription(feedId: String, subscribe: Boolean) {
        val current = _subscribedFeedIds.value.toMutableSet()
        if (subscribe) {
            current.add(feedId)
            _newlySubscribedFeedIds.value = _newlySubscribedFeedIds.value + feedId
        } else {
            current.remove(feedId)
            _newlySubscribedFeedIds.value = _newlySubscribedFeedIds.value - feedId
        }
        _subscribedFeedIds.value = current
        feedStore.saveSubscribedIds(current)
    }

    fun addCustomPreset(preset: PresetService) {
        val currentCustom = _customFeeds.value.toMutableList()
        val existingIdx = currentCustom.indexOfFirst { it.id == PresetFeedCatalog.FEED_CUSTOM_LOCAL }
        if (existingIdx >= 0) {
            val existing = currentCustom[existingIdx]
            currentCustom[existingIdx] = existing.copy(
                items = listOf(preset) + existing.items,
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            currentCustom.add(
                0,
                PresetFeed(
                    id = PresetFeedCatalog.FEED_CUSTOM_LOCAL,
                    iconKey = "card",
                    accentColorHex = preset.colorHex,
                    items = listOf(preset),
                    isBuiltIn = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        _customFeeds.value = currentCustom
        feedStore.saveCustomFeeds(currentCustom)
        RemoteIconCache.prefetchIcons(getApplication(), listOf(preset.iconUrl))
        toggleFeedSubscription(PresetFeedCatalog.FEED_CUSTOM_LOCAL, true)
    }

    fun clearUrlFeedError() {
        _urlFeedError.value = null
    }

    fun subscribeFeedFromUrl(url: String, onSuccess: (PresetFeed) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isFetchingUrlFeed.value = true
            _urlFeedError.value = null
            val result = feedStore.fetchFeedFromUrl(url)
            _isFetchingUrlFeed.value = false
            result.onSuccess { feed ->
                val updated = _customFeeds.value.filterNot { it.feedUrl == feed.feedUrl } + feed
                _customFeeds.value = updated
                feedStore.saveCustomFeeds(updated)
                RemoteIconCache.prefetchIcons(
                    getApplication(),
                    listOf(feed.iconUrl) + feed.items.map { it.iconUrl }
                )
                toggleFeedSubscription(feed.id, true)
                onSuccess(feed)
            }.onFailure { err ->
                val msg = err.message ?: "Network error"
                _urlFeedError.value = msg
                onError(msg)
            }
        }
    }

    fun refreshUrlFeed(feed: PresetFeed, onSuccess: (PresetFeed) -> Unit, onError: (String) -> Unit) {
        val url = feed.feedUrl ?: return
        viewModelScope.launch {
            _isFetchingUrlFeed.value = true
            val result = feedStore.fetchFeedFromUrl(url, existingId = feed.id)
            _isFetchingUrlFeed.value = false
            result.onSuccess { refreshed ->
                val updated = _customFeeds.value.map { if (it.id == feed.id) refreshed else it }
                _customFeeds.value = updated
                feedStore.saveCustomFeeds(updated)
                RemoteIconCache.prefetchIcons(
                    getApplication(),
                    listOf(refreshed.iconUrl) + refreshed.items.map { it.iconUrl }
                )
                _newlySubscribedFeedIds.value = _newlySubscribedFeedIds.value + refreshed.id
                onSuccess(refreshed)
            }.onFailure { err ->
                onError(err.message ?: "Network error")
            }
        }
    }

    fun deleteCustomFeed(feed: PresetFeed) {
        val updated = _customFeeds.value.filterNot { it.id == feed.id }
        _customFeeds.value = updated
        feedStore.saveCustomFeeds(updated)
        toggleFeedSubscription(feed.id, false)
    }

    fun exportSubscriptionsToExcel(
        uri: Uri,
        resources: LocalizedResources,
        onComplete: (Result<Int>) -> Unit
    ) {
        val currentSubs = uiState.value.subscriptions
        val baseCurrency = _baseCurrency.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcelExporter.exportToUri(
                    context = getApplication(),
                    uri = uri,
                    subscriptions = currentSubs,
                    baseCurrency = baseCurrency,
                    resources = resources
                )
            }
            onComplete(result)
        }
    }

    fun setBaseCurrency(currencyCode: String) {
        val validCode = CurrencyManager.getCurrency(currencyCode).code
        _baseCurrency.value = validCode
        prefs.edit().putString(KEY_BASE_CURRENCY, validCode).apply()
    }

    fun setCategoryFilter(category: String) {
        _selectedCategory.value = category
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun saveSubscription(subscription: Subscription) {
        viewModelScope.launch {
            val cleaned = subscription.copy(
                name = subscription.name.trim(),
                notes = subscription.notes.trim()
            )
            val id = if (cleaned.id == 0L) {
                repository.insertSubscription(cleaned)
            } else {
                repository.updateSubscription(cleaned)
                cleaned.id
            }
            val savedSub = cleaned.copy(id = id)
            RemoteIconCache.prefetchIcons(getApplication(), listOf(savedSub.iconUrl))
            NotificationHelper.scheduleReminder(getApplication(), savedSub)
            closeSheet()
        }
    }

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch {
            repository.deleteSubscription(subscription)
            NotificationHelper.cancelReminder(getApplication(), subscription.id)
            if (_dialogState.value.editingSubscription?.id == subscription.id) {
                closeSheet()
            }
            if (_dialogState.value.detailSubscription?.id == subscription.id) {
                closeDetailSheet()
            }
        }
    }

    fun restoreSubscription(subscription: Subscription) {
        viewModelScope.launch {
            val id = repository.insertSubscription(subscription)
            NotificationHelper.scheduleReminder(getApplication(), subscription.copy(id = id))
        }
    }

    fun markAsRenewed(subscription: Subscription) {
        viewModelScope.launch {
            val nextDate = subscription.calculateNextCycleDate()
            val updated = subscription.copy(nextBillingDate = nextDate)
            repository.updateSubscription(updated)
            NotificationHelper.scheduleReminder(getApplication(), updated)
        }
    }

    fun toggleSubscriptionActive(subscription: Subscription) {
        viewModelScope.launch {
            val updated = subscription.copy(isActive = !subscription.isActive)
            repository.updateSubscription(updated)
            if (updated.isActive) {
                NotificationHelper.scheduleReminder(getApplication(), updated)
            } else {
                NotificationHelper.cancelReminder(getApplication(), updated.id)
            }
        }
    }

    fun sendTestReminder(subscription: Subscription): Boolean {
        val (title, content) = NotificationHelper.buildReminderContent(
            context = getApplication(),
            name = subscription.name,
            amount = subscription.amount,
            currency = subscription.currency,
            daysLeft = subscription.daysUntilBilling(),
            language = _appLanguage.value
        )
        return NotificationHelper.showNotification(
            context = getApplication(),
            notificationId = NotificationHelper.notificationIdFor(subscription.id, 2000),
            title = title,
            content = content
        )
    }
}
