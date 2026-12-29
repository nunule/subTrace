package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.PresetCatalog
import com.example.data.model.Subscription
import com.example.ui.components.AddEditSubscriptionSheet
import com.example.ui.components.CurrencyDialog
import com.example.ui.components.PresetFeedSubscriptionSheet
import com.example.ui.components.SubscriptionItemCard
import com.example.ui.components.SummaryCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.SubscriptionViewModel
import com.example.util.AppLanguage
import com.example.util.ExcelExporter
import com.example.util.LocalAppResources
import com.example.util.LocalizationManager
import com.example.util.NotificationHelper
import com.example.util.appStrings
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)

        setContent {
            MyApplicationTheme {
                SubscriptionApp()
            }
        }
    }
}

@Composable
fun SubscriptionApp(
    viewModel: SubscriptionViewModel = viewModel()
) {
    val context = LocalContext.current
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val localizedResources = remember(context, appLanguage) {
        LocalizationManager.createLocalizedResources(context, appLanguage)
    }

    CompositionLocalProvider(LocalAppResources provides localizedResources) {
        SubscriptionAppContent(
            viewModel = viewModel,
            currentLanguage = appLanguage
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionAppContent(
    viewModel: SubscriptionViewModel,
    currentLanguage: AppLanguage
) {
    val strings = appStrings()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Capture Activity's safe top inset so ModalBottomSheet never collides with the clock/signal bar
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
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreSubscription(sub)
            }
        }
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var langMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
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
                            onClick = { langMenuExpanded = true },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("language_switch_button")
                        ) {
                            Text(
                                text = if (strings.isChinese()) strings.getString(R.string.lang_chip_zh)
                                else strings.getString(R.string.lang_chip_en),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }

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
                                                contentDescription = strings.getString(R.string.cd_selected),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        langMenuExpanded = false
                                        viewModel.setAppLanguage(lang)
                                        val nextRes = LocalizationManager.createLocalizedResources(context, lang)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                nextRes.getString(
                                                    R.string.snackbar_lang_changed,
                                                    nextRes.languageLabel(lang)
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("language_option_${lang.code}")
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.openAddSheet() },
                        modifier = Modifier.testTag("top_right_add_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = strings.getString(R.string.action_add),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier.testTag("top_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = strings.getString(R.string.cd_more_options),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.getString(R.string.action_export_excel)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    triggerExcelExport()
                                },
                                modifier = Modifier.testTag("export_excel_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text(strings.getString(R.string.action_manage_feeds)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.RssFeed,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    viewModel.openPresetFeedsSheet()
                                },
                                modifier = Modifier.testTag("manage_feeds_menu_item")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "summary_header") {
                SummaryCard(
                    totalAnnualAmount = uiState.totalAnnualAmountInBase,
                    monthlyAverageAmount = uiState.monthlyAverageAmountInBase,
                    baseCurrencyCode = uiState.baseCurrency,
                    activeCount = uiState.activeCount,
                    upcomingCount7Days = uiState.upcomingCount7Days,
                    overdueCount = uiState.overdueCount,
                    categoryBreakdowns = uiState.categoryBreakdowns,
                    onCurrencyClick = { viewModel.openCurrencyDialog() }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item(key = "permission_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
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
                                        style = MaterialTheme.typography.titleSmall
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
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(strings.getString(R.string.action_enable), fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            item(key = "filter_sort_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PresetCatalog.categories.forEach { cat ->
                        val isSelected = uiState.selectedCategory == cat
                        Surface(
                            onClick = { viewModel.setCategoryFilter(cat) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = strings.categoryLabel(cat),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item(key = "list_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (uiState.selectedCategory == "全部") {
                                strings.getString(R.string.list_title_all)
                            } else {
                                strings.categoryLabel(uiState.selectedCategory)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.filteredSubscriptions.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            Surface(
                                onClick = { sortMenuExpanded = true },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sort_menu_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sort,
                                        contentDescription = strings.getString(R.string.cd_sort),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = strings.sortOptionLabel(uiState.sortOption),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(strings.sortOptionLabel(option)) },
                                        onClick = {
                                            viewModel.setSortOption(option)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { triggerExcelExport() },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("export_excel_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = strings.getString(R.string.action_export_excel),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.getString(R.string.action_export_short),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (uiState.filteredSubscriptions.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (uiState.selectedCategory == "全部") {
                                    strings.getString(R.string.empty_all_title)
                                } else {
                                    strings.getString(R.string.empty_category_title)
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
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { viewModel.openAddSheet() },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.getString(R.string.action_add_now))
                            }
                        }
                    }
                }
            } else {
                val filteredList = uiState.filteredSubscriptions
                itemsIndexed(
                    items = filteredList,
                    key = { _, item -> item.id }
                ) { index, subscription ->
                    val displayName = strings.presetDisplayName(subscription.name)
                    SubscriptionItemCard(
                        subscription = subscription,
                        baseCurrencyCode = uiState.baseCurrency,
                        isFirst = index == 0,
                        isLast = index == filteredList.lastIndex,
                        onClick = { viewModel.openEditSheet(subscription) },
                        onRenewClick = {
                            viewModel.markAsRenewed(subscription)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    strings.getString(R.string.snackbar_renewed, displayName)
                                )
                            }
                        },
                        onToggleActiveClick = {
                            val willBeActive = !subscription.isActive
                            viewModel.toggleSubscriptionActive(subscription)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (willBeActive) strings.getString(R.string.snackbar_resumed, displayName)
                                    else strings.getString(R.string.snackbar_paused, displayName)
                                )
                            }
                        },
                        onTestReminderClick = {
                            val sent = viewModel.sendTestReminder(subscription)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (sent) strings.getString(R.string.snackbar_test_sent, displayName)
                                    else strings.getString(R.string.snackbar_test_blocked)
                                )
                            }
                        },
                        onDeleteClick = { deleteWithUndo(subscription) }
                    )
                    if (index < filteredList.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    SubscriptionSheetsAndDialogs(
        viewModel = viewModel,
        baseCurrency = uiState.baseCurrency,
        safeTopInset = safeTopInset,
        snackbarHostState = snackbarHostState,
        onDeleteWithUndo = ::deleteWithUndo
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionSheetsAndDialogs(
    viewModel: SubscriptionViewModel,
    baseCurrency: String,
    safeTopInset: Dp,
    snackbarHostState: SnackbarHostState,
    onDeleteWithUndo: (Subscription) -> Unit
) {
    val strings = appStrings()
    val dialogState by viewModel.dialogState.collectAsStateWithLifecycle()
    val presetFeedState by viewModel.presetFeedState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val feedsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (dialogState.isAddEditSheetOpen) {
        AddEditSubscriptionSheet(
            sheetState = sheetState,
            initialSubscription = dialogState.editingSubscription,
            subscribedFeeds = presetFeedState.subscribedFeeds,
            totalFeedCount = presetFeedState.allFeeds.size,
            newlySubscribedFeedIds = presetFeedState.newlySubscribedIds,
            onManageFeedsClick = { viewModel.openPresetFeedsSheet() },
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
            onDelete = { sub -> onDeleteWithUndo(sub) }
        )
    }

    if (dialogState.isPresetFeedsSheetOpen) {
        PresetFeedSubscriptionSheet(
            sheetState = feedsSheetState,
            feeds = presetFeedState.allFeeds,
            subscribedIds = presetFeedState.subscribedIds,
            newlySubscribedIds = presetFeedState.newlySubscribedIds,
            isFetchingUrl = presetFeedState.isFetchingUrl,
            urlError = presetFeedState.urlError,
            topSafeInset = safeTopInset,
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
            onDismiss = { viewModel.closePresetFeedsSheet() }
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
}
