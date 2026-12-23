package com.marbledo.feature.calendar

import androidx.compose.foundation.layout.PaddingValues
import com.marbledo.core.designsystem.iosBleed
import com.marbledo.core.designsystem.IosSectionHeader
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleContrast
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer

/**
 * Occasion Bloom — a compact, scannable horizontal ribbon of the month's occasions.
 * Each occasion is a pill ("petal") coloured by its category; holidays are outlined in the error
 * colour. Tapping a petal selects that day and opens its plan sheet, so the strip is an
 * interactive index of the month rather than a tall block pushing the calendar grid down.
 *
 * The strip is direction-neutral: a LazyRow already lays out right-to-left in RTL, and the caller's
 * chronological order is preserved. It ends with real trailing padding so the last petal is never
 * sliced in half at the screen edge (docs/UI_REFRESH.md, V-7).
 */
@Composable
fun OccasionBloomStrip(
    monthOccasions: List<Pair<Int, Occasion>>,
    languageTag: String,
    onOccasionClick: (Int, Occasion) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    if (monthOccasions.isEmpty()) return
    val numeralMode = LocalNumeralMode.current
    val holidayCount = monthOccasions.count { it.second.isHoliday }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        IosSectionHeader(
            TextNormalizer.formatDigits(stringResource(R.string.calendar_bloom_title, monthOccasions.size), numeralMode),
        ) {
            if (holidayCount > 0) {
                Text(
                    TextNormalizer.formatDigits(stringResource(R.string.calendar_holidays_count, holidayCount), numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        LazyRow(
            modifier = Modifier.iosBleed(),
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
            contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
        ) {
            items(monthOccasions.take(24), key = { "${it.first}-${it.second.id}" }) { (day, occasion) ->
                BloomPetal(
                    day = day,
                    occasion = occasion,
                    languageTag = languageTag,
                    numeralMode = numeralMode,
                    onClick = { onOccasionClick(day, occasion) },
                )
            }
            if (monthOccasions.size > 24) {
                item(key = "bloom-more") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                TextNormalizer.formatDigits("+${monthOccasions.size - 24}", numeralMode),
                                style = MarbleTextStyles.metaLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

private val HOLIDAY_DISC = Color(0xFFD70015)

/**
 * One occasion pill: the day numeral in a category disc and the title. The title is allowed two
 * lines inside a wider pill, so ordinary occasion names no longer end in "…".
 */
@Composable
private fun BloomPetal(
    day: Int,
    occasion: Occasion,
    languageTag: String,
    numeralMode: NumeralMode,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accent = categoryColor(occasion.category)
    val isHoliday = occasion.isHoliday
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 104.dp, max = 220.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(start = MarbleSpacing.sm, end = MarbleSpacing.lg).padding(vertical = MarbleSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        // The night error is a pale red that needs dark ink; a holiday is a red disc with white on it
        // in both themes.
        val disc = if (isHoliday) HOLIDAY_DISC else accent
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(disc),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                TextNormalizer.formatDigits(day.toString(), numeralMode),
                style = MarbleTextStyles.microLabel,
                fontWeight = FontWeight.Bold,
                // The disc is a semantic colour, so it can be light or dark depending on the
                // theme (the night error is a pale red). White ink disappeared on those; the
                // numeral picks whichever of the two inks actually reads on the disc.
                color = Color(MarbleContrast.bestInk(disc.toArgb())),
                textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            occasion.title(languageTag),
            style = MarbleTextStyles.metaLabel,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = colors.onSurface,
            modifier = Modifier.widthIn(max = 152.dp),
        )
    }
}

/**
 * The compact dot strip under a day number. One dot per category, at most three in total, and a
 * filled dot on the leading edge when the day has tasks. The previous version drew up to four
 * dots in two sizes, which read as a row of grey dashes — "…" — under almost every day
 * (docs/UI_REFRESH.md, V-6).
 */
@Composable
fun EnhancedDayBloomDot(
    occasions: List<Occasion>,
    modifier: Modifier = Modifier,
    taskCount: Int = 0,
    maxDots: Int = 3,
) {
    if (occasions.isEmpty() && taskCount <= 0) return
    val colors = MaterialTheme.colorScheme
    val slots = maxDots.coerceAtLeast(1)
    // Distinct category colours only: two occasions of the same kind are one dot, not two, and a
    // day with tasks gives the first slot to the task marker.
    val accents = occasions
        .map { if (it.isHoliday) colors.error else categoryColor(it.category) }
        .distinct()
        .take(if (taskCount > 0) (slots - 1).coerceAtLeast(0) else slots)
    Row(
        modifier.height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (taskCount > 0) {
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
        accents.forEach { color ->
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
