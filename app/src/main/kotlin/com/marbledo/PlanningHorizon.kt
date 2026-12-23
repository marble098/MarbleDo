package com.marble098.marbledo

import com.marbledo.feature.calendar.occasionTile
import com.marbledo.feature.calendar.occasionIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.iosFill
import com.marbledo.core.designsystem.IosExpandChevron
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosAlert
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosMotion
import com.marbledo.core.designsystem.iosBleed
import androidx.compose.animation.AnimatedVisibility
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.OccasionCulture
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.TaskPriority
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionCalendar
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.OccasionPlanner
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.UpcomingOccasion
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private val timelineStickers = listOf("📌", "🎯", "💼", "📚", "🎓", "🏃", "💪", "❤️", "🎂", "🎉", "✈️", "🛒", "💰", "🏡", "🌱", "💡", "🩺", "☕", "🎨", "🎵", "📝", "🚀", "⭐", "⏳")

internal fun timelineTasks(tasks: List<Task>, now: Long, includeOverdue: Boolean, reverse: Boolean, zone: ZoneId): List<Task> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val ordered = tasks.filter { task ->
        val due = task.dueAtEpochMillis ?: return@filter false
        !task.isArchived && !task.isCompleted && (includeOverdue || if (task.isAllDay) {
            !Instant.ofEpochMilli(due).atZone(zone).toLocalDate().isBefore(today)
        } else due >= now)
    }.sortedWith(compareBy<Task> { it.dueAtEpochMillis }.thenBy { it.id })
    return if (reverse) ordered.asReversed() else ordered
}

private fun defaultSticker(task: Task): String = when (task.priority) {
    TaskPriority.URGENT -> "🔥"
    TaskPriority.HIGH -> "🎯"
    TaskPriority.LOW -> "🌱"
    TaskPriority.NORMAL -> if (task.countdownEnabled) "⏳" else "📌"
}

@Composable
private fun remainingLabel(task: Task, now: Long, zone: ZoneId, settings: AppSettings): String {
    val due = requireNotNull(task.dueAtEpochMillis)
    val date = Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(today, date)
    val text = when {
        task.isAllDay && days == 0L -> stringResource(R.string.horizon_today)
        task.isAllDay && days < 0L -> stringResource(R.string.horizon_overdue)
        !task.isAllDay && due < now -> stringResource(R.string.horizon_overdue)
        task.isAllDay && days > 0L -> stringResource(R.string.horizon_days, days)
        due - now >= 86_400_000L -> stringResource(R.string.horizon_days_hours, (due - now) / 86_400_000L, (due - now) / 3_600_000L % 24)
        due - now >= 3_600_000L -> stringResource(R.string.horizon_hours, (due - now) / 3_600_000L)
        due - now >= 60_000L -> stringResource(R.string.horizon_minutes, (due - now) / 60_000L)
        else -> stringResource(R.string.horizon_now)
    }
    return TextNormalizer.formatDigits(text, settings.numeralMode)
}

@Composable
internal fun ScheduleTimeline(
    tasks: List<Task>, now: Long, settings: AppSettings, zone: ZoneId,
    onEdit: (Task) -> Unit, onEmoji: (Task, String) -> Unit,
) {
    var includeOverdue by rememberSaveable { mutableStateOf(false) }
    var reverse by rememberSaveable { mutableStateOf(false) }
    var stickerTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    val ordered = remember(tasks, now, includeOverdue, reverse, zone) { timelineTasks(tasks, now, includeOverdue, reverse, zone) }
    val nearest = ordered.indices.filter { index -> timelineTasks(listOf(ordered[index]), now, false, false, zone).isNotEmpty() }.let { if (reverse) it.lastOrNull() else it.firstOrNull() } ?: if (reverse) 0 else ordered.lastIndex.coerceAtLeast(0)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    fun digits(text: String) = TextNormalizer.formatDigits(text, settings.numeralMode)
    Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        IosSectionHeader(stringResource(R.string.horizon_title))
        LazyRow(
            modifier = Modifier.iosBleed(),
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
            contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
        ) {
            item {
                IosChip(
                    selected = includeOverdue,
                    onClick = { includeOverdue = !includeOverdue; scope.launch { listState.scrollToItem(0) } },
                    label = { Text(stringResource(R.string.horizon_include_overdue)) },
                )
            }
            item {
                IosChip(
                    selected = reverse,
                    onClick = { reverse = !reverse; scope.launch { listState.scrollToItem(0) } },
                    label = { Text(stringResource(R.string.horizon_reverse)) },
                )
            }
            if (ordered.isNotEmpty()) {
                item {
                    IosChip(
                        selected = false,
                        onClick = { scope.launch { listState.scrollToItem(nearest) } },
                        label = { Text(stringResource(R.string.horizon_nearest)) },
                    )
                }
            }
        }
        if (ordered.isEmpty()) {
            IosGroup(contentPadding = PaddingValues(IosMetrics.inset)) {
                Text(stringResource(R.string.horizon_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        } else {
            LazyRow(
                state = listState,
                modifier = Modifier.iosBleed(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
            ) {
                items(ordered, key = { it.id }) { task ->
                    TimelineCard(
                        task = task,
                        remaining = remainingLabel(task, now, zone, settings),
                        overdue = timelineTasks(listOf(task), now, false, false, zone).isEmpty(),
                        settings = settings,
                        zone = zone,
                        onSticker = { stickerTaskId = task.id },
                        onEdit = { onEdit(task) },
                    )
                }
            }
            IosSectionFooter(digits(stringResource(R.string.horizon_hint, ordered.size)))
        }
    }
    val target = tasks.firstOrNull { it.id == stickerTaskId }
    if (target != null) {
        IosAlert(
            onDismissRequest = { stickerTaskId = null },
            title = { Text(stringResource(R.string.horizon_sticker)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                    timelineStickers.chunked(6).forEach { group ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                            group.forEach { emoji ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(if (target.timelineEmoji == emoji) colors.primaryContainer else iosFill())
                                        .clickable(role = Role.Button) { onEmoji(target, emoji); stickerTaskId = null },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { IosTextButton(onClick = { onEmoji(target, ""); stickerTaskId = null }) { Text(stringResource(R.string.horizon_reset)) } },
            dismissButton = { IosTextButton(onClick = { stickerTaskId = null }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}

/** One stop on the task timeline: its sticker, how long is left, the title and the date. */
@Composable
private fun TimelineCard(
    task: Task,
    remaining: String,
    overdue: Boolean,
    settings: AppSettings,
    zone: ZoneId,
    onSticker: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val due = requireNotNull(task.dueAtEpochMillis)
    val stickerLabel = stringResource(R.string.horizon_sticker)
    val clock = if (task.isAllDay) {
        stringResource(R.string.horizon_all_day)
    } else {
        TextNormalizer.formatDigits(Instant.ofEpochMilli(due).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")), settings.numeralMode)
    }
    Column(
        Modifier
            .width(212.dp)
            .heightIn(min = 156.dp)
            .clip(RoundedCornerShape(IosMetrics.groupRadius))
            .background(colors.surface)
            .clickable(onClickLabel = stringResource(R.string.horizon_edit), role = Role.Button, onClick = onEdit)
            .padding(IosMetrics.inset),
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iosFill())
                    .clickable(role = Role.Button, onClick = onSticker)
                    .semantics { contentDescription = stickerLabel },
                contentAlignment = Alignment.Center,
            ) {
                Text(task.timelineEmoji.takeIf { it in timelineStickers } ?: defaultSticker(task), style = MaterialTheme.typography.titleLarge)
            }
            Text(
                remaining,
                color = if (overdue) colors.error else colors.primary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        Text(task.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            "${PersianDateUtils.fullDateWithWeekday(due, settings.languageTag, settings.numeralMode, zone)} · $clock",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

internal fun nearOccasions(rows: List<UpcomingOccasion>, days: Int, scope: String, important: Boolean): List<UpcomingOccasion> = rows.filter { item ->
    val event = item.occasion
    item.daysUntil in 0L..days.toLong() && when (scope) {
        "iran" -> OccasionCulture.IRANIAN in event.cultures
        "global" -> OccasionCulture.GLOBAL in event.cultures || event.category == OccasionCategory.INTERNATIONAL
        else -> true
    } && (!important || item.isFavorite || event.isHoliday || event.category in setOf(OccasionCategory.NATIONAL, OccasionCategory.INTERNATIONAL, OccasionCategory.OFFICIAL))
}

@Composable
internal fun ComingEventsCard(index: OccasionIndex, year: Int, today: Long, favorites: Set<String>, settings: AppSettings, zone: ZoneId, onOpenCalendar: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("planning_horizon", Context.MODE_PRIVATE) }
    var days by remember { mutableStateOf(prefs.getInt("days", 14).coerceIn(1, 30)) }
    var region by remember { mutableStateOf(prefs.getString("scope", "all") ?: "all") }
    var important by remember { mutableStateOf(prefs.getBoolean("important", true)) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var configure by rememberSaveable { mutableStateOf(false) }
    val rows = remember(index, year, today, favorites, zone, days, region, important) {
        nearOccasions(OccasionPlanner.upcoming(index, listOf(year, year + 1), today, favorites, false, Int.MAX_VALUE, zone), days, region, important)
    }
    val colors = MaterialTheme.colorScheme
    fun digits(text: String) = TextNormalizer.formatDigits(text, settings.numeralMode)
    // Said once under the list, not under the name of every lunar occasion in it.
    val shown = if (expanded) rows else rows.take(NEAR_PREVIEW)
    val lunar = shown.any { it.occasion.calendar == OccasionCalendar.LUNAR }
    val window = digits(stringResource(R.string.near_window, days))
    IosGroup(
        header = stringResource(R.string.near_title),
        footer = if (lunar) "$window. ${stringResource(R.string.near_lunar_note)}" else window,
        headerTrailing = {
            Text(
                stringResource(R.string.near_customize),
                style = MaterialTheme.typography.titleSmall,
                color = colors.primary,
                modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { configure = !configure }.padding(vertical = MarbleSpacing.sm),
            )
        },
    ) {
        AnimatedVisibility(visible = configure, enter = IosMotion.unfold(), exit = IosMotion.fold()) { Column {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                contentPadding = PaddingValues(start = IosMetrics.inset, end = IosMetrics.inset, top = MarbleSpacing.md),
            ) {
                items(listOf(7, 14, 21, 30)) { option ->
                    IosChip(
                        selected = days == option,
                        onClick = { days = option; prefs.edit().putInt("days", option).apply(); expanded = false },
                        label = { Text(digits(stringResource(R.string.horizon_days, option.toLong()))) },
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                contentPadding = PaddingValues(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
            ) {
                items(listOf("all" to R.string.near_all, "iran" to R.string.near_iran, "global" to R.string.near_global)) { (key, label) ->
                    IosChip(
                        selected = region == key,
                        onClick = { region = key; prefs.edit().putString("scope", key).apply(); expanded = false },
                        label = { Text(stringResource(label)) },
                    )
                }
                item {
                    IosChip(
                        selected = important,
                        onClick = { important = !important; prefs.edit().putBoolean("important", important).apply(); expanded = false },
                        label = { Text(stringResource(R.string.near_important)) },
                    )
                }
            }
            IosSeparator()
        } }
        if (rows.isEmpty()) {
            Text(
                stringResource(R.string.near_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(IosMetrics.inset),
            )
        }
        @Composable
        fun occasion(index: Int, item: UpcomingOccasion) {
            if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = item.occasion.title(settings.languageTag),
                subtitle = PersianDateUtils.fullDateWithWeekday(item.epochMillis, settings.languageTag, settings.numeralMode, zone),
                icon = if (item.isFavorite) Icons.Outlined.Star else occasionIcon(item.occasion.category),
                iconColor = if (item.isFavorite) IosColors.Yellow else occasionTile(item.occasion.category, item.occasion.isHoliday),
                value = digits(if (item.daysUntil == 0L) stringResource(R.string.horizon_today) else stringResource(R.string.horizon_days, item.daysUntil)),
            )
        }
        rows.take(NEAR_PREVIEW).forEachIndexed { index, item -> occasion(index, item) }
        AnimatedVisibility(visible = expanded, enter = IosMotion.unfold(), exit = IosMotion.fold()) {
            Column { rows.drop(NEAR_PREVIEW).forEachIndexed { index, item -> occasion(NEAR_PREVIEW + index, item) } }
        }
        IosSeparator()
        if (rows.size > NEAR_PREVIEW) {
            IosRow(
                title = if (expanded) stringResource(R.string.near_less) else digits(stringResource(R.string.near_more, rows.size)),
                titleColor = colors.primary,
                onClick = { expanded = !expanded },
                trailing = { IosExpandChevron(expanded) },
            )
            IosSeparator()
        }
        IosRow(title = stringResource(R.string.near_calendar), titleColor = colors.primary, onClick = onOpenCalendar)
    }
}

/** Occasions shown before the reader asks for the whole window. */
private const val NEAR_PREVIEW = 3
