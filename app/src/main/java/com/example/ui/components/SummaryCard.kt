package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SignalGreenDark
import com.example.ui.theme.SignalGreenLight
import com.example.ui.viewmodel.CategorySpend
import com.example.util.appStrings
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryCard(
    totalAnnualAmount: Double,
    monthlyAverageAmount: Double,
    baseCurrencyCode: String,
    activeCount: Int,
    upcomingCount7Days: Int,
    overdueCount: Int = 0,
    categoryBreakdowns: List<CategorySpend>,
    onCurrencyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val isDark = isSystemInDarkTheme()
    val symbol = CurrencyManager.getSymbol(baseCurrencyCode)

    val safeAnnual = if (totalAnnualAmount.isFinite() && totalAnnualAmount >= 0.0) totalAnnualAmount else 0.0
    val safeMonthly = if (monthlyAverageAmount.isFinite() && monthlyAverageAmount >= 0.0) monthlyAverageAmount else 0.0

    val animatedAnnual by animateFloatAsState(
        targetValue = safeAnnual.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "annual_total_roll"
    )
    val animatedMonthly by animateFloatAsState(
        targetValue = safeMonthly.toFloat(),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "monthly_avg_roll"
    )

    val formattedAnnual = String.format(Locale.US, "%,.2f", animatedAnnual.toDouble())
    val formattedMonthly = String.format(Locale.US, "%,.2f", animatedMonthly.toDouble())
    val finalAnnualLen = String.format(Locale.US, "%,.2f", safeAnnual).length

    val annualFontSize = when {
        finalAnnualLen >= 13 -> 28.sp
        finalAnnualLen >= 10 -> 34.sp
        else -> 42.sp
    }

    val attentionTotal = upcomingCount7Days + overdueCount
    val attentionLabel = if (overdueCount > 0) {
        strings.getString(R.string.summary_due_overdue)
    } else {
        strings.getString(R.string.summary_due_7d)
    }
    val attentionValue = when {
        overdueCount > 0 && upcomingCount7Days > 0 ->
            strings.getString(R.string.summary_due_and_overdue, upcomingCount7Days, overdueCount)
        overdueCount > 0 ->
            strings.getString(R.string.summary_overdue_count, overdueCount)
        upcomingCount7Days > 0 ->
            strings.getString(R.string.summary_due_count, upcomingCount7Days)
        else -> strings.getString(R.string.summary_none_due)
    }
    val clearColor = if (isDark) SignalGreenDark else SignalGreenLight

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("summary_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.getString(R.string.summary_annual_total),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = onCurrencyClick,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("currency_switch_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$baseCurrencyCode · $symbol",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = strings.getString(R.string.cd_switch_currency),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = symbol,
                    fontFamily = DisplayFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp, end = 4.dp)
                )
                Text(
                    text = formattedAnnual,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = annualFontSize,
                        lineHeight = annualFontSize * 1.08f,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = strings.getString(R.string.summary_per_year),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 7.dp, start = 4.dp),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = strings.getString(R.string.summary_monthly_avg),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$symbol$formattedMonthly",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(0.8f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.getString(R.string.summary_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = strings.getString(R.string.summary_active_count, activeCount),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier.weight(1.1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = attentionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = attentionValue,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = if (attentionTotal > 0) MaterialTheme.colorScheme.error else clearColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (categoryBreakdowns.isNotEmpty()) {
                val fallbackColor = MaterialTheme.colorScheme.onSurface
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    categoryBreakdowns.forEach { item ->
                        val color = remember(item.colorHex, fallbackColor) {
                            runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }
                                .getOrDefault(fallbackColor)
                        }
                        Box(
                            modifier = Modifier
                                .weight(item.percentage.coerceAtLeast(0.03f))
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(color)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categoryBreakdowns.take(4).forEach { item ->
                        val color = remember(item.colorHex, fallbackColor) {
                            runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }
                                .getOrDefault(fallbackColor)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${strings.categoryLabel(item.category)} ${(item.percentage * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
