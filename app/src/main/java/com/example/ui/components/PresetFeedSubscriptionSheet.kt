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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PresetFeedStore
import com.example.data.model.BillingCycle
import com.example.data.model.CurrencyManager
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetFeed
import com.example.data.model.PresetService
import com.example.util.appStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PresetFeedSubscriptionSheet(
    sheetState: SheetState,
    feeds: List<PresetFeed>,
    subscribedIds: Set<String>,
    newlySubscribedIds: Set<String>,
    isFetchingUrl: Boolean,
    urlError: String?,
    topSafeInset: Dp = 0.dp,
    onToggleFeed: (PresetFeed, Boolean) -> Unit,
    onAddCustomPreset: (PresetService) -> Unit,
    onSubscribeUrl: (String) -> Unit,
    onRefreshUrlFeed: (PresetFeed) -> Unit,
    onDeleteCustomFeed: (PresetFeed) -> Unit,
    onClearUrlError: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val dialogTopInset = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val effectiveTopPadding = maxOf(topSafeInset, dialogTopInset) + 12.dp

    val totalSubscribedPresets = remember(feeds, subscribedIds) {
        feeds.filter { subscribedIds.contains(it.id) }.sumOf { it.items.size }
    }
    val subscribedCount = remember(feeds, subscribedIds) {
        feeds.count { subscribedIds.contains(it.id) }
    }

    var showAddPanel by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .padding(top = effectiveTopPadding)
            .testTag("preset_feed_sheet"),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("preset_feeds_lazy_column"),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RssFeed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.getString(R.string.feeds_sheet_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_preset_feeds_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.getString(R.string.action_close)
                            )
                        }
                    }

                    Text(
                        text = strings.getString(R.string.feeds_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = strings.getString(
                                    R.string.feeds_stats_summary,
                                    subscribedCount,
                                    feeds.size,
                                    totalSubscribedPresets
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { showAddPanel = !showAddPanel },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("toggle_add_feed_panel_button")
                        ) {
                            Icon(
                                imageVector = if (showAddPanel) Icons.Default.Close else Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showAddPanel) strings.getString(R.string.action_cancel)
                                else strings.getString(R.string.feeds_add_button),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item(key = "add_panel") {
                AnimatedVisibility(visible = showAddPanel) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            TabRow(selectedTabIndex = selectedTab) {
                                Tab(
                                    selected = selectedTab == 0,
                                    onClick = {
                                        selectedTab = 0
                                        onClearUrlError()
                                    },
                                    text = {
                                        Text(
                                            strings.getString(R.string.feeds_tab_custom),
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("feed_tab_custom")
                                )
                                Tab(
                                    selected = selectedTab == 1,
                                    onClick = {
                                        selectedTab = 1
                                        onClearUrlError()
                                    },
                                    text = {
                                        Text(
                                            strings.getString(R.string.feeds_tab_url),
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("feed_tab_url")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (selectedTab == 0) {
                                CustomPresetForm(
                                    onAdd = { preset ->
                                        onAddCustomPreset(preset)
                                        showAddPanel = false
                                    }
                                )
                            } else {
                                UrlFeedForm(
                                    isFetching = isFetchingUrl,
                                    errorText = urlError,
                                    onClearError = onClearUrlError,
                                    onSubscribe = onSubscribeUrl
                                )
                            }
                        }
                    }
                }
            }

            items(items = feeds, key = { it.id }) { feed ->
                val isSubscribed = subscribedIds.contains(feed.id)
                val isNew = newlySubscribedIds.contains(feed.id)
                FeedSubscriptionCard(
                    feed = feed,
                    isSubscribed = isSubscribed,
                    isNew = isNew,
                    onToggle = { checked -> onToggleFeed(feed, checked) },
                    onRefresh = if (!feed.feedUrl.isNullOrBlank()) {
                        { onRefreshUrlFeed(feed) }
                    } else null,
                    onDelete = if (!feed.isBuiltIn) {
                        { onDeleteCustomFeed(feed) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun FeedSubscriptionCard(
    feed: PresetFeed,
    isSubscribed: Boolean,
    isNew: Boolean,
    onToggle: (Boolean) -> Unit,
    onRefresh: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val strings = appStrings()
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = remember(feed.accentColorHex, primaryColor) {
        try {
            Color(android.graphics.Color.parseColor(feed.accentColorHex))
        } catch (_: Exception) {
            primaryColor
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSubscribed) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isSubscribed) accentColor.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_card_${feed.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!feed.iconUrl.isNullOrBlank()) {
                        SubscriptionIcon(
                            iconKey = feed.iconKey,
                            iconUrl = feed.iconUrl,
                            contentDescription = strings.feedTitle(feed),
                            tint = accentColor,
                            modifier = Modifier.size(28.dp),
                            cornerRadius = 8.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (!feed.feedUrl.isNullOrBlank()) Icons.Default.Link
                            else IconProvider.getIcon(feed.iconKey),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.feedTitle(feed),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isNew) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = strings.getString(R.string.feeds_badge_new),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (!feed.isBuiltIn) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = if (!feed.feedUrl.isNullOrBlank()) {
                                        strings.getString(R.string.feeds_url_badge)
                                    } else {
                                        strings.getString(R.string.feeds_custom_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = strings.feedDescription(feed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = isSubscribed,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("feed_switch_${feed.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    feed.items.take(4).forEach { item ->
                        val itemColor = remember(item.colorHex, primaryColor) {
                            try {
                                Color(android.graphics.Color.parseColor(item.colorHex))
                            } catch (_: Exception) {
                                primaryColor
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SubscriptionIcon(
                                    iconKey = item.iconKey,
                                    iconUrl = item.iconUrl,
                                    contentDescription = null,
                                    tint = itemColor,
                                    modifier = Modifier.size(14.dp),
                                    cornerRadius = 3.dp
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = strings.presetDisplayName(item.name),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.getString(R.string.feeds_item_count, feed.items.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 10.sp
                    )
                }

                if (onRefresh != null || onDelete != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onRefresh != null) {
                            IconButton(onClick = onRefresh) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.getString(R.string.cd_refresh_feed),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = strings.getString(R.string.cd_delete_feed),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomPresetForm(
    onAdd: (PresetService) -> Unit
) {
    val strings = appStrings()
    var presetName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("19.90") }
    var currency by remember { mutableStateOf("CNY") }
    var category by remember { mutableStateOf("其他") }
    var iconKey by remember { mutableStateOf("card") }
    var cycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
    var colorHex by remember { mutableStateOf("#6366F1") }
    var iconUrlText by remember { mutableStateOf("") }
    var iconUrlError by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = presetName,
            onValueChange = {
                presetName = it
                if (nameError != null && it.isNotBlank()) nameError = null
            },
            label = { Text(strings.getString(R.string.feeds_custom_name_label)) },
            isError = nameError != null,
            supportingText = nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_preset_name_input")
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
                if (input.isEmpty() || DECIMAL_AMOUNT_REGEX.matches(input)) {
                    amountText = input
                }
            },
            label = { Text(strings.getString(R.string.feeds_custom_amount_label, currency)) },
            prefix = { Text("${CurrencyManager.getSymbol(currency)} ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_preset_amount_input")
        )

        FormSectionLabel(text = strings.getString(R.string.sheet_currency_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CurrencyManager.supportedCurrencies.forEach { curr ->
                FilterChip(
                    selected = currency == curr.code,
                    onClick = { currency = curr.code },
                    label = { Text(curr.code, fontSize = 11.sp) }
                )
            }
        }

        FormSectionLabel(text = strings.getString(R.string.sheet_cycle_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BillingCycle.entries.forEach { c ->
                FilterChip(
                    selected = cycle == c,
                    onClick = { cycle = c },
                    label = { Text(strings.cycleLabel(c), fontSize = 11.sp) }
                )
            }
        }

        FormSectionLabel(text = strings.getString(R.string.sheet_category_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetCatalog.categories.filter { it != "全部" }.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(strings.categoryLabel(cat), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        FormSectionLabel(text = strings.getString(R.string.sheet_icon_label))
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PresetCatalog.iconKeyList.take(8).forEach { (key, _) ->
                SelectableIconTile(
                    icon = IconProvider.getIcon(key),
                    contentDescription = strings.iconLabel(key),
                    selected = iconKey == key,
                    onClick = { iconKey = key },
                    visualSize = 36.dp,
                    iconSize = 18.dp,
                    unselectedContainerColor = MaterialTheme.colorScheme.surface,
                    showBorder = false,
                    modifier = Modifier.testTag("custom_preset_icon_$key")
                )
            }
        }

        FormSectionLabel(text = strings.getString(R.string.sheet_color_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val colorLabelPrefix = strings.getString(R.string.sheet_color_label)
            PresetCatalog.accentColors.take(7).forEach { hex ->
                val parsed = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                SelectableColorSwatch(
                    color = parsed,
                    contentDescription = "$colorLabelPrefix $hex",
                    selected = colorHex.equals(hex, ignoreCase = true),
                    onClick = { colorHex = hex },
                    visualSize = 28.dp,
                    selectedBorderWidth = 2.5.dp,
                    showCheckIcon = false,
                    modifier = Modifier.testTag("custom_preset_color_$hex")
                )
            }
        }

        OutlinedTextField(
            value = iconUrlText,
            onValueChange = {
                iconUrlText = it
                iconUrlError = null
            },
            label = { Text(strings.getString(R.string.feeds_icon_url_label)) },
            placeholder = { Text("https://example.com/icon.png") },
            leadingIcon = {
                val previewTint = remember(colorHex) {
                    runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
                        .getOrDefault(Color(0xFF6366F1))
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
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_preset_icon_url_input")
        )

        Button(
            onClick = {
                val trimmed = presetName.trim()
                if (trimmed.isEmpty()) {
                    nameError = strings.getString(R.string.error_name_required)
                    return@Button
                }
                val rawIconUrl = iconUrlText.trim()
                val safeIconUrl = if (rawIconUrl.isEmpty()) {
                    null
                } else {
                    PresetFeedStore.sanitizeIconUrl(rawIconUrl) ?: run {
                        iconUrlError = strings.getString(R.string.feeds_icon_url_error)
                        return@Button
                    }
                }
                val parsedAmount = amountText.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: 10.0
                onAdd(
                    PresetService(
                        name = trimmed,
                        category = category,
                        iconKey = iconKey,
                        defaultAmount = parsedAmount,
                        defaultCurrency = currency,
                        defaultCycle = cycle,
                        colorHex = colorHex,
                        iconUrl = safeIconUrl
                    )
                )
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_custom_preset_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.getString(R.string.feeds_custom_save))
        }
    }
}

@Composable
private fun UrlFeedForm(
    isFetching: Boolean,
    errorText: String?,
    onClearError: () -> Unit,
    onSubscribe: (String) -> Unit
) {
    val strings = appStrings()
    var urlInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = urlInput,
            onValueChange = {
                urlInput = it
                localError = null
                onClearError()
            },
            label = { Text(strings.getString(R.string.feeds_url_label)) },
            placeholder = { Text("https://example.com/presets.json") },
            singleLine = true,
            isError = localError != null || errorText != null,
            supportingText = (localError ?: errorText)?.let { msg -> { Text(msg) } },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feed_url_input")
        )

        Text(
            text = strings.getString(R.string.feeds_url_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )

        Button(
            onClick = {
                val trimmed = urlInput.trim()
                if (!trimmed.startsWith("https://", ignoreCase = true) || trimmed.length < 12) {
                    localError = strings.getString(R.string.feeds_url_error_invalid)
                    return@Button
                }
                onSubscribe(trimmed)
            },
            enabled = !isFetching,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("subscribe_url_feed_button")
        ) {
            if (isFetching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.getString(R.string.feeds_url_fetching))
            } else {
                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.getString(R.string.feeds_url_subscribe))
            }
        }
    }
}
