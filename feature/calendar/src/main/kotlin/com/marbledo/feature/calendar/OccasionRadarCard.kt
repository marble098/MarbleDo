package com.marbledo.feature.calendar

import androidx.compose.ui.res.pluralStringResource
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosExpandChevron
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.TextNormalizer
import java.time.ZoneId

/**
 * Offline suggestions for occasions that are close enough to plan for: one Settings row that
 * unfolds into its filters and up to four occasions.
 */
@Composable
fun OccasionRadarCard(
    index: OccasionIndex,
    years: List<Int>,
    nowMillis: Long,
    tasks: List<Task>,
    favoriteIds: Set<String>,
    languageTag: String,
    onOpen: (OccasionRecommendation) -> Unit,
    modifier: Modifier = Modifier,
) {
    var horizon by rememberSaveable { mutableIntStateOf(30) }
    var includePlanned by rememberSaveable { mutableStateOf(false) }
    // Suggestions are a secondary block: on Home they start folded to a single line and only
    // unfold their filters and rows on request, so the page keeps a calm rhythm (V-3).
    var expanded by rememberSaveable { mutableStateOf(false) }
    val numeral = LocalNumeralMode.current
    val zone = ZoneId.systemDefault()
    val recommendations = remember(index, years, nowMillis, tasks, favoriteIds, horizon, includePlanned, zone) {
        val upcoming = OccasionPlanner.upcoming(index, years, nowMillis, favoriteIds, false, Int.MAX_VALUE, zone)
        OccasionIntelligence.recommendations(upcoming, tasks, zone, horizon, Int.MAX_VALUE)
            .filter { includePlanned || !it.alreadyPlanned }.take(4)
    }
    val stateLabel = stringResource(if (expanded) R.string.calendar_state_expanded else R.string.calendar_state_collapsed)
    IosGroup(modifier) {
        IosRow(
            title = stringResource(R.string.radar_title),
            subtitle = if (expanded) {
                stringResource(R.string.radar_hint)
            } else {
                TextNormalizer.formatDigits(stringResource(R.string.radar_collapsed_summary, recommendations.size), numeral)
            },
            icon = Icons.Outlined.AutoAwesome,
            iconColor = IosColors.Purple,
            modifier = Modifier.semantics { stateDescription = stateLabel },
            onClick = { expanded = !expanded },
            trailing = { IosExpandChevron(expanded) },
        )
        if (expanded) {
            IosSeparator()
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                contentPadding = PaddingValues(horizontal = IosMetrics.inset, vertical = MarbleSpacing.sm),
            ) {
                listOf(7, 30, 90).forEach { days ->
                    item {
                        IosChip(
                            selected = horizon == days,
                            onClick = { horizon = days },
                            label = {
                                Text(TextNormalizer.formatDigits(stringResource(R.string.radar_horizon, days), numeral))
                            },
                        )
                    }
                }
                item {
                    IosChip(
                        selected = includePlanned,
                        onClick = { includePlanned = !includePlanned },
                        label = { Text(stringResource(R.string.radar_include_planned)) },
                    )
                }
            }
            if (recommendations.isEmpty()) {
                Text(
                    stringResource(R.string.radar_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                )
            }
            recommendations.forEach { recommendation ->
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                RadarRow(
                    recommendation = recommendation,
                    languageTag = languageTag,
                    numeral = numeral,
                    onClick = { onOpen(recommendation) },
                )
            }
        }
    }
}

@Composable
private fun RadarRow(
    recommendation: OccasionRecommendation,
    languageTag: String,
    numeral: NumeralMode,
    onClick: () -> Unit,
) {
    val upcoming = recommendation.upcoming
    val preparation = if (recommendation.alreadyPlanned) {
        stringResource(R.string.radar_planned)
    } else {
        pluralStringResource(R.plurals.radar_prepare, recommendation.preparationDays, recommendation.preparationDays)
    }
    IosRow(
        title = upcoming.occasion.title(languageTag),
        subtitle = TextNormalizer.formatDigits("${stringResource(reasonLabel(recommendation.reason))} · $preparation", numeral),
        icon = occasionIcon(upcoming.occasion.category),
        iconColor = occasionTile(upcoming.occasion.category, upcoming.occasion.isHoliday),
        value = TextNormalizer.formatDigits(stringResource(R.string.radar_days_short, upcoming.daysUntil.toInt()), numeral),
        chevron = true,
        onClick = onClick,
    )
}

private fun reasonLabel(reason: OccasionRecommendationReason): Int = when (reason) {
    OccasionRecommendationReason.FAVORITE -> R.string.radar_reason_favorite
    OccasionRecommendationReason.TODAY -> R.string.radar_reason_today
    OccasionRecommendationReason.APPROACHING -> R.string.radar_reason_soon
    OccasionRecommendationReason.HOLIDAY -> R.string.radar_reason_holiday
    OccasionRecommendationReason.DISCOVER -> R.string.radar_reason_discover
}
