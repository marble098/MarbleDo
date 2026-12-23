package com.marbledo.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.marbledo.core.designsystem.IosChip
import com.marbledo.core.designsystem.iosBleed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.formatClock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Common times of day offered as one-tap chips. "Anytime" is handled separately. */
internal val schedulePresetTimes: List<LocalTime> = listOf(
    LocalTime.of(8, 0),
    LocalTime.of(12, 0),
    LocalTime.of(18, 0),
    LocalTime.of(21, 0),
)

/** Day offsets stay relative to today so the chips never go stale while a sheet is open. */
internal val schedulePresetDays: List<Pair<Int, Long>> = listOf(
    R.string.tasks_today to 0L,
    R.string.tasks_tomorrow to 1L,
    // "Ten days from now" is the phrase the smart parser understands, so the chip speaks the same
    // language as the text field.
    R.string.tasks_date_in_ten_days to 10L,
    R.string.tasks_date_next_week to 7L,
    R.string.tasks_date_next_month to 30L,
)

/**
 * One-tap date and time chips shared by the quick-add and editor sheets. The first chip in each row clears
 * or anytime-selects; the rest pick a relative day or a common hour.
 */
@Composable
internal fun ScheduleQuickChips(
    schedule: TaskSchedule,
    zone: ZoneId,
    numeralMode: NumeralMode,
    onPickDate: (LocalDate) -> Unit,
    onPickTime: (LocalTime?) -> Unit,
    onClear: () -> Unit,
    /** "فردا همین زمان": tomorrow, keeping the clock it is now. */
    onPickTomorrowSameTime: (() -> Unit)? = null,
) {
    val hasSchedule = !schedule.isEmpty
    LazyRow(
        modifier = Modifier.iosBleed(),
        contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        item {
            IosChip(
                selected = !hasSchedule,
                onClick = onClear,
                label = { Text(stringResource(R.string.tasks_date_none)) },
            )
        }
        if (onPickTomorrowSameTime != null) {
            item {
                val sameTime = LocalTime.now(zone).withSecond(0).withNano(0)
                IosChip(
                    selected = schedule.date == LocalDate.now(zone).plusDays(1) && schedule.time == sameTime,
                    onClick = onPickTomorrowSameTime,
                    label = { Text(stringResource(R.string.tasks_tomorrow_same_time)) },
                )
            }
        }
        items(schedulePresetDays) { (labelRes, dayOffset) ->
            val target = LocalDate.now(zone).plusDays(dayOffset)
            IosChip(
                selected = schedule.date == target,
                onClick = { onPickDate(target) },
                label = { Text(stringResource(labelRes)) },
            )
        }
    }
    LazyRow(
        modifier = Modifier.iosBleed(),
        contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        item {
            IosChip(
                // No hour is "anytime" also while there is no day yet: a row of choices always shows its answer.
                selected = schedule.time == null,
                onClick = { if (hasSchedule) onPickTime(null) },
                label = { Text(stringResource(R.string.tasks_anytime)) },
            )
        }
        items(schedulePresetTimes) { preset ->
            IosChip(
                selected = schedule.time == preset,
                onClick = { onPickTime(preset) },
                label = { Text(TextNormalizer.formatDigits(formatClock(preset), numeralMode)) },
            )
        }
    }
}
