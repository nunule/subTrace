package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.data.model.Subscription
import com.example.ui.theme.LocalSubTrackColors
import com.example.ui.theme.highContrastOnColor
import com.example.util.appStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionItemCard(
    subscription: Subscription,
    baseCurrencyCode: String,
    onClick: () -> Unit,
    onEditClick: () -> Unit = onClick,
    onRenewClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onTestReminderClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val subTrackColors = LocalSubTrackColors.current
    val largeFont = isLargeFontScale()
    var menuExpanded by remember { mutableStateOf(false) }

    val fallbackAccent = MaterialTheme.colorScheme.primary
    val brandColor = remember(subscription.colorHex, fallbackAccent) {
        runCatching { Color(android.graphics.Color.parseColor(subscription.colorHex)) }
            .getOrDefault(fallbackAccent)
    }

    val cardShape = MaterialTheme.shapes.medium
    val cardContainerColor = if (subscription.isActive) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surface
    }
    val accentStripColor = if (subscription.isActive) {
        brandColor
    } else {
        MaterialTheme.colorScheme.outline
    }
    val iconBadgeBg = if (subscription.isActive) {
        brandColor
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val iconBadgeFg = if (subscription.isActive) {
        highContrastOnColor(brandColor)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val daysLeft = remember(subscription.nextBillingDate) {
        subscription.daysUntilBilling()
    }
    val convertedAmount = CurrencyManager.convert(
        subscription.amount,
        subscription.currency,
        baseCurrencyCode
    )
    val isDifferentCurrency = !subscription.currency.equals(baseCurrencyCode, ignoreCase = true)
    val displayName = strings.presetDisplayName(subscription.name)
    val nextBillingText = strings.getString(
        R.string.label_next_billing,
        strings.formatShortDate(subscription.nextBillingDate)
    )
    val formattedPrice = CurrencyManager.formatAmount(subscription.amount, subscription.currency)

    val isOverdueOrToday = subscription.isActive && daysLeft <= 0
    val isDueSoon = subscription.isActive && daysLeft in 1..7
    val statusText = when {
        !subscription.isActive -> strings.getString(R.string.status_paused)
        daysLeft < 0 -> strings.getString(R.string.badge_overdue_days, -daysLeft)
        daysLeft == 0 -> strings.getString(R.string.badge_due_today)
        daysLeft == 1 -> strings.getString(R.string.badge_due_tomorrow)
        else -> strings.getString(R.string.badge_due_in_days, daysLeft)
    }
    val pillBg = when {
        !subscription.isActive -> MaterialTheme.colorScheme.surfaceVariant
        isOverdueOrToday -> MaterialTheme.colorScheme.errorContainer
        isDueSoon -> subTrackColors.signalAmberContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pillFg = when {
        !subscription.isActive -> MaterialTheme.colorScheme.onSurface
        isOverdueOrToday -> MaterialTheme.colorScheme.onErrorContainer
        isDueSoon -> subTrackColors.onSignalAmberContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val renewLabel = strings.getString(R.string.menu_mark_renewed)
    val deleteLabel = strings.getString(R.string.menu_delete)

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onRenewClick()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDeleteClick()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape),
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.tertiary
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                    SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceVariant
                },
                label = "swipe_bg_color"
            )
            val isStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val isEnd = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (isStart) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = renewLabel,
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                } else if (isEnd) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = deleteLabel,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) {
        Surface(
            shape = cardShape,
            color = cardContainerColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(label = renewLabel) {
                            onRenewClick()
                            true
                        },
                        CustomAccessibilityAction(label = deleteLabel) {
                            onDeleteClick()
                            true
                        }
                    )
                }
                .clickable(onClick = onClick)
                .testTag("subscription_item_${subscription.id}")
        ) {
            val metaLine = buildString {
                append(strings.categoryLabel(subscription.category))
                append(" · ")
                append(strings.cycleLabel(subscription.cycle))
                if (isDifferentCurrency) {
                    append(" · ≈ ")
                    append(CurrencyManager.formatAmount(convertedAmount, baseCurrencyCode))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Leading 4dp rounded brand accent bar
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp, top = 10.dp, bottom = 10.dp)
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentStripColor)
                )

                if (largeFont) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(iconBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                SubscriptionIcon(
                                    iconKey = subscription.iconKey,
                                    iconUrl = subscription.iconUrl,
                                    contentDescription = null,
                                    tint = iconBadgeFg,
                                    modifier = Modifier.size(if (subscription.iconUrl.isNullOrBlank()) 22.dp else 42.dp),
                                    shape = MaterialTheme.shapes.small
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (subscription.isActive && !subscription.enableReminder) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Default.NotificationsOff,
                                            contentDescription = strings.getString(R.string.cd_reminder_off),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            SubscriptionOverflowMenu(
                                subscription = subscription,
                                expanded = menuExpanded,
                                onExpandedChange = { menuExpanded = it },
                                onEditClick = onEditClick,
                                onRenewClick = onRenewClick,
                                onToggleActiveClick = onToggleActiveClick,
                                onTestReminderClick = onTestReminderClick,
                                onDeleteClick = onDeleteClick
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (subscription.isActive) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = nextBillingText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formattedPrice,
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = pillBg
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (isOverdueOrToday || isDueSoon) FontWeight.Bold else FontWeight.Medium,
                                    color = pillFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(iconBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            SubscriptionIcon(
                                iconKey = subscription.iconKey,
                                iconUrl = subscription.iconUrl,
                                contentDescription = null,
                                tint = iconBadgeFg,
                                modifier = Modifier.size(if (subscription.iconUrl.isNullOrBlank()) 22.dp else 42.dp),
                                shape = MaterialTheme.shapes.small
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (subscription.isActive && !subscription.enableReminder) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Default.NotificationsOff,
                                        contentDescription = strings.getString(R.string.cd_reminder_off),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (subscription.isActive) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = nextBillingText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formattedPrice,
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Surface(
                                shape = CircleShape,
                                color = pillBg
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (isOverdueOrToday || isDueSoon) FontWeight.Bold else FontWeight.Medium,
                                    color = pillFg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        SubscriptionOverflowMenu(
                            subscription = subscription,
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            onEditClick = onEditClick,
                            onRenewClick = onRenewClick,
                            onToggleActiveClick = onToggleActiveClick,
                            onTestReminderClick = onTestReminderClick,
                            onDeleteClick = onDeleteClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionOverflowMenu(
    subscription: Subscription,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onRenewClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onTestReminderClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val strings = appStrings()
    Box {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.testTag("subscription_menu_${subscription.id}")
        ) {
            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = strings.getString(R.string.cd_more_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            DropdownMenuItem(
                text = { Text(strings.getString(R.string.menu_mark_renewed)) },
                onClick = {
                    onExpandedChange(false)
                    onRenewClick()
                },
                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (subscription.isActive) strings.getString(R.string.menu_pause)
                        else strings.getString(R.string.menu_resume)
                    )
                },
                onClick = {
                    onExpandedChange(false)
                    onToggleActiveClick()
                },
                leadingIcon = {
                    Icon(
                        if (subscription.isActive) Icons.Default.PauseCircleOutline
                        else Icons.Default.PlayCircleOutline,
                        contentDescription = null
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(strings.getString(R.string.menu_test_reminder)) },
                onClick = {
                    onExpandedChange(false)
                    onTestReminderClick()
                },
                leadingIcon = { Icon(Icons.Default.NotificationsActive, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text(strings.getString(R.string.menu_edit_details)) },
                onClick = {
                    onExpandedChange(false)
                    onEditClick()
                },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        strings.getString(R.string.menu_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    onExpandedChange(false)
                    onDeleteClick()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
    }
}
