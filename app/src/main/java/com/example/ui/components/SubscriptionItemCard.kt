package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.data.model.Subscription
import com.example.ui.theme.SignalGreenDark
import com.example.ui.theme.SignalGreenLight
import com.example.util.appStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionItemCard(
    subscription: Subscription,
    baseCurrencyCode: String,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit,
    onRenewClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onTestReminderClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    var menuExpanded by remember { mutableStateOf(false) }
    val isDark = isSystemInDarkTheme()

    val cardBaseColor = remember(subscription.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(subscription.colorHex)) }
            .getOrDefault(Color(0xFF334155))
    }
    val isLightCard = remember(cardBaseColor) { cardBaseColor.luminance() > 0.56f }
    val contentPrimary = if (isLightCard) Color(0xFF111111) else Color.White
    val contentSecondary = if (isLightCard) Color(0xFF111111).copy(alpha = 0.72f)
    else Color.White.copy(alpha = 0.80f)
    val iconBackdrop = if (isLightCard) Color.Black.copy(alpha = 0.10f)
    else Color.White.copy(alpha = 0.20f)

    // Subtle tonal depth gradient over the user's chosen theme background color
    val cardGradient = remember(cardBaseColor, isLightCard) {
        val endTint = if (isLightCard) Color(0xFFEAEAEA) else Color.Black
        val blendedEnd = Color(
            red = cardBaseColor.red * 0.86f + endTint.red * 0.14f,
            green = cardBaseColor.green * 0.86f + endTint.green * 0.14f,
            blue = cardBaseColor.blue * 0.86f + endTint.blue * 0.14f,
            alpha = 1f
        )
        Brush.linearGradient(colors = listOf(cardBaseColor, blendedEnd))
    }

    val greenColor = if (isDark) SignalGreenDark else SignalGreenLight
    val cardShape = RoundedCornerShape(20.dp)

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

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onRenewClick()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDeleteClick()
                    true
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
                    SwipeToDismissBoxValue.StartToEnd -> greenColor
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
                        contentDescription = strings.getString(R.string.menu_mark_renewed),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else if (isEnd) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = strings.getString(R.string.menu_delete),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (subscription.isActive) 1f else 0.50f)
                .background(brush = cardGradient, shape = cardShape)
                .clickable(onClick = onClick)
                .testTag("subscription_item_${subscription.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBackdrop),
                    contentAlignment = Alignment.Center
                ) {
                    SubscriptionIcon(
                        iconKey = subscription.iconKey,
                        iconUrl = subscription.iconUrl,
                        contentDescription = displayName,
                        tint = contentPrimary,
                        modifier = Modifier.size(if (subscription.iconUrl.isNullOrBlank()) 22.dp else 44.dp),
                        cornerRadius = 13.dp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (subscription.isActive && !subscription.enableReminder) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = strings.getString(R.string.cd_reminder_off),
                                tint = contentSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val metaLine = buildString {
                        append(strings.categoryLabel(subscription.category))
                        append(" · ")
                        append(strings.cycleLabel(subscription.cycle))
                        if (isDifferentCurrency) {
                            append(" · ≈ ")
                            append(CurrencyManager.formatAmount(convertedAmount, baseCurrencyCode))
                        }
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyManager.formatAmount(subscription.amount, subscription.currency),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = contentPrimary,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val isUrgent = subscription.isActive && daysLeft <= 0
                    val statusText = when {
                        !subscription.isActive -> strings.getString(R.string.status_paused)
                        daysLeft < 0 -> strings.getString(R.string.badge_overdue_days, -daysLeft)
                        daysLeft == 0 -> strings.getString(R.string.badge_due_today)
                        daysLeft == 1 -> strings.getString(R.string.badge_due_tomorrow)
                        else -> strings.getString(R.string.badge_due_in_days, daysLeft)
                    }
                    val pillBg = when {
                        isUrgent && !isLightCard -> Color.White.copy(alpha = 0.94f)
                        isUrgent && isLightCard -> Color(0xFF111111)
                        isLightCard -> Color.Black.copy(alpha = 0.10f)
                        else -> Color.White.copy(alpha = 0.20f)
                    }
                    val pillFg = when {
                        isUrgent && !isLightCard -> Color(0xFFD92D20)
                        isUrgent && isLightCard -> Color.White
                        else -> contentPrimary
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Medium,
                            color = pillFg,
                            fontSize = 10.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("subscription_menu_${subscription.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = strings.getString(R.string.cd_more_actions),
                            tint = contentSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.getString(R.string.menu_mark_renewed)) },
                            onClick = {
                                menuExpanded = false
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
                                menuExpanded = false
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
                                menuExpanded = false
                                onTestReminderClick()
                            },
                            leadingIcon = { Icon(Icons.Default.NotificationsActive, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.getString(R.string.menu_edit_details)) },
                            onClick = {
                                menuExpanded = false
                                onClick()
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
                                menuExpanded = false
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
        }
    }
}
