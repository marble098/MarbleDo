package com.marble098.marbledo

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.MarbleBox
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
    MarbleBox(padding = 12.dp, gap = 10.dp) {
        Text(stringResource(R.string.horizon_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(TextNormalizer.formatDigits(stringResource(R.string.horizon_hint, ordered.size), settings.numeralMode), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = includeOverdue, onClick = { includeOverdue = !includeOverdue; scope.launch { listState.scrollToItem(0) } }, label = { Text(stringResource(R.string.horizon_include_overdue)) }) }
            item { FilterChip(selected = reverse, onClick = { reverse = !reverse; scope.launch { listState.scrollToItem(0) } }, label = { Text(stringResource(R.string.horizon_reverse)) }) }
            if (ordered.isNotEmpty()) item { TextButton(onClick = { scope.launch { listState.scrollToItem(nearest) } }) { Text(stringResource(R.string.horizon_nearest)) } }
        }
        if (ordered.isEmpty()) {
            Text(stringResource(R.string.horizon_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ordered, key = { it.id }) { task ->
                    val due = requireNotNull(task.dueAtEpochMillis)
                    val date = Instant.ofEpochMilli(due).atZone(zone)
                    val remaining = remainingLabel(task, now, zone, settings)
                    val stickerLabel = stringResource(R.string.horizon_sticker)
                    Column(Modifier.width(216.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant))
                            Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(12.dp)) {}
                        }
                        Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceContainerHigh) {
                            Column(Modifier.fillMaxWidth().heightIn(min = 190.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(onClick = { stickerTaskId = task.id }, shape = MaterialTheme.shapes.medium, color = colors.primaryContainer, modifier = Modifier.size(56.dp).semantics { contentDescription = stickerLabel }) {
                                        Box(contentAlignment = Alignment.Center) { Text(task.timelineEmoji.takeIf { it in timelineStickers } ?: defaultSticker(task), style = MaterialTheme.typography.headlineMedium) }
                                    }
                                    Text(remaining, color = colors.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                }
                                Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(PersianDateUtils.fullDateWithWeekday(due, settings.languageTag, settings.numeralMode, zone), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                Text(if (task.isAllDay) stringResource(R.string.horizon_all_day) else TextNormalizer.formatDigits(date.format(DateTimeFormatter.ofPattern("HH:mm")), settings.numeralMode), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                                TextButton(onClick = { onEdit(task) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.horizon_edit)) }
                            }
                        }
                    }
                }
            }
        }
    }
    val target = tasks.firstOrNull { it.id == stickerTaskId }
    if (target != null) {
        AlertDialog(onDismissRequest = { stickerTaskId = null }, title = { Text(stringResource(R.string.horizon_sticker)) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                timelineStickers.chunked(4).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        group.forEach { emoji ->
                            Surface(onClick = { onEmoji(target, emoji); stickerTaskId = null }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium, color = if (target.timelineEmoji == emoji) colors.primaryContainer else colors.surfaceContainerHigh) {
                                Box(contentAlignment = Alignment.Center) { Text(emoji, style = MaterialTheme.typography.titleLarge) }
                            }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { onEmoji(target, ""); stickerTaskId = null }) { Text(stringResource(R.string.horizon_reset)) } }, dismissButton = { TextButton(onClick = { stickerTaskId = null }) { Text(stringResource(android.R.string.cancel)) } })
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
    MarbleBox(padding = 12.dp, gap = 8.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.near_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(TextNormalizer.formatDigits(stringResource(R.string.near_window, days), settings.numeralMode), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            TextButton(onClick = { configure = !configure }) { Text(stringResource(R.string.near_customize)) }
        }
        if (configure) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(7, 14, 21, 30)) { d -> FilterChip(selected = days == d, onClick = { days = d; prefs.edit().putInt("days", d).apply(); expanded = false }, label = { Text(TextNormalizer.formatDigits(stringResource(R.string.horizon_days, d.toLong()), settings.numeralMode)) }) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("all" to R.string.near_all, "iran" to R.string.near_iran, "global" to R.string.near_global)) { (key, label) -> FilterChip(selected = region == key, onClick = { region = key; prefs.edit().putString("scope", key).apply(); expanded = false }, label = { Text(stringResource(label)) }) }
                item { FilterChip(selected = important, onClick = { important = !important; prefs.edit().putBoolean("important", important).apply(); expanded = false }, label = { Text(stringResource(R.string.near_important)) }) }
            }
        }
        if (rows.isEmpty()) Text(stringResource(R.string.near_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        val displayed = if (expanded) rows else rows.take(3)
        displayed.forEachIndexed { i, item ->
            if (i > 0) HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = MaterialTheme.shapes.medium, color = if (item.occasion.isHoliday) colors.tertiaryContainer else colors.secondaryContainer) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Text(if (item.isFavorite) "⭐" else if (item.occasion.isHoliday) "🎉" else if (item.occasion.category == OccasionCategory.INTERNATIONAL) "🌍" else "📅") }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.occasion.title(settings.languageTag), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(PersianDateUtils.fullDateWithWeekday(item.epochMillis, settings.languageTag, settings.numeralMode, zone), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (item.occasion.calendar == OccasionCalendar.LUNAR) Text(stringResource(R.string.near_lunar_note), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Text(TextNormalizer.formatDigits(if (item.daysUntil == 0L) stringResource(R.string.horizon_today) else stringResource(R.string.horizon_days, item.daysUntil), settings.numeralMode), style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
        }
        if (rows.size > 3) TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) { Text(if (expanded) stringResource(R.string.near_less) else TextNormalizer.formatDigits(stringResource(R.string.near_more, rows.size), settings.numeralMode)) }
        TextButton(onClick = onOpenCalendar, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.near_calendar)) }
    }
}
