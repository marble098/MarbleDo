package com.marbledo.feature.tasks

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleBoxBorder
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.TaskPriority
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.formatClock
import java.time.Instant
import java.time.ZoneId

/** Colour a task starts with. Tasks that keep it use the theme's primary colour instead of this fixed violet. */
const val DEFAULT_TASK_COLOR_ARGB = 0xFF6E61D8L

/**
 * Colour used for a priority across rows, chips and rails.
 *
 * "High" is the one priority without a Material role, so it carries a light/dark pair chosen for
 * legibility instead of one hard-coded amber that read as ~3:1 on the light themes
 * (docs/UI_COUNCIL_REVIEW.md, DS-4). The pair is the same one the occasion categories use.
 */
@Composable
fun priorityColor(priority: TaskPriority): Color {
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (priority) {
        TaskPriority.LOW -> MaterialTheme.colorScheme.tertiary
        TaskPriority.NORMAL -> MaterialTheme.colorScheme.primary
        TaskPriority.HIGH -> if (darkSurface) Color(0xFFE3B65C) else Color(0xFF8A5A12)
        TaskPriority.URGENT -> MaterialTheme.colorScheme.error
    }
}

@Composable
fun priorityLabel(priority: TaskPriority): String = when (priority) {
    TaskPriority.LOW -> stringResource(R.string.tasks_priority_low)
    TaskPriority.NORMAL -> stringResource(R.string.tasks_priority_normal)
    TaskPriority.HIGH -> stringResource(R.string.tasks_priority_high)
    TaskPriority.URGENT -> stringResource(R.string.tasks_priority_urgent)
}

@Composable
fun repeatLabel(frequency: com.marbledo.domain.model.RepeatFrequency): String = when (frequency) {
    com.marbledo.domain.model.RepeatFrequency.NONE -> stringResource(R.string.tasks_repeat_none)
    com.marbledo.domain.model.RepeatFrequency.DAILY -> stringResource(R.string.tasks_repeat_daily)
    com.marbledo.domain.model.RepeatFrequency.WEEKLY -> stringResource(R.string.tasks_repeat_weekly)
    com.marbledo.domain.model.RepeatFrequency.MONTHLY -> stringResource(R.string.tasks_repeat_monthly)
    com.marbledo.domain.model.RepeatFrequency.YEARLY -> stringResource(R.string.tasks_repeat_yearly)
    com.marbledo.domain.model.RepeatFrequency.CUSTOM -> stringResource(R.string.tasks_repeat)
}

/** Compact due label for rows: the Persian date, plus the time unless the task is all-day. */
@Composable
fun localizedTaskDateTime(epochMillis: Long, allDay: Boolean): String {
    val locales = LocalConfiguration.current.locales
    val locale = if (!locales.isEmpty) locales[0] else java.util.Locale.forLanguageTag("fa")
    val languageTag = if (locale.language == "fa") "fa" else "en"
    val numeralMode = LocalNumeralMode.current
    return remember(epochMillis, allDay, languageTag, numeralMode) {
        val zone = ZoneId.systemDefault()
        val date = PersianDateUtils.fullDate(epochMillis, languageTag, numeralMode, zone)
        if (allDay) {
            date
        } else {
            val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
            "$date · ${TextNormalizer.formatDigits(formatClock(time), numeralMode)}"
        }
    }
}

@Composable
fun localizedTaskDate(epochMillis: Long): String {
    val locales = LocalConfiguration.current.locales
    val locale = if (!locales.isEmpty) locales[0] else java.util.Locale.forLanguageTag("fa")
    val numeralMode = LocalNumeralMode.current
    return remember(epochMillis, locale, numeralMode) { TaskDateLabels.tripleDate(epochMillis, locale, numeralMode) }
}

@Composable
fun SectionHeader(title: String, count: Int? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MarbleTextStyles.sectionTitle,
            modifier = Modifier.semantics { heading() },
        )
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    TextNormalizer.formatDigits(count.toString(), LocalNumeralMode.current),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                    style = MarbleTextStyles.metaLabel,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/**
 * Task row used by the dashboard: priority rail, inline completion, countdown switch and a menu
 * with pin/archive/delete. Long-press toggles multi-selection.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskRowCard(
    task: Task,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenCountdown: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onToggleCountdown: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    val railColor = priorityColor(task.priority)
    val accentColor = if (task.colorArgb == DEFAULT_TASK_COLOR_ARGB) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(task.colorArgb.toInt())
    }
    val hasCountdown = task.dueAtEpochMillis != null && task.countdownEnabled
    val numeralMode = LocalNumeralMode.current
    val zone = remember { ZoneId.systemDefault() }
    val nowMillis = System.currentTimeMillis()
    val overdue = taskIsOverdue(task.isCompleted, task.isArchived, task.dueAtEpochMillis, task.isAllDay, nowMillis, zone)
    val dueLabel = task.dueAtEpochMillis?.let { localizedTaskDateTime(it, task.isAllDay) }
    // Swipe the card across to complete it (or back to reopen): the check peeks in from behind.
    val layoutDirection = LocalLayoutDirection.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 120.dp.toPx() }
    var dragging by remember { mutableStateOf(false) }
    var swipeTarget by remember { mutableFloatStateOf(0f) }
    // One gesture must produce exactly one completion; without this, the remaining drag events
    // kept re-crossing the threshold and toggled the task again and again.
    var toggledDuringDrag by remember { mutableStateOf(false) }
    val swipeOffset by animateFloatAsState(
        targetValue = if (dragging) swipeTarget else 0f,
        // While the finger is down the card must track it exactly; springing here made it lag.
        animationSpec = if (dragging) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "taskSwipeOffset",
    )
    // Modifier.offset(x) mirrors x in RTL, so negate in RTL to keep card motion locked to finger direction.
    val visualOffsetPx = if (layoutDirection == LayoutDirection.Rtl) -swipeOffset else swipeOffset
    val swipeOffsetDp = with(density) { visualOffsetPx.toDp() }
    Box(modifier = modifier.fillMaxWidth()) {
        if (kotlin.math.abs(swipeOffset) > 0.5f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.tasks_swipe_complete),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.tasks_swipe_complete),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = swipeOffsetDp)
                .pointerInput(task.id, task.isCompleted) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            toggledDuringDrag = false
                        },
                        onDragEnd = {
                            dragging = false
                            toggledDuringDrag = false
                            swipeTarget = 0f
                        },
                        onDragCancel = {
                            dragging = false
                            toggledDuringDrag = false
                            swipeTarget = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            if (toggledDuringDrag) return@detectHorizontalDragGestures
                            val next = swipeTarget + dragAmount
                            swipeTarget = next.coerceIn(-swipeThreshold - 24f, swipeThreshold + 24f)
                            if (kotlin.math.abs(swipeTarget) >= swipeThreshold) {
                                toggledDuringDrag = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle()
                                dragging = false
                                swipeTarget = 0f
                            }
                        },
                    )
                }
                // A role, not a bare clickable: TalkBack has to say "button" for the row, and the
                // long-press has to stay discoverable (docs/UI_COUNCIL_REVIEW.md, D-4).
                .combinedClickable(onClick = onEdit, onLongClick = onLongPress, role = Role.Button),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MarbleBoxBorder(MaterialTheme.colorScheme.surfaceContainerLow)),
            colors = CardDefaults.cardColors(
                containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(railColor),
            )
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = accentColor),
                modifier = Modifier.align(Alignment.CenterVertically).semantics { contentDescription = task.title },
            )
            Column(
                Modifier.weight(1f).align(Alignment.CenterVertically).padding(vertical = 12.dp, horizontal = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.title,
                        style = MarbleTextStyles.itemTitle,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (task.isPinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.tasks_pinned),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 5.dp).size(15.dp),
                        )
                    }
                    if (task.recurrence != null) {
                        Icon(
                            Icons.Outlined.Repeat,
                            contentDescription = stringResource(R.string.tasks_repeat),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(start = 5.dp).size(14.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // A quiet mark instead of a second 48dp button: the row had three trailing
                    // controls, which left the title about half the width it deserved.
                    if (hasCountdown) {
                        Icon(
                            Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.tasks_countdown_on),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 4.dp).size(13.dp),
                        )
                    }
                    Text(
                        text = dueLabel?.let { stringResource(R.string.tasks_due_at, it) }
                            ?: stringResource(R.string.tasks_no_due_date),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val checklistTotal = task.checklist.count { it.text.isNotBlank() }
                val checklistDone = task.checklist.count { it.isDone && it.text.isNotBlank() }
                if (task.category.isNotBlank() || task.tags.isNotEmpty() || checklistTotal > 0 || task.focusMinutes > 0) {
                    val labels = listOfNotNull(
                        task.category.takeIf { it.isNotBlank() },
                        task.tags.joinToString(" · ").takeIf { task.tags.isNotEmpty() },
                        TextNormalizer.formatDigits(
                            stringResource(R.string.tasks_checklist_progress, checklistDone, checklistTotal),
                            numeralMode,
                        ).takeIf { checklistTotal > 0 },
                        TextNormalizer.formatDigits(
                            stringResource(R.string.tasks_focus_badge, task.focusMinutes),
                            numeralMode,
                        ).takeIf { task.focusMinutes > 0 },
                    )
                    Text(
                        labels.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.align(Alignment.CenterVertically)) {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.tasks_more))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.tasks_edit_title)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.tasks_open_countdown)) },
                        leadingIcon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                        enabled = task.dueAtEpochMillis != null,
                        onClick = { menuExpanded = false; onOpenCountdown() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (hasCountdown) R.string.tasks_countdown_off else R.string.tasks_countdown_on)) },
                        leadingIcon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                        enabled = task.dueAtEpochMillis != null,
                        onClick = { menuExpanded = false; onToggleCountdown() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (task.isPinned) R.string.tasks_unpin else R.string.tasks_pin)) },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        onClick = { menuExpanded = false; onPin() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (task.isArchived) R.string.tasks_unarchive else R.string.tasks_archive)) },
                        leadingIcon = {
                            Icon(
                                if (task.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null,
                            )
                        },
                        onClick = { menuExpanded = false; onArchive() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.tasks_delete)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
    }
}

/** Compact chip used across the quick-add sheet and the editor. */
@Composable
fun LabelChip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

/** Row of nothing-state hints used when a list is empty. */
@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
