package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PresetFeedStore
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeed
import com.example.data.model.PresetFeedCatalog
import com.example.data.model.Subscription
import com.example.util.appStrings
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditSubscriptionSheet(
    sheetState: SheetState,
    initialSubscription: Subscription?,
    subscribedFeeds: List<PresetFeed> = PresetFeedCatalog.builtInFeeds.filter {
        PresetFeedCatalog.defaultSubscribedIds.contains(it.id)
    },
    totalFeedCount: Int = PresetFeedCatalog.builtInFeeds.size,
    newlySubscribedFeedIds: Set<String> = emptySet(),
    onManageFeedsClick: () -> Unit = {},
    topSafeInset: Dp = 0.dp,
    onDismiss: () -> Unit,
    onSave: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit
) {
    val strings = appStrings()
    val isEditing = initialSubscription != null
    val largeFont = isLargeFontScale()

    var name by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.name ?: "")
    }
    var category by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.category ?: "AI效率工具")
    }
    var iconKey by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.iconKey ?: "ai")
    }
    var amountText by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.let { String.format(Locale.US, "%.2f", it.amount) } ?: "")
    }
    var currency by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.currency ?: "CNY")
    }
    var billingCycle by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.billingCycle ?: BillingCycle.MONTHLY.name)
    }
    var nextBillingDate by remember(initialSubscription) {
        val defaultDate = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 30)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        mutableLongStateOf(initialSubscription?.nextBillingDate ?: defaultDate)
    }
    var reminderDaysBefore by remember(initialSubscription) {
        mutableIntStateOf(initialSubscription?.reminderDaysBefore ?: 3)
    }
    var enableReminder by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.enableReminder ?: true)
    }
    var isActive by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.isActive ?: true)
    }
    var colorHex by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.colorHex ?: "#6366F1")
    }
    var notes by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.notes ?: "")
    }
    var iconUrlText by remember(initialSubscription) {
        mutableStateOf(initialSubscription?.iconUrl ?: "")
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var iconUrlError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val nameFocusRequester = remember { FocusRequester() }
    val amountFocusRequester = remember { FocusRequester() }
    val iconUrlFocusRequester = remember { FocusRequester() }

    fun submitSubscription() {
        val trimmedName = name.trim()
        val parsedAmount = amountText.toDoubleOrNull()
        var firstInvalidFocus: FocusRequester? = null
        var hasError = false
        if (trimmedName.isEmpty()) {
            nameError = strings.getString(R.string.error_name_required)
            hasError = true
            firstInvalidFocus = nameFocusRequester
        }
        if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0) {
            amountError = strings.getString(R.string.error_amount_invalid)
            hasError = true
            if (firstInvalidFocus == null) firstInvalidFocus = amountFocusRequester
        }
        val rawIconUrl = iconUrlText.trim()
        val safeIconUrl = if (rawIconUrl.isEmpty()) {
            null
        } else {
            PresetFeedStore.sanitizeIconUrl(rawIconUrl) ?: run {
                iconUrlError = strings.getString(R.string.feeds_icon_url_error)
                hasError = true
                if (firstInvalidFocus == null) firstInvalidFocus = iconUrlFocusRequester
                null
            }
        }
        if (hasError || parsedAmount == null) {
            runCatching { firstInvalidFocus?.requestFocus() }
            return
        }

        val finalSub = (initialSubscription ?: Subscription(
            name = trimmedName,
            category = category,
            iconKey = iconKey,
            amount = parsedAmount,
            currency = currency,
            billingCycle = billingCycle,
            nextBillingDate = nextBillingDate,
            reminderDaysBefore = reminderDaysBefore,
            enableReminder = enableReminder,
            colorHex = colorHex,
            notes = notes.trim(),
            isActive = isActive,
            iconUrl = safeIconUrl
        )).copy(
            name = trimmedName,
            category = category,
            iconKey = iconKey,
            amount = parsedAmount,
            currency = currency,
            billingCycle = billingCycle,
            nextBillingDate = nextBillingDate,
            reminderDaysBefore = reminderDaysBefore,
            enableReminder = enableReminder,
            colorHex = colorHex,
            notes = notes.trim(),
            isActive = isActive,
            iconUrl = safeIconUrl
        )
        onSave(finalSub)
    }

    val dialogTopInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val effectiveTopPadding = maxOf(topSafeInset, dialogTopInset) + 12.dp
    val sheetShape = MaterialTheme.shapes.extraLarge.copy(
        bottomStart = CornerSize(0.dp),
        bottomEnd = CornerSize(0.dp)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .padding(top = effectiveTopPadding)
            .testTag("add_edit_subscription_sheet"),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Fixed header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeading(
                    text = if (isEditing) strings.getString(R.string.sheet_title_edit)
                    else strings.getString(R.string.sheet_title_add),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_add_edit_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.getString(R.string.action_close)
                    )
                }
            }

            // Scrollable form body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 16.dp)
            ) {
                if (!isEditing) {
                    var selectedFeedId by remember(subscribedFeeds) {
                        mutableStateOf<String?>(null)
                    }
                    val activeFeedFilter = selectedFeedId?.takeIf { id ->
                        subscribedFeeds.any { it.id == id }
                    }
                    val visiblePresets = remember(subscribedFeeds, activeFeedFilter) {
                        val sourceFeeds = if (activeFeedFilter == null) subscribedFeeds
                        else subscribedFeeds.filter { it.id == activeFeedFilter }
                        sourceFeeds.flatMap { feed ->
                            val isNewFeed = newlySubscribedFeedIds.contains(feed.id)
                            feed.items.map { item -> Triple(item, feed, isNewFeed) }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeading(
                            text = strings.getString(R.string.sheet_presets_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onManageFeedsClick,
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("manage_feeds_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RssFeed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.getString(
                                        R.string.feeds_manage_button,
                                        subscribedFeeds.size,
                                        totalFeedCount
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (subscribedFeeds.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.getString(R.string.feeds_empty_subscribed),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = onManageFeedsClick,
                                    modifier = Modifier.testTag("empty_go_subscribe_button")
                                ) {
                                    Text(
                                        text = strings.getString(R.string.feeds_go_subscribe),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    } else {
                        if (subscribedFeeds.size > 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = activeFeedFilter == null,
                                    onClick = { selectedFeedId = null },
                                    label = {
                                        Text(
                                            text = strings.getString(R.string.feeds_filter_all),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = if (largeFont) 2 else 1
                                        )
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                                val primaryColor = MaterialTheme.colorScheme.primary
                                subscribedFeeds.forEach { feed ->
                                    val feedDotColor = remember(feed.accentColorHex, primaryColor) {
                                        runCatching {
                                            Color(android.graphics.Color.parseColor(feed.accentColorHex))
                                        }.getOrDefault(primaryColor)
                                    }
                                    FilterChip(
                                        selected = activeFeedFilter == feed.id,
                                        onClick = { selectedFeedId = feed.id },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(feedDotColor)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = strings.feedTitle(feed),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = if (largeFont) 2 else 1
                                            )
                                        },
                                        shape = MaterialTheme.shapes.small,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val primaryColor = MaterialTheme.colorScheme.primary
                            visiblePresets.forEach { (preset, _, isNewFeed) ->
                                val presetColor = remember(preset.colorHex, primaryColor) {
                                    runCatching {
                                        Color(android.graphics.Color.parseColor(preset.colorHex))
                                    }.getOrDefault(primaryColor)
                                }
                                val presetLabel = strings.presetDisplayName(preset.name)
                                Surface(
                                    onClick = {
                                        name = presetLabel
                                        nameError = null
                                        category = preset.category
                                        iconKey = preset.iconKey
                                        amountText = String.format(Locale.US, "%.2f", preset.defaultAmount)
                                        amountError = null
                                        currency = preset.defaultCurrency
                                        billingCycle = preset.defaultCycle.name
                                        colorHex = preset.colorHex
                                        iconUrlText = preset.iconUrl.orEmpty()
                                        iconUrlError = null
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isNewFeed) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SubscriptionIcon(
                                            iconKey = preset.iconKey,
                                            iconUrl = preset.iconUrl,
                                            contentDescription = null,
                                            tint = presetColor,
                                            modifier = Modifier.size(if (preset.iconUrl.isNullOrBlank()) 16.dp else 20.dp),
                                            shape = MaterialTheme.shapes.extraSmall
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = presetLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isNewFeed) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    ) {
                                                        Text(
                                                            text = strings.getString(R.string.feeds_badge_new),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = strings.categoryLabel(preset.category),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null && it.isNotBlank()) nameError = null
                    },
                    label = { Text(strings.getString(R.string.sheet_name_label)) },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg ->
                        {
                            LiveRegionText(
                                text = msg,
                                mode = LiveRegionMode.Assertive,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester)
                        .testTag("input_subscription_name"),
                    shape = MaterialTheme.shapes.medium
                )

                Spacer(modifier = Modifier.height(10.dp))

                val currentSymbol = CurrencyManager.getSymbol(currency)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}\$"))) {
                            amountText = input
                            if (amountError != null) amountError = null
                        }
                    },
                    label = { Text(strings.getString(R.string.sheet_amount_label, currency)) },
                    prefix = { Text("$currentSymbol ") },
                    isError = amountError != null,
                    supportingText = amountError?.let { msg ->
                        {
                            LiveRegionText(
                                text = msg,
                                mode = LiveRegionMode.Assertive,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocusRequester)
                        .testTag("input_subscription_amount"),
                    shape = MaterialTheme.shapes.medium
                )

                Spacer(modifier = Modifier.height(12.dp))

                SectionHeading(
                    text = strings.getString(R.string.sheet_currency_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurrencyManager.supportedCurrencies.forEach { curInfo ->
                        val isSelected = currency.equals(curInfo.code, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { currency = curInfo.code },
                            label = {
                                Text(
                                    text = "${curInfo.code} ${curInfo.symbol}",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionHeading(
                    text = strings.getString(R.string.sheet_cycle_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BillingCycle.entries.forEach { cycle ->
                        val isSelected = billingCycle.equals(cycle.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { billingCycle = cycle.name },
                            label = {
                                Text(
                                    text = strings.cycleLabel(cycle),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = MaterialTheme.shapes.small
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionHeading(
                    text = strings.getString(R.string.sheet_category_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetCatalog.categories.filter { it != "全部" }.forEach { cat ->
                        val isSelected = category == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    text = strings.categoryLabel(cat),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = MaterialTheme.shapes.small
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionHeading(
                    text = strings.getString(R.string.sheet_next_date_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = { showDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.formatDateWithWeekday(nextBillingDate),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.getString(R.string.action_edit),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        AccessibleSwitchRow(
                            title = strings.getString(R.string.sheet_reminder_title),
                            description = strings.getString(R.string.sheet_reminder_desc),
                            checked = enableReminder,
                            onCheckedChange = { enableReminder = it },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )

                        AnimatedVisibility(visible = enableReminder) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Text(
                                    text = strings.getString(R.string.sheet_reminder_days_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .selectableGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0, 1, 3, 7).forEach { days ->
                                        val isSelected = reminderDaysBefore == days
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { reminderDaysBefore = days },
                                            label = {
                                                Text(
                                                    text = strings.reminderDaysLabel(days),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            },
                                            shape = MaterialTheme.shapes.small
                                        )
                                    }
                                }
                            }
                        }

                        if (isEditing) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AccessibleSwitchRow(
                                title = strings.getString(R.string.sheet_active_title),
                                description = if (isActive) strings.getString(R.string.sheet_active_on_desc)
                                else strings.getString(R.string.sheet_active_off_desc),
                                checked = isActive,
                                onCheckedChange = { isActive = it },
                                modifier = Modifier.testTag("switch_subscription_active")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionHeading(
                    text = strings.getString(R.string.sheet_icon_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PresetCatalog.iconKeyList.forEach { (key, _) ->
                        AccessibleIconTile(
                            icon = IconProvider.getIcon(key),
                            label = strings.iconLabel(key),
                            selected = iconKey == key,
                            onClick = { iconKey = key }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    PresetCatalog.accentColors.forEach { hex ->
                        val isSelected = colorHex.equals(hex, ignoreCase = true)
                        val color = remember(hex, primaryColor) {
                            runCatching { Color(android.graphics.Color.parseColor(hex)) }
                                .getOrDefault(primaryColor)
                        }
                        AccessibleColorSwatch(
                            color = color,
                            colorName = strings.colorName(hex),
                            selected = isSelected,
                            onClick = { colorHex = hex }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = iconUrlText,
                    onValueChange = {
                        iconUrlText = it
                        if (iconUrlError != null) iconUrlError = null
                    },
                    label = { Text(strings.getString(R.string.feeds_icon_url_label)) },
                    placeholder = { Text("https://example.com/icon.png") },
                    leadingIcon = {
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val previewTint = remember(colorHex, primaryColor) {
                            runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
                                .getOrDefault(primaryColor)
                        }
                        SubscriptionIcon(
                            iconKey = iconKey,
                            iconUrl = iconUrlText,
                            contentDescription = null,
                            tint = previewTint,
                            modifier = Modifier.size(22.dp),
                            shape = MaterialTheme.shapes.extraSmall
                        )
                    },
                    isError = iconUrlError != null,
                    supportingText = iconUrlError?.let { msg ->
                        {
                            LiveRegionText(
                                text = msg,
                                mode = LiveRegionMode.Assertive,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(iconUrlFocusRequester)
                        .testTag("input_subscription_icon_url")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.getString(R.string.sheet_notes_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )

                if (initialSubscription != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = { onDelete(initialSubscription) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_subscription_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.getString(R.string.action_delete),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Pinned thumb-zone bottom footer CTA
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = { submitSubscription() },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("save_subscription_button")
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEditing) strings.getString(R.string.action_save_changes)
                        else strings.getString(R.string.action_confirm_add),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtc = remember(nextBillingDate) {
            Subscription.localMillisToUtcMidnight(nextBillingDate)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedUtc ->
                        nextBillingDate = Subscription.utcMidnightToLocalMillis(selectedUtc)
                    }
                    showDatePicker = false
                }) {
                    Text(strings.getString(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.getString(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
