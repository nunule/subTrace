package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyManager
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSubTrackColors
import com.example.ui.viewmodel.CategorySpend
import com.example.ui.viewmodel.SummaryPeriod
import com.example.util.appStrings
import java.util.Locale

@Composable
fun SummaryCard(
    totalAnnualAmount: Double,
    monthlyAverageAmount: Double,
    baseCurrencyCode: String,
    activeCount: Int,
    upcomingCount7Days: Int,
    overdueCount: Int = 0,
    categoryBreakdowns: List<CategorySpend>,
    selectedPeriod: SummaryPeriod = SummaryPeriod.YEARLY,
    onPeriodChange: (SummaryPeriod) -> Unit = {},
    showCategoryBreakdown: Boolean = true,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val isDark = LocalIsDarkTheme.current
    val subTrackColors = LocalSubTrackColors.current
    val largeFont = isLargeFontScale()

    val symbol = remember(baseCurrencyCode) { CurrencyManager.getSymbol(baseCurrencyCode) }

    val safeAnnual = if (totalAnnualAmount.isFinite() && totalAnnualAmount >= 0.0) totalAnnualAmount else 0.0
    val safeMonthly = if (monthlyAverageAmount.isFinite() && monthlyAverageAmount >= 0.0) monthlyAverageAmount else 0.0

    val isYearly = selectedPeriod == SummaryPeriod.YEARLY
    val safeHero = if (isYearly) safeAnnual else safeMonthly
    val safeSecondary = if (isYearly) safeMonthly else safeAnnual

    val heroLabel = if (isYearly) {
        strings.getString(R.string.summary_annual_total)
    } else {
        strings.getString(R.string.summary_monthly_total)
    }
    val heroUnit = if (isYearly) {
        strings.getString(R.string.summary_per_year)
    } else {
        strings.getString(R.string.summary_per_month)
    }
    val secondaryLabel = if (isYearly) {
        strings.getString(R.string.summary_monthly_avg)
    } else {
        strings.getString(R.string.summary_annual_avg)
    }

    val formattedTargetHero = remember(safeHero) {
        String.format(Locale.US, "%,.2f", safeHero)
    }
    val formattedTargetSecondary = remember(safeSecondary) {
        String.format(Locale.US, "%,.2f", safeSecondary)
    }
    val finalHeroLen = formattedTargetHero.length

    val heroStyle = when {
        finalHeroLen >= 13 -> MaterialTheme.typography.displaySmall
        finalHeroLen >= 10 -> MaterialTheme.typography.displayMedium
        else -> MaterialTheme.typography.displayLarge
    }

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
    val attentionColor = when {
        overdueCount > 0 -> MaterialTheme.colorScheme.error
        upcomingCount7Days > 0 -> subTrackColors.signalAmber
        else -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("summary_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeading(
                    text = heroLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (largeFont) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                PeriodSegmentedToggle(
                    selectedPeriod = selectedPeriod,
                    onPeriodChange = onPeriodChange
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val heroContentDesc = strings.getString(
                R.string.cd_summary_total_amount,
                heroLabel,
                symbol,
                formattedTargetHero,
                heroUnit.trim()
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = heroContentDesc }
                    .testTag("summary_hero_amount")
            ) {
                Text(
                    text = symbol,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 5.dp, end = 4.dp)
                )
                AnimatedAmountText(
                    targetValue = safeHero,
                    durationMillis = 480,
                    style = heroStyle.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (largeFont) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = heroUnit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp, start = 4.dp),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            val secondaryContentDesc = strings.getString(
                R.string.cd_summary_secondary_amount,
                secondaryLabel,
                symbol,
                formattedTargetSecondary
            )

            if (largeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics { contentDescription = secondaryContentDesc }
                            .testTag("summary_secondary_metric")
                    ) {
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        AnimatedAmountText(
                            targetValue = safeSecondary,
                            durationMillis = 420,
                            prefix = symbol,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = Int.MAX_VALUE
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .testTag("summary_active_metric")
                    ) {
                        Text(
                            text = strings.getString(R.string.summary_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.getString(R.string.summary_active_count, activeCount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .testTag("summary_due_metric")
                    ) {
                        Text(
                            text = attentionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = attentionValue,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = attentionColor
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .clearAndSetSemantics { contentDescription = secondaryContentDesc }
                            .testTag("summary_secondary_metric")
                    ) {
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        AnimatedAmountText(
                            targetValue = safeSecondary,
                            durationMillis = 420,
                            prefix = symbol,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.8f)
                            .semantics(mergeDescendants = true) {}
                            .testTag("summary_active_metric"),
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
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .semantics(mergeDescendants = true) {}
                            .testTag("summary_due_metric"),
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
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = attentionColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (showCategoryBreakdown && categoryBreakdowns.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                CategoryBreakdownSection(categoryBreakdowns = categoryBreakdowns)
            }
        }
    }
}

@Composable
private fun PeriodSegmentedToggle(
    selectedPeriod: SummaryPeriod,
    onPeriodChange: (SummaryPeriod) -> Unit
) {
    val strings = appStrings()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .selectableGroup()
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                SummaryPeriod.MONTHLY to R.string.summary_period_monthly,
                SummaryPeriod.YEARLY to R.string.summary_period_yearly
            ).forEach { (period, labelRes) ->
                val isSelected = selectedPeriod == period
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onPeriodChange(period) }
                        )
                        .testTag("period_toggle_${period.code}")
                ) {
                    Text(
                        text = strings.getString(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Leaf composable that owns [animateFloatAsState] so animation frames invalidate only this
 * [Text] scope and never recompose sibling static labels or category breakdowns.
 */
@Composable
private fun AnimatedAmountText(
    targetValue: Double,
    durationMillis: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String = "",
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val animated by animateFloatAsState(
        targetValue = targetValue.toFloat(),
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "amount_roll"
    )
    val formatted = String.format(Locale.US, "%,.2f", animated.toDouble())
    Text(
        text = if (prefix.isEmpty()) formatted else "$prefix$formatted",
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBreakdownSection(
    categoryBreakdowns: List<CategorySpend>,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val fallbackColor = MaterialTheme.colorScheme.onSurface
    var expanded by rememberSaveable { mutableStateOf(false) }

    val chartSummary = remember(categoryBreakdowns, strings) {
        val parts = categoryBreakdowns.joinToString(", ") { item ->
            strings.getString(
                R.string.cd_category_chart_item,
                strings.categoryLabel(item.category),
                (item.percentage * 100).toInt()
            )
        }
        strings.getString(R.string.cd_category_chart, parts)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clearAndSetSemantics { contentDescription = chartSummary }
                .testTag("category_breakdown_bar"),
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
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val visibleItems = if (expanded) categoryBreakdowns else categoryBreakdowns.take(4)

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            visibleItems.forEach { item ->
                val color = remember(item.colorHex, fallbackColor) {
                    runCatching { Color(android.graphics.Color.parseColor(item.colorHex)) }
                        .getOrDefault(fallbackColor)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) {}
                ) {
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
                        maxLines = 1
                    )
                }
            }
        }

        if (categoryBreakdowns.size > 4) {
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_category_legend_button")
            ) {
                Text(
                    text = if (expanded) {
                        strings.getString(R.string.action_show_less_categories)
                    } else {
                        strings.getString(R.string.action_show_all_categories, categoryBreakdowns.size)
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
