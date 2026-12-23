package com.marbledo.feature.habits

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.PaddingValues
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosIconTile
import com.marbledo.core.designsystem.IosAlert
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.HabitKind
import com.marbledo.domain.model.HabitTheme
import com.marbledo.domain.model.HabitTracking
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.HabitAnalytics
import com.marbledo.domain.util.HabitDay
import com.marbledo.domain.util.HabitDayState
import com.marbledo.domain.util.HabitStats
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Everything known about one habit: where it stands today, the shape of its last months, the
 * milestone it is walking towards, and the coaching that fits what actually happened — not a
 * generic pep talk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailSheet(
    habit: Habit,
    entries: List<HabitEntry>,
    stats: HabitStats,
    today: LocalDate,
    weekStartsSaturday: Boolean,
    languageTag: String,
    onEdit: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val numeralMode = LocalNumeralMode.current
    val darkMode = habitDarkMode()
    val palette = habitPagePalette(HabitTheme.from(habit.themeId), darkMode)
    val heat = remember(habit.id, entries, today, weekStartsSaturday) {
        HabitAnalytics.heatmap(habit, entries, today, weeks = 12, weekStartsSaturday = weekStartsSaturday)
    }
    val week = remember(heat) { heat.takeLast(7) }
    val recent = remember(heat) { heat.filter { !it.date.isAfter(today) }.takeLast(14).reversed() }
    val insights = remember(habit, stats) { HabitAnalytics.insights(habit, stats) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var confirmDelete by rememberSaveable(habit.id) { mutableStateOf(false) }

    IosSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        IosSheetHeader(
            title = habit.name,
            subtitle = habitPhaseLabel(stats.phase),
            modifier = Modifier.padding(horizontal = 8.dp),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.habit_close)) } },
            trailing = { IosTextButton(onClick = onEdit) { Text(stringResource(R.string.habit_edit_short), fontWeight = FontWeight.SemiBold) } },
        )
        IosSheetBody {
            IosGroup(footer = habitPhaseHint(stats.phase)) {
                val run = if (habit.kind == HabitKind.QUIT) stats.cleanDays else stats.currentStreak
                Row(
                    Modifier.fillMaxWidth().padding(IosMetrics.inset),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HabitRing(progress = stats.score / 100f, palette = palette, modifier = Modifier.size(84.dp), strokeWidth = 8.dp) {
                        Text(habit.icon, fontSize = 30.sp)
                    }
                    HabitStatTile(
                        label = stringResource(if (habit.kind == HabitKind.QUIT) R.string.habit_stat_clean else R.string.habit_stat_streak),
                        value = habitNumber(run, numeralMode),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        emphasize = true,
                    )
                    HabitStatTile(
                        label = stringResource(R.string.habit_stat_score),
                        value = habitNumber(stats.score, numeralMode),
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }
                IosSeparator()
                IosRow(title = stringResource(R.string.habit_stat_longest), value = habitNumber(stats.longestStreak, numeralMode))
                IosSeparator()
                IosRow(
                    title = stringResource(R.string.habit_stat_rate),
                    value = habitPercent((stats.completionRate * 100).roundToInt(), numeralMode),
                )
                IosSeparator()
                if (habit.kind == HabitKind.QUIT) {
                    IosRow(title = stringResource(R.string.habit_stat_slips), value = habitNumber(stats.slips, numeralMode))
                } else {
                    IosRow(
                        title = stringResource(R.string.habit_stat_total),
                        value = habitNumber(if (habit.tracking == HabitTracking.COUNT) stats.totalValue else stats.totalDone, numeralMode),
                    )
                }
            }

            IosGroup(header = stringResource(R.string.habit_history_title)) {
                Column(Modifier.fillMaxWidth().padding(IosMetrics.inset), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HabitWeekStrip(week, palette, languageTag)
                    HabitHeatmap(days = heat, palette = palette, weeks = 12)
                    HeatLegend(palette)
                }
                recent.take(7).forEach { day ->
                    IosSeparator()
                    RecentDayRow(day, palette, numeralMode, languageTag)
                }
            }

            IosGroup(
                header = stringResource(R.string.habit_milestones_title),
                footer = stats.nextMilestone?.let {
                    stringResource(R.string.habit_milestone_remaining, habitNumber(stats.daysToNextMilestone, numeralMode))
                },
                contentPadding = PaddingValues(IosMetrics.inset),
            ) {
                HabitMilestoneRail(stats = stats, palette = palette, numeralMode = numeralMode)
            }

            if (insights.isNotEmpty()) {
                IosGroup(header = stringResource(R.string.habit_insights_title)) {
                    insights.forEachIndexed { index, insight ->
                        if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
                        ) {
                            IosIconTile(Icons.Outlined.Lightbulb, IosColors.Yellow)
                            Text(
                                habitInsightText(habit, insight, numeralMode),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            val reasons = listOf(
                R.string.habit_field_cue to habit.cue,
                R.string.habit_field_identity to habit.identity,
                R.string.habit_field_why to habit.why,
            ).filter { it.second.isNotBlank() }
            if (reasons.isNotEmpty()) {
                IosGroup(header = stringResource(R.string.habit_field_why)) {
                    reasons.forEachIndexed { index, (label, value) ->
                        if (index > 0) IosSeparator()
                        Column(Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 10.dp)) {
                            Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            IosGroup {
                IosRow(
                    title = stringResource(if (habit.isArchived) R.string.habit_unarchive else R.string.habit_archive),
                    icon = if (habit.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                    iconColor = IosColors.Indigo,
                    onClick = {
                        onArchive(!habit.isArchived)
                        onDismiss()
                    },
                )
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                IosRow(
                    title = stringResource(R.string.habit_delete),
                    titleColor = MaterialTheme.colorScheme.error,
                    icon = Icons.Outlined.Delete,
                    iconColor = IosColors.Red,
                    onClick = { confirmDelete = true },
                )
            }
        }
    }
    if (confirmDelete) HabitDeleteAlert(habit.name, onDelete = onDelete, onDismiss = { confirmDelete = false })
}

/** Deleting takes the whole history with it, so it always asks, from the page and from the editor. */
@Composable
internal fun HabitDeleteAlert(name: String, onDelete: () -> Unit, onDismiss: () -> Unit) {
    IosAlert(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.habit_delete_confirm_title)) },
        text = { Text(stringResource(R.string.habit_delete_confirm_body, name)) },
        confirmButton = {
            IosTextButton(
                onClick = { onDismiss(); onDelete() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.habit_delete), fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.habit_cancel)) } },
    )
}

/** The five shades of the heatmap between "less" and "more". */
@Composable
private fun HeatLegend(palette: HabitPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.habit_heatmap_legend_less), style = MaterialTheme.typography.labelSmall, color = palette.muted)
        palette.heat.forEach { shade ->
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(shade))
        }
        Text(stringResource(R.string.habit_heatmap_legend_more), style = MaterialTheme.typography.labelSmall, color = palette.muted)
    }
}

@Composable
private fun RecentDayRow(
    day: HabitDay,
    palette: HabitPalette,
    numeralMode: NumeralMode,
    languageTag: String,
) {
    val dayOfMonth = remember(day.date, languageTag) {
        if (languageTag == "fa") {
            val cal = android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
            cal.timeInMillis = day.date.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            cal.get(android.icu.util.Calendar.DAY_OF_MONTH)
        } else {
            day.date.dayOfMonth
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    when (day.state) {
                        HabitDayState.DONE -> palette.accent
                        HabitDayState.PARTIAL -> palette.accent.copy(alpha = 0.45f)
                        HabitDayState.MISSED -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                        HabitDayState.TODAY -> palette.accent.copy(alpha = 0.25f)
                        else -> palette.track
                    },
                ),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            "${weekdayName(day.date.dayOfWeek.value, languageTag)} ${habitNumber(dayOfMonth, numeralMode)}",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            habitDayStateLabel(day.state),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The palette a habit's own detail screen draws with, resolved once per habit. */
@Composable
internal fun habitPaletteFor(habit: Habit): HabitPalette =
    habitPagePalette(HabitTheme.from(habit.themeId), habitDarkMode())
