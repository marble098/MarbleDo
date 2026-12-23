package com.marble098.marbledo

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Add
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.DayAgendaPlanner
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.PersianDateUtils
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Suggestions remain drafts until the user confirms them in the normal task editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayAgendaSheet(
    tasks: List<Task>,
    now: Instant,
    settings: AppSettings,
    onDraft: (Task) -> Unit,
    onOpenTask: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var duration by rememberSaveable { mutableIntStateOf(25) }
    var startHour by rememberSaveable { mutableIntStateOf(9) }
    var endHour by rememberSaveable { mutableIntStateOf(18) }
    val date = now.atZone(zone).toLocalDate().plusDays(dayOffset.toLong())
    val plan = remember(tasks, date, now, zone, duration, startHour, endHour) {
        DayAgendaPlanner.plan(tasks, date, now, zone, duration, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0))
    }
    fun digits(text: String) = TextNormalizer.formatDigits(text, settings.numeralMode)
    fun time(instant: Instant) = digits(instant.atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")))
    val newTaskTitle = stringResource(R.string.agenda_new_task)
    val colors = MaterialTheme.colorScheme
    IosSheet(onDismissRequest = onDismiss) {
        IosSheetHeader(
            title = stringResource(R.string.agenda_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.agenda_close)) } },
        )
        IosSheetBody {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                (0..6).forEach { offset ->
                    item {
                        val day = now.atZone(zone).toLocalDate().plusDays(offset.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
                        val persian = PersianDateUtils.of(day, zone)
                        val label = "${PersianDateUtils.weekdayName(persian.weekdayIndex, settings.languageTag)} ${persian.day} ${PersianDateUtils.monthName(persian.month, settings.languageTag)}"
                        IosChip(dayOffset == offset, { dayOffset = offset }, label = { Text(digits(label)) })
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                IosSectionHeader(stringResource(R.string.agenda_duration))
                IosSegmentedControl(
                    options = DURATIONS.map { digits(stringResource(R.string.agenda_minutes, it)) },
                    selectedIndex = DURATIONS.indexOf(duration),
                    onSelect = { duration = DURATIONS[it] },
                )
                IosSectionHeader(stringResource(R.string.agenda_work_window), Modifier.padding(top = MarbleSpacing.sm))
                IosSegmentedControl(
                    options = WINDOWS.map { (start, end) -> digits("\u2066$start:00 – $end:00\u2069") },
                    selectedIndex = WINDOWS.indexOf(startHour to endHour),
                    onSelect = { startHour = WINDOWS[it].first; endHour = WINDOWS[it].second },
                )
            }
            IosGroup(
                header = stringResource(R.string.agenda_free_slots),
                footer = digits(stringResource(R.string.agenda_summary, plan.estimatedMinutes, plan.allDayTasks.size, plan.conflicts.size)),
            ) {
                if (plan.freeSlots.isEmpty()) {
                    Text(
                        stringResource(R.string.agenda_no_slots),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(IosMetrics.inset),
                    )
                }
                plan.freeSlots.forEachIndexed { index, slot ->
                    if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                    IosRow(
                        // Isolated left to right, so the hours keep their order in a Persian line.
                        title = "\u2066${time(slot.start)} – ${time(slot.end)}\u2069",
                        subtitle = stringResource(R.string.agenda_use_slot),
                        icon = Icons.Outlined.Add,
                        iconColor = IosColors.Green,
                        onClick = {
                            onDraft(Task(title = newTaskTitle, dueAtEpochMillis = slot.end.toEpochMilli(), focusMinutes = duration,
                                countdownEnabled = false, countdownTheme = settings.countdownTheme))
                            onDismiss()
                        },
                    )
                }
            }
            if (plan.conflicts.isNotEmpty()) {
                IosGroup(header = stringResource(R.string.agenda_conflicts), footer = stringResource(R.string.agenda_edit_conflict)) {
                    plan.conflicts.take(5).forEachIndexed { index, conflict ->
                        if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                        IosRow(
                            title = conflict.first.title,
                            subtitle = conflict.second.title,
                            icon = Icons.Outlined.ErrorOutline,
                            iconColor = IosColors.Red,
                            chevron = true,
                            onClick = { onOpenTask(conflict.first); onDismiss() },
                        )
                    }
                }
            }
            if (plan.allDayTasks.isNotEmpty()) {
                IosGroup(header = stringResource(R.string.agenda_all_day)) {
                    plan.allDayTasks.take(8).forEachIndexed { index, task ->
                        if (index > 0) IosSeparator()
                        IosRow(title = task.title, chevron = true, onClick = { onOpenTask(task); onDismiss() })
                    }
                }
            }
            IosSectionFooter(stringResource(R.string.agenda_assumptions))
        }
    }
}

private val DURATIONS = listOf(15, 25, 45, 60, 90)
private val WINDOWS = listOf(8 to 17, 9 to 18, 10 to 20)
