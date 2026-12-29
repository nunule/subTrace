package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.data.model.Subscription
import com.example.ui.theme.LocalSubTrackColors
import com.example.ui.theme.highContrastOnColor
import com.example.util.appStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailSheet(
    sheetState: SheetState,
    subscription: Subscription,
    baseCurrencyCode: String,
    topSafeInset: Dp = 0.dp,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onRenewClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val strings = appStrings()
    val subTrackColors = LocalSubTrackColors.current
    val fallbackAccent = MaterialTheme.colorScheme.primary
    val brandColor = remember(subscription.colorHex, fallbackAccent) {
        runCatching { Color(android.graphics.Color.parseColor(subscription.colorHex)) }
            .getOrDefault(fallbackAccent)
    }
    val iconFg = highContrastOnColor(brandColor)
    val displayName = strings.presetDisplayName(subscription.name)
    val daysLeft = subscription.daysUntilBilling()
    val isDifferentCurrency = !subscription.currency.equals(baseCurrencyCode, ignoreCase = true)
    val convertedAmount = CurrencyManager.convert(
        subscription.amount,
        subscription.currency,
        baseCurrencyCode
    )

    val statusText = when {
        !subscription.isActive -> strings.getString(R.string.status_paused)
        daysLeft < 0 -> strings.getString(R.string.badge_overdue_days, -daysLeft)
        daysLeft == 0 -> strings.getString(R.string.badge_due_today)
        daysLeft == 1 -> strings.getString(R.string.badge_due_tomorrow)
        else -> strings.getString(R.string.badge_due_in_days, daysLeft)
    }
    val statusBg = when {
        !subscription.isActive -> MaterialTheme.colorScheme.surfaceVariant
        daysLeft <= 0 -> MaterialTheme.colorScheme.errorContainer
        daysLeft in 1..7 -> subTrackColors.signalAmberContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val statusFg = when {
        !subscription.isActive -> MaterialTheme.colorScheme.onSurface
        daysLeft <= 0 -> MaterialTheme.colorScheme.onErrorContainer
        daysLeft in 1..7 -> subTrackColors.onSignalAmberContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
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
            .testTag("subscription_detail_sheet"),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeading(
                    text = strings.getString(R.string.detail_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_detail_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.getString(R.string.action_close)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hero service identity card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(brandColor),
                        contentAlignment = Alignment.Center
                    ) {
                        SubscriptionIcon(
                            iconKey = subscription.iconKey,
                            iconUrl = subscription.iconUrl,
                            contentDescription = null,
                            tint = iconFg,
                            modifier = Modifier.size(if (subscription.iconUrl.isNullOrBlank()) 24.dp else 48.dp),
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = CurrencyManager.formatAmount(subscription.amount, subscription.currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(shape = CircleShape, color = statusBg) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = statusFg,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Metadata card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    DetailRow(
                        label = strings.getString(R.string.detail_billing_date),
                        value = strings.formatDateWithWeekday(subscription.nextBillingDate)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    DetailRow(
                        label = strings.getString(R.string.detail_billing_cycle),
                        value = strings.cycleLabel(subscription.cycle)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    DetailRow(
                        label = strings.getString(R.string.detail_category),
                        value = strings.categoryLabel(subscription.category)
                    )
                    if (isDifferentCurrency) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        DetailRow(
                            label = strings.getString(R.string.detail_converted_amount, baseCurrencyCode),
                            value = CurrencyManager.formatAmount(convertedAmount, baseCurrencyCode)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    DetailRow(
                        label = strings.getString(R.string.detail_reminder),
                        value = if (subscription.enableReminder) {
                            strings.getString(
                                R.string.detail_reminder_enabled,
                                strings.reminderDaysLabel(subscription.reminderDaysBefore)
                            )
                        } else {
                            strings.getString(R.string.detail_reminder_disabled)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    DetailRow(
                        label = strings.getString(R.string.detail_notes),
                        value = subscription.notes.ifBlank { strings.getString(R.string.detail_notes_empty) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onEditClick,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_edit_button")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.getString(R.string.menu_edit_details))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onRenewClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_renew_button")
                ) {
                    Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.getString(R.string.menu_mark_renewed), maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onToggleActiveClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_toggle_active_button")
                ) {
                    Icon(
                        if (subscription.isActive) Icons.Default.PauseCircleOutline
                        else Icons.Default.PlayCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (subscription.isActive) strings.getString(R.string.menu_pause)
                        else strings.getString(R.string.menu_resume),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDeleteClick,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_delete_button")
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.getString(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}
