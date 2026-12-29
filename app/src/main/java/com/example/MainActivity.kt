package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetCatalog
import com.example.data.model.Subscription
import com.example.ui.components.AccessibleSelectableChip
import com.example.ui.components.AccessibleSelectableRow
import com.example.ui.components.AddEditSubscriptionSheet
import com.example.ui.components.CurrencyDialog
import com.example.ui.components.PresetFeedsContent
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubscriptionDetailSheet
import com.example.ui.components.SubscriptionItemCard
import com.example.ui.components.SummaryCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CategorySpend
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.SubscriptionUiState
import com.example.ui.viewmodel.SubscriptionViewModel
import com.example.ui.viewmodel.SummaryPeriod
import com.example.util.AppLanguage
import com.example.util.ExcelExporter
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import com.example.util.NotificationHelper
import com.example.util.appStrings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private object Routes {
    const val SUBSCRIPTIONS = "subscriptions"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val PRESET_FEEDS = "preset_feeds"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)

        setContent {
            SubscriptionApp()
        }
    }
}

@Composable
fun SubscriptionApp(
    viewModel: SubscriptionViewModel = viewModel()
) {
    val context = LocalContext.current
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val localizedResources = remember(context, appLanguage) {
        LocalizationManager.createLocalizedResources(context, appLanguage)
    }

    MyApplicationTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(LocalAppResources provides localizedResources) {
            SubscriptionAppContent(
                viewModel = viewModel,
                currentLanguage = appLanguage,
                currentThemeMode = themeMode
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionAppContent(
    viewModel: SubscriptionViewModel,
    currentLanguage: AppLanguage,
    currentThemeMode: ThemeMode
) {
    val strings = appStrings()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingLanguageSnackbar by viewModel.pendingLanguageSnackbar.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.SUBSCRIPTIONS

    val safeTopInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted && NotificationHelper.hasNotificationPermission(context)
        scope.launch {
            if (hasNotificationPermission) {
                snackbarHostState.showSnackbar(strings.getString(R.string.snackbar_perm_granted))
            } else {
                snackbarHostState.showSnackbar(strings.getString(R.string.snackbar_perm_denied))
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(pendingLanguageSnackbar) {
        val lang = pendingLanguageSnackbar ?: return@LaunchedEffect
        viewModel.consumePendingLanguageSnackbar()
        val nextRes = LocalizationManager.createLocalizedResources(context, lang)
        snackbarHostState.showSnackbar(
            nextRes.getString(
                R.string.snackbar_lang_changed,
                nextRes.languageLabel(lang)
            )
        )
    }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExcelExporter.MIME_TYPE_XLSX)
    ) { uri ->
        if (uri != null) {
            viewModel.exportSubscriptionsToExcel(uri, strings) { result ->
                scope.launch {
                    result.onSuccess { count ->
                        snackbarHostState.showSnackbar(
                            strings.getString(R.string.snackbar_export_success, count)
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            strings.getString(
                                R.string.snackbar_export_failed,
                                err.message ?: "Error"
                            )
                        )
                    }
                }
            }
        }
    }

    fun triggerExcelExport() {
        if (uiState.subscriptions.isEmpty()) {
            scope.launch {
                snackbarHostState.showSnackbar(strings.getString(R.string.snackbar_export_empty))
            }
            return
        }
        excelExportLauncher.launch(ExcelExporter.suggestFileName())
    }

    fun deleteWithUndo(sub: Subscription) {
        val displayName = strings.presetDisplayName(sub.name)
        viewModel.deleteSubscription(sub)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = strings.getString(R.string.snackbar_deleted, displayName),
                actionLabel = strings.getString(R.string.action_undo),
                withDismissAction = true,
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreSubscription(sub)
            }
        }
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var pendingDeleteSubscription by remember { mutableStateOf<Subscription?>(null) }

    val navTabs = remember {
        listOf(
            BottomNavTab(
                route = Routes.SUBSCRIPTIONS,
                labelRes = R.string.nav_subscriptions,
                icon = Icons.Default.CreditCard,
                testTag = "nav_tab_subscriptions"
            ),
            BottomNavTab(
                route = Routes.ANALYTICS,
                labelRes = R.string.nav_analytics,
                icon = Icons.Default.BarChart,
                testTag = "nav_tab_analytics"
            ),
            BottomNavTab(
                route = Routes.SETTINGS,
                labelRes = R.string.nav_settings,
                icon = Icons.Default.Settings,
                testTag = "nav_tab_settings"
            )
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            when (currentRoute) {
                Routes.SUBSCRIPTIONS -> {
                    TopAppBar(
                        title = {
                            SectionHeading(
                                text = strings.getString(R.string.app_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            Box {
                                Surface(
                                    onClick = { sortMenuExpanded = true },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("sort_menu_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = strings.getString(R.string.cd_sort),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.sortOptionLabel(uiState.sortOption),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        val isSelected = uiState.sortOption == option
                                        DropdownMenuItem(
                                            text = { Text(strings.sortOptionLabel(option)) },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                viewModel.setSortOption(option)
                                                sortMenuExpanded = false
                                            },
                                            modifier = Modifier.semantics { selected = isSelected }
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }

                Routes.ANALYTICS -> {
                    TopAppBar(
                        title = {
                            SectionHeading(
                                text = strings.getString(R.string.analytics_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }

                Routes.SETTINGS -> {
                    TopAppBar(
                        title = {
                            SectionHeading(
                                text = strings.getString(R.string.settings_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }

                Routes.PRESET_FEEDS -> {
                    TopAppBar(
                        title = {
                            SectionHeading(
                                text = strings.getString(R.string.feeds_sheet_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("preset_feeds_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.getString(R.string.cd_back)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            }
        },
        bottomBar = {
            if (currentRoute != Routes.PRESET_FEEDS) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    navTabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    text = strings.getString(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Routes.SUBSCRIPTIONS) {
                FloatingActionButton(
                    onClick = { viewModel.openAddSheet() },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_subscription_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.getString(R.string.action_add)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SUBSCRIPTIONS,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Routes.SUBSCRIPTIONS) {
                SubscriptionsTabContent(
                    uiState = uiState,
                    hasNotificationPermission = hasNotificationPermission,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onPeriodChange = viewModel::setSummaryPeriod,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onCategorySelect = viewModel::setCategoryFilter,
                    onAddClick = viewModel::openAddSheet,
                    onCardClick = viewModel::openDetailSheet,
                    onEditClick = viewModel::openEditSheet,
                    onRenewClick = { sub ->
                        val displayName = strings.presetDisplayName(sub.name)
                        viewModel.markAsRenewed(sub)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                strings.getString(R.string.snackbar_renewed, displayName)
                            )
                        }
                    },
                    onToggleActiveClick = { sub ->
                        val displayName = strings.presetDisplayName(sub.name)
                        val willBeActive = !sub.isActive
                        viewModel.toggleSubscriptionActive(sub)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (willBeActive) strings.getString(R.string.snackbar_resumed, displayName)
                                else strings.getString(R.string.snackbar_paused, displayName)
                            )
                        }
                    },
                    onTestReminderClick = { sub ->
                        val displayName = strings.presetDisplayName(sub.name)
                        val sent = viewModel.sendTestReminder(sub)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (sent) strings.getString(R.string.snackbar_test_sent, displayName)
                                else strings.getString(R.string.snackbar_test_blocked)
                            )
                        }
                    },
                    onRequestDelete = { sub -> pendingDeleteSubscription = sub }
                )
            }

            composable(Routes.ANALYTICS) {
                AnalyticsTabContent(
                    uiState = uiState,
                    onPeriodChange = viewModel::setSummaryPeriod
                )
            }

            composable(Routes.SETTINGS) {
                val presetFeedState by viewModel.presetFeedState.collectAsStateWithLifecycle()
                SettingsTabContent(
                    baseCurrency = uiState.baseCurrency,
                    currentLanguage = currentLanguage,
                    currentThemeMode = currentThemeMode,
                    hasNotificationPermission = hasNotificationPermission,
                    subscribedFeedCount = presetFeedState.subscribedIds.size,
                    totalFeedCount = presetFeedState.allFeeds.size,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onCurrencyClick = viewModel::openCurrencyDialog,
                    onSelectLanguage = viewModel::setAppLanguage,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onManageFeedsClick = { navController.navigate(Routes.PRESET_FEEDS) },
                    onExportExcelClick = { triggerExcelExport() }
                )
            }

            composable(Routes.PRESET_FEEDS) {
                val presetFeedState by viewModel.presetFeedState.collectAsStateWithLifecycle()
                PresetFeedsContent(
                    feeds = presetFeedState.allFeeds,
                    subscribedIds = presetFeedState.subscribedIds,
                    newlySubscribedIds = presetFeedState.newlySubscribedIds,
                    isFetchingUrl = presetFeedState.isFetchingUrl,
                    urlError = presetFeedState.urlError,
                    showSheetHeader = false,
                    onToggleFeed = { feed, checked ->
                        viewModel.toggleFeedSubscription(feed.id, checked)
                        val title = strings.feedTitle(feed)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (checked) strings.getString(
                                    R.string.snackbar_feed_subscribed,
                                    title,
                                    feed.items.size
                                )
                                else strings.getString(R.string.snackbar_feed_unsubscribed, title)
                            )
                        }
                    },
                    onAddCustomPreset = { preset ->
                        viewModel.addCustomPreset(preset)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                strings.getString(R.string.snackbar_custom_preset_added, preset.name)
                            )
                        }
                    },
                    onSubscribeUrl = { url ->
                        viewModel.subscribeFeedFromUrl(
                            url = url,
                            onSuccess = { feed ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        strings.getString(
                                            R.string.snackbar_feed_subscribed,
                                            strings.feedTitle(feed),
                                            feed.items.size
                                        )
                                    )
                                }
                            },
                            onError = { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        strings.getString(R.string.feeds_url_error_generic, err)
                                    )
                                }
                            }
                        )
                    },
                    onRefreshUrlFeed = { feed ->
                        viewModel.refreshUrlFeed(
                            feed = feed,
                            onSuccess = { refreshed ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        strings.getString(
                                            R.string.snackbar_feed_refreshed,
                                            strings.feedTitle(refreshed),
                                            refreshed.items.size
                                        )
                                    )
                                }
                            },
                            onError = { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        strings.getString(R.string.feeds_url_error_generic, err)
                                    )
                                }
                            }
                        )
                    },
                    onDeleteCustomFeed = { feed ->
                        val title = strings.feedTitle(feed)
                        viewModel.deleteCustomFeed(feed)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                strings.getString(R.string.snackbar_feed_deleted, title)
                            )
                        }
                    },
                    onClearUrlError = { viewModel.clearUrlFeedError() },
                    modifier = Modifier.testTag("preset_feeds_screen")
                )
            }
        }
    }

    SubscriptionSheetsAndDialogs(
        viewModel = viewModel,
        subscriptions = uiState.subscriptions,
        baseCurrency = uiState.baseCurrency,
        safeTopInset = safeTopInset,
        snackbarHostState = snackbarHostState,
        pendingDeleteSubscription = pendingDeleteSubscription,
        onRequestDelete = { sub -> pendingDeleteSubscription = sub },
        onClearPendingDelete = { pendingDeleteSubscription = null },
        onNavigateToPresetFeeds = { navController.navigate(Routes.PRESET_FEEDS) },
        onDeleteWithUndo = ::deleteWithUndo
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionSheetsAndDialogs(
    viewModel: SubscriptionViewModel,
    subscriptions: List<Subscription>,
    baseCurrency: String,
    safeTopInset: Dp,
    snackbarHostState: SnackbarHostState,
    pendingDeleteSubscription: Subscription?,
    onRequestDelete: (Subscription) -> Unit,
    onClearPendingDelete: () -> Unit,
    onNavigateToPresetFeeds: () -> Unit,
    onDeleteWithUndo: (Subscription) -> Unit
) {
    val strings = appStrings()
    val dialogState by viewModel.dialogState.collectAsStateWithLifecycle()
    val presetFeedState by viewModel.presetFeedState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val addEditSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val detailSub = dialogState.detailSubscription?.let { current ->
        subscriptions.firstOrNull { it.id == current.id }
    }
    if (detailSub != null && !dialogState.isAddEditSheetOpen) {
        SubscriptionDetailSheet(
            sheetState = detailSheetState,
            subscription = detailSub,
            baseCurrencyCode = baseCurrency,
            topSafeInset = safeTopInset,
            onDismiss = { viewModel.closeDetailSheet() },
            onEditClick = { viewModel.openEditSheet(detailSub) },
            onRenewClick = {
                val displayName = strings.presetDisplayName(detailSub.name)
                viewModel.markAsRenewed(detailSub)
                viewModel.closeDetailSheet()
                scope.launch {
                    snackbarHostState.showSnackbar(
                        strings.getString(R.string.snackbar_renewed, displayName)
                    )
                }
            },
            onToggleActiveClick = {
                val displayName = strings.presetDisplayName(detailSub.name)
                val willBeActive = !detailSub.isActive
                viewModel.toggleSubscriptionActive(detailSub)
                viewModel.closeDetailSheet()
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (willBeActive) strings.getString(R.string.snackbar_resumed, displayName)
                        else strings.getString(R.string.snackbar_paused, displayName)
                    )
                }
            },
            onDeleteClick = {
                viewModel.closeDetailSheet()
                onRequestDelete(detailSub)
            }
        )
    }

    if (dialogState.isAddEditSheetOpen) {
        AddEditSubscriptionSheet(
            sheetState = addEditSheetState,
            initialSubscription = dialogState.editingSubscription,
            subscribedFeeds = presetFeedState.subscribedFeeds,
            totalFeedCount = presetFeedState.allFeeds.size,
            newlySubscribedFeedIds = presetFeedState.newlySubscribedIds,
            onManageFeedsClick = {
                viewModel.closeSheet()
                onNavigateToPresetFeeds()
            },
            topSafeInset = safeTopInset,
            onDismiss = { viewModel.closeSheet() },
            onSave = { sub ->
                val wasEditing = dialogState.editingSubscription != null
                val displayName = strings.presetDisplayName(sub.name)
                viewModel.saveSubscription(sub)
                val msg = when {
                    wasEditing -> strings.getString(R.string.snackbar_updated, displayName)
                    sub.enableReminder && sub.isActive ->
                        strings.getString(R.string.snackbar_added_with_reminder, displayName)
                    else -> strings.getString(R.string.snackbar_added, displayName)
                }
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            },
            onDelete = { sub ->
                viewModel.closeSheet()
                onRequestDelete(sub)
            }
        )
    }

    if (dialogState.isCurrencyDialogOpen) {
        CurrencyDialog(
            currentBaseCurrency = baseCurrency,
            onSelectCurrency = { selected ->
                viewModel.setBaseCurrency(selected)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        strings.getString(R.string.snackbar_currency_changed, selected)
                    )
                }
            },
            onDismiss = { viewModel.closeCurrencyDialog() }
        )
    }

    val deleteTarget = pendingDeleteSubscription
    if (deleteTarget != null) {
        val targetName = strings.presetDisplayName(deleteTarget.name)
        AlertDialog(
            onDismissRequest = onClearPendingDelete,
            title = {
                SectionHeading(
                    text = strings.getString(R.string.delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = strings.getString(R.string.delete_confirm_message, targetName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearPendingDelete()
                        onDeleteWithUndo(deleteTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = CircleShape,
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(strings.getString(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onClearPendingDelete,
                    modifier = Modifier.testTag("cancel_delete_button")
                ) {
                    Text(strings.getString(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SubscriptionsTabContent(
    uiState: SubscriptionUiState,
    hasNotificationPermission: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onPeriodChange: (SummaryPeriod) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCategorySelect: (String) -> Unit,
    onAddClick: () -> Unit,
    onCardClick: (Subscription) -> Unit,
    onEditClick: (Subscription) -> Unit,
    onRenewClick: (Subscription) -> Unit,
    onToggleActiveClick: (Subscription) -> Unit,
    onTestReminderClick: (Subscription) -> Unit,
    onRequestDelete: (Subscription) -> Unit
) {
    val strings = appStrings()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "search_bar") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = strings.getString(R.string.search_subscriptions_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.getString(R.string.cd_clear_search)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_subscriptions_input")
            )
        }

        item(key = "summary_header") {
            SummaryCard(
                totalAnnualAmount = uiState.totalAnnualAmountInBase,
                monthlyAverageAmount = uiState.monthlyAverageAmountInBase,
                baseCurrencyCode = uiState.baseCurrency,
                activeCount = uiState.activeCount,
                upcomingCount7Days = uiState.upcomingCount7Days,
                overdueCount = uiState.overdueCount,
                categoryBreakdowns = uiState.categoryBreakdowns,
                selectedPeriod = uiState.summaryPeriod,
                onPeriodChange = onPeriodChange,
                showCategoryBreakdown = false
            )
        }

        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item(key = "permission_banner") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.getString(R.string.perm_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.getString(R.string.perm_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestNotificationPermission,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = strings.getString(R.string.action_enable),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        item(key = "filter_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetCatalog.categories.forEach { cat ->
                    AccessibleSelectableChip(
                        label = strings.categoryLabel(cat),
                        selected = uiState.selectedCategory == cat,
                        onClick = { onCategorySelect(cat) }
                    )
                }
            }
        }

        if (uiState.filteredSubscriptions.isEmpty()) {
            item(key = "empty_state") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SectionHeading(
                            text = when {
                                uiState.searchQuery.isNotBlank() -> strings.getString(R.string.empty_search_title)
                                uiState.selectedCategory == "全部" -> strings.getString(R.string.empty_all_title)
                                else -> strings.getString(R.string.empty_category_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.getString(R.string.empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onAddClick,
                            shape = CircleShape
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.getString(R.string.action_add_now))
                        }
                    }
                }
            }
        } else {
            if (uiState.activeSubscriptions.isNotEmpty()) {
                item(key = "active_section_header") {
                    SectionCountHeader(
                        title = if (uiState.pausedSubscriptions.isNotEmpty()) {
                            strings.getString(R.string.section_active)
                        } else if (uiState.selectedCategory == "全部") {
                            strings.getString(R.string.list_title_all)
                        } else {
                            strings.categoryLabel(uiState.selectedCategory)
                        },
                        count = uiState.activeSubscriptions.size
                    )
                }

                items(
                    items = uiState.activeSubscriptions,
                    key = { it.id }
                ) { subscription ->
                    SubscriptionItemCard(
                        subscription = subscription,
                        baseCurrencyCode = uiState.baseCurrency,
                        onClick = { onCardClick(subscription) },
                        onEditClick = { onEditClick(subscription) },
                        onRenewClick = { onRenewClick(subscription) },
                        onToggleActiveClick = { onToggleActiveClick(subscription) },
                        onTestReminderClick = { onTestReminderClick(subscription) },
                        onDeleteClick = { onRequestDelete(subscription) }
                    )
                }
            }

            if (uiState.pausedSubscriptions.isNotEmpty()) {
                item(key = "paused_section_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionCountHeader(
                        title = strings.getString(R.string.section_paused),
                        count = uiState.pausedSubscriptions.size
                    )
                }

                items(
                    items = uiState.pausedSubscriptions,
                    key = { it.id }
                ) { subscription ->
                    SubscriptionItemCard(
                        subscription = subscription,
                        baseCurrencyCode = uiState.baseCurrency,
                        onClick = { onCardClick(subscription) },
                        onEditClick = { onEditClick(subscription) },
                        onRenewClick = { onRenewClick(subscription) },
                        onToggleActiveClick = { onToggleActiveClick(subscription) },
                        onTestReminderClick = { onTestReminderClick(subscription) },
                        onDeleteClick = { onRequestDelete(subscription) }
                    )
                }
            }
        }

        item(key = "fab_bottom_clearance") {
            Spacer(modifier = Modifier.height(88.dp))
        }
    }
}

@Composable
private fun SectionCountHeader(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionHeading(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnalyticsTabContent(
    uiState: SubscriptionUiState,
    onPeriodChange: (SummaryPeriod) -> Unit
) {
    val strings = appStrings()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "analytics_summary_card") {
            SummaryCard(
                totalAnnualAmount = uiState.totalAnnualAmountInBase,
                monthlyAverageAmount = uiState.monthlyAverageAmountInBase,
                baseCurrencyCode = uiState.baseCurrency,
                activeCount = uiState.activeCount,
                upcomingCount7Days = uiState.upcomingCount7Days,
                overdueCount = uiState.overdueCount,
                categoryBreakdowns = uiState.categoryBreakdowns,
                selectedPeriod = uiState.summaryPeriod,
                onPeriodChange = onPeriodChange,
                showCategoryBreakdown = true
            )
        }

        item(key = "analytics_breakdown_heading") {
            SectionHeading(
                text = strings.getString(R.string.analytics_breakdown_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        if (uiState.categoryBreakdowns.isEmpty()) {
            item(key = "analytics_empty") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.getString(R.string.analytics_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(
                items = uiState.categoryBreakdowns,
                key = { it.category }
            ) { item ->
                AnalyticsCategoryRow(
                    item = item,
                    baseCurrencyCode = uiState.baseCurrency
                )
            }
        }

        item(key = "analytics_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AnalyticsCategoryRow(
    item: CategorySpend,
    baseCurrencyCode: String
) {
    val strings = appStrings()
    val fallback = MaterialTheme.colorScheme.primary
    val dotColor = remember(item.colorHex, fallback) {
        runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }
            .getOrDefault(fallback)
    }
    val monthlyAmount = item.annualAmount / 12.0

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.categoryLabel(item.category),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(item.percentage * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyManager.formatAmount(item.annualAmount, baseCurrencyCode),
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${CurrencyManager.formatAmount(monthlyAmount, baseCurrencyCode)}${strings.getString(R.string.summary_per_month)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsTabContent(
    baseCurrency: String,
    currentLanguage: AppLanguage,
    currentThemeMode: ThemeMode,
    hasNotificationPermission: Boolean,
    subscribedFeedCount: Int,
    totalFeedCount: Int,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onCurrencyClick: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onManageFeedsClick: () -> Unit,
    onExportExcelClick: () -> Unit
) {
    val strings = appStrings()
    var langMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_appearance") {
            SectionHeading(
                text = strings.getString(R.string.settings_appearance),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.selectableGroup()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        val isSelected = currentThemeMode == mode
                        AccessibleSelectableRow(
                            selected = isSelected,
                            onClick = { onSelectThemeMode(mode) },
                            modifier = Modifier.testTag("theme_option_${mode.code}")
                        ) {
                            Text(
                                text = strings.themeModeLabel(mode),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (index < ThemeMode.entries.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "settings_general") {
            SectionHeading(
                text = strings.getString(R.string.settings_general),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsActionRow(
                        icon = Icons.Default.CurrencyExchange,
                        title = strings.getString(R.string.settings_currency),
                        subtitle = "$baseCurrency (${CurrencyManager.getSymbol(baseCurrency)})",
                        onClick = onCurrencyClick,
                        modifier = Modifier.testTag("currency_switch_button")
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    Box {
                        SettingsActionRow(
                            icon = Icons.Default.Language,
                            title = strings.getString(R.string.settings_language),
                            subtitle = strings.languageLabel(currentLanguage),
                            onClick = { langMenuExpanded = true },
                            modifier = Modifier.testTag("language_switch_button")
                        )
                        DropdownMenu(
                            expanded = langMenuExpanded,
                            onDismissRequest = { langMenuExpanded = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val isSelected = lang == currentLanguage
                                DropdownMenuItem(
                                    text = { Text(strings.languageLabel(lang)) },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        langMenuExpanded = false
                                        onSelectLanguage(lang)
                                    },
                                    modifier = Modifier
                                        .semantics { selected = isSelected }
                                        .testTag("language_option_${lang.code}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Default.Notifications,
                        title = strings.getString(R.string.settings_notifications),
                        subtitle = if (hasNotificationPermission) {
                            strings.getString(R.string.settings_notifications_enabled)
                        } else {
                            strings.getString(R.string.settings_notifications_disabled)
                        },
                        onClick = onRequestNotificationPermission
                    )
                }
            }
        }

        item(key = "settings_data") {
            SectionHeading(
                text = strings.getString(R.string.settings_data),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsActionRow(
                        icon = Icons.Default.RssFeed,
                        title = strings.getString(R.string.settings_preset_feeds),
                        subtitle = strings.getString(
                            R.string.feeds_manage_button,
                            subscribedFeedCount,
                            totalFeedCount
                        ),
                        onClick = onManageFeedsClick,
                        modifier = Modifier.testTag("settings_preset_feeds_button")
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Default.Download,
                        title = strings.getString(R.string.settings_export_excel),
                        subtitle = null,
                        onClick = onExportExcelClick,
                        modifier = Modifier.testTag("settings_export_excel_button")
                    )
                }
            }
        }

        item(key = "settings_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
