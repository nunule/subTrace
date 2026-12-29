package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    val isDark = isSystemInDarkTheme()

    fun submitSubscription() {
        val trimmedName = name.trim()
        val parsedAmount = amountText.toDoubleOrNull()
        var hasError = false
        if (trimmedName.isEmpty()) {
            nameError = strings.getString(R.string.error_name_required)
            hasError = true
        }
        if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0) {
            amountError = strings.getString(R.string.error_amount_invalid)
            hasError = true
        }
        val rawIconUrl = iconUrlText.trim()
        val safeIconUrl = if (rawIconUrl.isEmpty()) {
            null
        } else {
            PresetFeedStore.sanitizeIconUrl(rawIconUrl) ?: run {
                iconUrlError = strings.getString(R.string.feeds_icon_url_error)
                hasError = true
                null
            }
        }
        if (hasError || parsedAmount == null) return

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

    // Ensure the sheet's rounded top and drag handle ALWAYS sit below the status bar (time & signal icons),
    // even when ModalBottomSheet's dialog window reports 0dp for WindowInsets.safeDrawing.
    val dialogTopInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val effectiveTopPadding = maxOf(topSafeInset, dialogTopInset) + 12.dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .padding(top = effectiveTopPadding)
            .testTag("add_edit_subscription_sheet"),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) strings.getString(R.string.sheet_title_edit)
                    else strings.getString(R.string.sheet_title_add),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))

                // Rounded frosted-glass capsule Add / Save button (swipe down to cancel)
                val glassBg = if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        )
                    )
                }
                val glassBorder = if (isDark) {
                    Color.White.copy(alpha = 0.30f)
                } else {
                    Color.Black.copy(alpha = 0.10f)
                }
                val glassShape = RoundedCornerShape(999.dp)

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .shadow(
                            elevation = if (isDark) 0.dp else 4.dp,
                            shape = glassShape,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.12f)
                        )
                        .clip(glassShape)
                        .background(brush = glassBg, shape = glassShape)
                        .border(width = 1.dp, color = glassBorder, shape = glassShape)
                        .clickable { submitSubscription() }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("save_subscription_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEditing) strings.getString(R.string.sheet_action_save)
                            else strings.getString(R.string.sheet_action_add),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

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

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.getString(R.string.sheet_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onManageFeedsClick,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_feeds_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.RssFeed,
                                contentDescription = strings.getString(R.string.action_manage_feeds),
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
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (subscribedFeeds.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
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
                                Text(strings.getString(R.string.feeds_go_subscribe), fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    if (subscribedFeeds.size > 1) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = activeFeedFilter == null,
                                onClick = { selectedFeedId = null },
                                label = {
                                    Text(
                                        text = strings.getString(R.string.feeds_filter_all),
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                            val primaryColor = MaterialTheme.colorScheme.primary
                            subscribedFeeds.forEach { feed ->
                                val feedDotColor = remember(feed.accentColorHex, primaryColor) {
                                    try {
                                        Color(android.graphics.Color.parseColor(feed.accentColorHex))
                                    } catch (_: Exception) {
                                        primaryColor
                                    }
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
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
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
                                try {
                                    Color(android.graphics.Color.parseColor(preset.colorHex))
                                } catch (_: Exception) {
                                    primaryColor
                                }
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
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isNewFeed) presetColor.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubscriptionIcon(
                                        iconKey = preset.iconKey,
                                        iconUrl = preset.iconUrl,
                                        contentDescription = presetLabel,
                                        tint = presetColor,
                                        modifier = Modifier.size(if (preset.iconUrl.isNullOrBlank()) 16.dp else 20.dp),
                                        cornerRadius = 5.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = presetLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                            if (isNewFeed) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.primary
                                                ) {
                                                    Text(
                                                        text = strings.getString(R.string.feeds_badge_new),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = strings.categoryLabel(preset.category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            fontSize = 9.sp,
                                            maxLines = 1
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
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_subscription_name"),
                shape = RoundedCornerShape(14.dp)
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
                supportingText = amountError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_subscription_amount"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.getString(R.string.sheet_currency_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CurrencyManager.supportedCurrencies.forEach { curInfo ->
                    val isSelected = currency.equals(curInfo.code, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { currency = curInfo.code },
                        label = { Text("${curInfo.code} ${curInfo.symbol}", fontSize = 12.sp, maxLines = 1) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.getString(R.string.sheet_cycle_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BillingCycle.entries.forEach { cycle ->
                    val isSelected = billingCycle.equals(cycle.name, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { billingCycle = cycle.name },
                        label = { Text(strings.cycleLabel(cycle), maxLines = 1) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.getString(R.string.sheet_category_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PresetCatalog.categories.filter { it != "全部" }.forEach { cat ->
                    val isSelected = category == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { category = cat },
                        label = { Text(strings.categoryLabel(cat), fontSize = 12.sp, maxLines = 1) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.getString(R.string.sheet_next_date_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = strings.getString(R.string.cd_select_date),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.formatDateWithWeekday(nextBillingDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = strings.getString(R.string.action_edit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = strings.getString(R.string.cd_notification_icon),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = strings.getString(R.string.sheet_reminder_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.getString(R.string.sheet_reminder_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = enableReminder,
                            onCheckedChange = { enableReminder = it }
                        )
                    }

                    AnimatedVisibility(visible = enableReminder) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                text = strings.getString(R.string.sheet_reminder_days_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 1, 3, 7).forEach { days ->
                                    val isSelected = reminderDaysBefore == days
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { reminderDaysBefore = days },
                                        label = {
                                            Text(
                                                strings.reminderDaysLabel(days),
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isEditing) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = strings.getString(R.string.sheet_active_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isActive) strings.getString(R.string.sheet_active_on_desc)
                                    else strings.getString(R.string.sheet_active_off_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isActive,
                                onCheckedChange = { isActive = it },
                                modifier = Modifier.testTag("switch_subscription_active")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.getString(R.string.sheet_icon_color_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PresetCatalog.iconKeyList.forEach { (key, _) ->
                    val isSelected = iconKey == key
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IconProvider.getIcon(key),
                            contentDescription = strings.iconLabel(key),
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                PresetCatalog.accentColors.forEach { hex ->
                    val isSelected = colorHex.equals(hex, ignoreCase = true)
                    val color = remember(hex, primaryColor) {
                        try {
                            Color(android.graphics.Color.parseColor(hex))
                        } catch (_: Exception) {
                            primaryColor
                        }
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = CircleShape
                            )
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = strings.getString(R.string.cd_selected_color),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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
                        cornerRadius = 5.dp
                    )
                },
                isError = iconUrlError != null,
                supportingText = iconUrlError?.let { msg -> { Text(msg) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_subscription_icon_url")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.getString(R.string.sheet_notes_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (isEditing && initialSubscription != null) {
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = { onDelete(initialSubscription) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_subscription_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.getString(R.string.action_delete),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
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
