package com.marble098.marbledo

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.BarChart
import com.marbledo.core.designsystem.iosFill
import com.marbledo.core.designsystem.IosChevron
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosAlert
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.PlanningInsights
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.PersianDateUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun WeeklyWorkloadCard(
    tasks: List<Task>,
    now: Instant,
    zone: ZoneId,
    languageTag: String,
    onOpenTask: (Task) -> Unit,
    onAdd: (LocalDate) -> Unit,
    onOpenReview: () -> Unit = {},
) {
    val numeralMode = LocalNumeralMode.current
    val today = remember(now, zone) { now.atZone(zone).toLocalDate() }
    val review = remember(tasks, today, zone) {
        PlanningInsights.week(tasks, today.atStartOfDay(zone).toInstant(), zone)
    }
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var showBacklog by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    fun digits(text: String) = TextNormalizer.formatDigits(text, numeralMode)
    val busiest = review.days.maxOfOrNull { it.open + it.completed }?.coerceAtLeast(1) ?: 1
    IosGroup(header = stringResource(R.string.weekly_title), footer = stringResource(R.string.weekly_hint)) {
        Text(
            digits(stringResource(R.string.weekly_summary, review.scheduledOpen, review.overdue, review.unscheduled)),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = IosMetrics.inset).padding(top = MarbleSpacing.lg),
        )
        // The week as a bar chart, the way Screen Time draws it: a column per day, done under open.
        Row(Modifier.fillMaxWidth().padding(horizontal = MarbleSpacing.sm, vertical = MarbleSpacing.sm)) {
            review.days.forEach { day ->
                val epoch = remember(day.date, zone) { day.date.atStartOfDay(zone).toInstant().toEpochMilli() }
                val persian = remember(epoch, zone) { PersianDateUtils.of(epoch, zone) }
                val spoken = listOf(
                    PersianDateUtils.weekdayName(persian.weekdayIndex, languageTag),
                    "${persian.day} ${PersianDateUtils.monthName(persian.month, languageTag)}",
                    stringResource(R.string.weekly_day_open, day.open),
                    stringResource(R.string.weekly_day_done, day.completed),
                ).joinToString(" · ")
                WorkloadColumn(
                    open = day.open,
                    completed = day.completed,
                    busiest = busiest,
                    weekday = PersianDateUtils.weekdayShort(persian.weekdayIndex, languageTag),
                    day = digits(persian.day.toString()),
                    count = digits(day.open.toString()),
                    isToday = day.date == today,
                    description = digits(spoken),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedDateIso = day.date.toString(); showBacklog = false },
                )
            }
        }
        if (review.overdue + review.unscheduled > 0) {
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.weekly_backlog),
                icon = Icons.Outlined.ErrorOutline,
                iconColor = if (review.overdue > 0) IosColors.Red else IosColors.Gray,
                value = digits((review.overdue + review.unscheduled).toString()),
                chevron = true,
                onClick = { showBacklog = true; selectedDateIso = null },
            )
        }
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosRow(
            title = stringResource(R.string.review_title),
            icon = Icons.Outlined.BarChart,
            iconColor = IosColors.Indigo,
            chevron = true,
            onClick = onOpenReview,
        )
    }
    val selectedDate = selectedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    if (selectedDate != null || showBacklog) {
        val rows = tasks.filter { task ->
            if (task.isArchived) false else {
                val dueMillis = task.dueAtEpochMillis
                val date = dueMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                if (showBacklog) !task.isCompleted && (date == null ||
                    if (task.isAllDay) date < today else (dueMillis ?: Long.MAX_VALUE) < now.toEpochMilli())
                else date == selectedDate
            }
        }.sortedWith(compareBy({ it.isCompleted }, { it.dueAtEpochMillis ?: Long.MAX_VALUE }, { it.id }))
        fun close() { selectedDateIso = null; showBacklog = false }
        IosAlert(
            onDismissRequest = ::close,
            title = {
                Text(
                    if (showBacklog || selectedDate == null) {
                        stringResource(R.string.weekly_backlog)
                    } else {
                        PersianDateUtils.fullDateWithWeekday(selectedDate.atStartOfDay(zone).toInstant().toEpochMilli(), languageTag, numeralMode, zone)
                    },
                )
            },
            text = {
                if (rows.isEmpty()) {
                    Text(stringResource(R.string.weekly_empty), color = colors.onSurfaceVariant)
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        itemsIndexed(rows, key = { _, task -> task.id }) { index, task ->
                            Column {
                                if (index > 0) IosSeparator(startInset = 0.dp, endInset = 0.dp)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { close(); onOpenTask(task) }
                                        .heightIn(min = 48.dp)
                                        .padding(vertical = MarbleSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.bodyLarge)
                                        if (task.isCompleted) {
                                            Text(stringResource(R.string.weekly_task_done), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                    IosChevron()
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (selectedDate != null) {
                    IosTextButton(onClick = { close(); onAdd(selectedDate) }) { Text(stringResource(R.string.weekly_add)) }
                }
            },
            dismissButton = { IosTextButton(onClick = ::close) { Text(stringResource(R.string.settings_close)) } },
        )
    }
}

/** One day of the chart. The whole column is the button, so a day with nothing in it can be opened too. */
@Composable
private fun WorkloadColumn(
    open: Int,
    completed: Int,
    busiest: Int,
    weekday: String,
    day: String,
    count: String,
    isToday: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(vertical = MarbleSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
    ) {
        Column(
            Modifier.height(CHART_HEIGHT + 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (open > 0) Text(count, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Column(
                Modifier.padding(top = 2.dp).width(18.dp).clip(RoundedCornerShape(6.dp)),
            ) {
                if (open + completed == 0) {
                    Box(Modifier.fillMaxWidth().height(4.dp).background(iosFill()))
                } else {
                    Box(Modifier.fillMaxWidth().height(CHART_HEIGHT * (open.toFloat() / busiest)).background(IosColors.Blue))
                    Box(Modifier.fillMaxWidth().height(CHART_HEIGHT * (completed.toFloat() / busiest)).background(IosColors.Green))
                }
            }
        }
        Text(
            weekday,
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
        )
        Box(
            Modifier.defaultMinSize(28.dp, 28.dp).clip(CircleShape).background(if (isToday) colors.primary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day,
                style = MaterialTheme.typography.labelMedium,
                color = if (isToday) colors.onPrimary else colors.onSurface,
                maxLines = 1,
            )
        }
    }
}

private val CHART_HEIGHT = 96.dp
