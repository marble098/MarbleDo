package com.marbledo.feature.tasks

import androidx.compose.foundation.layout.PaddingValues
import com.marbledo.core.designsystem.iosBleed
import com.marbledo.core.designsystem.IosIconButton
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.selection.toggleable
import com.marbledo.core.designsystem.IosGrayButton
import com.marbledo.core.designsystem.IosFilledButton
import com.marbledo.core.designsystem.IosSwitchRow
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.MarbleContrast
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.ChecklistItem
import com.marbledo.domain.model.RecurrenceRule
import com.marbledo.domain.model.RepeatCalendar
import com.marbledo.domain.model.RepeatFrequency
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.TaskPriority
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.SchedulePickerDialog
import com.marbledo.feature.calendar.SchedulePickerField
import com.marbledo.feature.calendar.SchedulePickerMode
import com.marbledo.feature.calendar.formatScheduleSummary
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/** Colours a task can be marked with. The first entry is the default. */
private val taskColorOptions: List<Long> = listOf(
    0xFF6E61D8L,
    0xFF2E9E7AL,
    0xFF3F88C5L,
    0xFFDB8C27L,
    0xFFD9534FL,
    0xFF8E6CC9L,
    0xFF5A6B7AL,
)

/**
 * Full editor for an existing task. Schedule is chosen with the shared picker and one-tap chips, and the sheet
 * also covers the checklist, link, attachment, focus time, colour, repeat rule and countdown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    task: Task,
    categories: List<String>,
    languageTag: String,
    weekStartsSaturday: Boolean,
    pickerCalendar: CalendarDisplayMode,
    onPickerCalendarChange: (CalendarDisplayMode) -> Unit,
    onAddCategory: (String) -> Unit,
    onSave: (Task) -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit,
    onUnarchive: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    countdownThemePicker: @Composable (selectedThemeId: String, onSelect: (String) -> Unit) -> Unit = { _, _ -> },
    countdownThemeLabel: @Composable (themeId: String) -> String = { it },
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val taskKey = if (task.id != 0L) task.id.toString() else "draft:${task.title}:${task.dueAtEpochMillis}"
    val initialSchedule = remember(taskKey) { scheduleOf(task.dueAtEpochMillis, task.isAllDay, zone) }

    var title by rememberSaveable(taskKey) { mutableStateOf(task.title) }
    var dateIso by rememberSaveable(taskKey) { mutableStateOf(initialSchedule.date?.toString()) }
    var timeIso by rememberSaveable(taskKey) { mutableStateOf(initialSchedule.time?.toString()) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var description by rememberSaveable(taskKey) { mutableStateOf(task.description) }
    var tags by rememberSaveable(taskKey) { mutableStateOf(task.tags.joinToString(", ")) }
    var project by rememberSaveable(taskKey) { mutableStateOf(task.project) }
    var category by rememberSaveable(taskKey) { mutableStateOf(task.category) }
    var priority by rememberSaveable(taskKey) { mutableStateOf(task.priority) }
    var frequency by rememberSaveable(taskKey) { mutableStateOf(task.recurrence?.frequency ?: RepeatFrequency.NONE) }
    var persianRepeat by rememberSaveable(taskKey) { mutableStateOf(task.recurrence?.calendar == RepeatCalendar.PERSIAN) }
    var countdownEnabled by rememberSaveable(taskKey) { mutableStateOf(task.countdownEnabled) }
    var themeId by rememberSaveable(taskKey) { mutableStateOf(task.countdownTheme) }
    var link by rememberSaveable(taskKey) { mutableStateOf(task.link.orEmpty()) }
    var attachment by rememberSaveable(taskKey) { mutableStateOf(task.attachmentUri) }
    var focusText by rememberSaveable(taskKey) { mutableStateOf(if (task.focusMinutes > 0) task.focusMinutes.toString() else "") }
    var colorArgb by rememberSaveable(taskKey) { mutableStateOf(task.colorArgb) }
    val checklist = rememberSaveable(taskKey, saver = checklistSaver) { task.checklist.toMutableStateList() }
    var showCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var categoryDraft by rememberSaveable { mutableStateOf("") }

    val availableCategories = remember(categories) { categories.map { it.trim() }.filter { it.isNotBlank() }.distinct() }
    val schedule = TaskSchedule(dateIso?.let(::parseIsoDate), timeIso?.let(::parseIsoTime))
    val dueMillis = schedule.toDueMillis(zone, LocalDate.now(zone))
    val pickedDate = schedule.date ?: LocalDate.now(zone)
    val scheduleText = if (schedule.isEmpty) {
        stringResource(R.string.tasks_date_none)
    } else {
        formatScheduleSummary(pickedDate, schedule.time, pickerCalendar, languageTag, numeralMode, zone)
    }
    val linkValid = link.isBlank() || isWebLink(link)
    val focusMinutes = focusText.toIntOrNull()?.coerceIn(0, 1440) ?: 0
    val canSave = title.isNotBlank() && linkValid

    fun pickDate(date: LocalDate) {
        dateIso = date.toString()
    }

    fun pickTime(time: LocalTime?) {
        timeIso = time?.toString()
        if (dateIso == null) dateIso = defaultDateFor(time, ZonedDateTime.now(zone)).toString()
    }

    fun clearSchedule() {
        dateIso = null
        timeIso = null
    }

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            // Keep read access across restarts when the provider allows it; the file still opens without it.
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            attachment = uri.toString()
        }
    }

    IosSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = modifier.imePadding()) {
        IosSheetHeader(
            title = stringResource(R.string.tasks_edit_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
        )
        Column(Modifier.fillMaxWidth()) {
            // The form scrolls, but Save and Cancel remain reachable with a keyboard open.
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MarbleSpacing.lg)
                    .padding(top = MarbleSpacing.sm, bottom = MarbleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
            ) {
                IosGroup {
                    IosTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.tasks_task_title_hint)) },
                        singleLine = true,
                        isError = title.isBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IosSeparator()
                    IosTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(stringResource(R.string.tasks_notes_hint)) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SheetSection(stringResource(R.string.tasks_when)) {
                    SchedulePickerField(
                        label = stringResource(R.string.tasks_schedule_field),
                        value = scheduleText,
                        onClick = { showPicker = true },
                    )
                    ScheduleQuickChips(
                        schedule = schedule,
                        zone = zone,
                        numeralMode = numeralMode,
                        onPickDate = { pickDate(it) },
                        onPickTime = { pickTime(it) },
                        onClear = { clearSchedule() },
                        onPickTomorrowSameTime = {
                            pickDate(LocalDate.now(zone).plusDays(1))
                            pickTime(LocalTime.now(zone).withSecond(0).withNano(0))
                        },
                    )
                }

                SheetSection(stringResource(R.string.tasks_repeat)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                    ) {
                        // A repeat with its own interval came from the text parser; it stays listed
                        // while the task has it, so opening the editor does not look like a change.
                        RepeatFrequency.entries.filter { it != RepeatFrequency.CUSTOM || frequency == it }.forEach { option ->
                            IosChip(selected = frequency == option, onClick = { frequency = option }, label = { Text(repeatLabel(option)) })
                        }
                    }
                    if (frequency == RepeatFrequency.MONTHLY || frequency == RepeatFrequency.YEARLY) {
                        IosGroup {
                            IosSwitchRow(
                                title = stringResource(R.string.tasks_repeat_persian_monthly),
                                checked = persianRepeat,
                                onCheckedChange = { persianRepeat = it },
                            )
                        }
                    }
                    if (frequency != RepeatFrequency.NONE && schedule.isEmpty) {
                        Text(
                            stringResource(R.string.tasks_repeat_needs_date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = IosMetrics.inset),
                        )
                    }
                }

                SheetSection(stringResource(R.string.tasks_priority)) {
                    IosSegmentedControl(
                        options = TaskPriority.entries.map { priorityLabel(it) },
                        selectedIndex = priority.ordinal,
                        onSelect = { priority = TaskPriority.entries[it] },
                    )
                }

                SheetSection(stringResource(R.string.tasks_category)) {
                    CategoryChips(
                        // The task keeps a category that has since been removed from Settings.
                        categories = (availableCategories + category).filter { it.isNotBlank() }.distinct(),
                        selected = category,
                        onSelect = { category = it },
                        onCreate = { categoryDraft = ""; showCategoryDialog = true },
                    )
                }

                IosGroup(header = stringResource(R.string.tasks_checklist)) {
                    checklist.forEachIndexed { index, item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = MarbleSpacing.xs)) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .toggleable(value = item.isDone, role = Role.Checkbox) { checked -> checklist[index] = item.copy(isDone = checked) }
                                    .semantics { contentDescription = item.text },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (item.isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (item.isDone) IosColors.Green else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            IosTextField(
                                value = item.text,
                                onValueChange = { text -> checklist[index] = item.copy(text = text) },
                                placeholder = { Text(stringResource(R.string.tasks_checklist_item_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            IosIconButton(onClick = { checklist.removeAt(index) }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.tasks_checklist_remove),
                                    tint = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                        IosSeparator(startInset = 56.dp)
                    }
                    IosRow(
                        title = stringResource(R.string.tasks_checklist_add),
                        titleColor = MaterialTheme.colorScheme.primary,
                        onClick = { checklist.add(ChecklistItem(id = UUID.randomUUID().toString(), text = "")) },
                    )
                }

                CountdownBlock(
                    enabled = countdownEnabled,
                    hasDate = dueMillis != null,
                    onEnabledChange = { countdownEnabled = it },
                    themeLabel = countdownThemeLabel(themeId),
                    themePicker = { countdownThemePicker(themeId) { selected -> themeId = selected } },
                )

                IosGroup(footer = stringResource(R.string.tasks_focus_help)) {
                    IosTextField(
                        value = TextNormalizer.formatDigits(focusText, numeralMode),
                        onValueChange = { raw -> focusText = TextNormalizer.digitsToLatin(raw).filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.tasks_focus_minutes)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                IosGroup {
                    IosTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text(stringResource(R.string.tasks_tag_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IosSeparator()
                    IosTextField(
                        value = project,
                        onValueChange = { project = it },
                        label = { Text(stringResource(R.string.tasks_project_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IosSeparator()
                    IosTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text(stringResource(R.string.tasks_link_hint)) },
                        placeholder = { Text("https://") },
                        singleLine = true,
                        isError = !linkValid,
                        supportingText = if (linkValid) null else ({ Text(stringResource(R.string.tasks_link_invalid)) }),
                        trailingIcon = {
                            if (linkValid && link.isNotBlank()) {
                                IosIconButton(onClick = { runCatching { uriHandler.openUri(link.trim()) } }) {
                                    Icon(
                                        Icons.Outlined.OpenInNew,
                                        contentDescription = stringResource(R.string.tasks_link_open),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    attachment?.let { uriString ->
                        IosSeparator()
                        IosRow(
                            title = attachmentName(uriString, stringResource(R.string.tasks_attachment_default)),
                            titleMaxLines = 1,
                            icon = Icons.Outlined.AttachFile,
                            iconColor = IosColors.Gray,
                            onClickLabel = stringResource(R.string.tasks_attachment_open),
                            onClick = { openAttachment(context, uriString) },
                            trailing = {
                                IosIconButton(onClick = { attachment = null }) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.tasks_attachment_remove),
                                        tint = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            },
                        )
                    }
                    IosSeparator()
                    IosRow(
                        title = stringResource(if (attachment == null) R.string.tasks_attach_file else R.string.tasks_attach_replace),
                        titleColor = MaterialTheme.colorScheme.primary,
                        onClick = { attachmentPicker.launch(arrayOf("*/*")) },
                    )
                }

                SheetSection(stringResource(R.string.tasks_color)) {
                    LazyRow(
                        // The first dot, not its 48 dp tap area, stands on the margin.
                        modifier = Modifier.iosBleed().selectableGroup(),
                        contentPadding = PaddingValues(horizontal = MarbleSpacing.lg - 7.dp),
                    ) {
                        itemsIndexed(taskColorOptions) { index, option ->
                            val selectedSwatch = colorArgb == option
                            val colorLabel = stringResource(
                                R.string.tasks_color_option,
                                TextNormalizer.formatDigits((index + 1).toString(), numeralMode),
                            )
                            // The 34dp dot is the visual; the tap area is a full 48dp, and the swatch is
                            // one of a set so it is a radio option (docs/UI_COUNCIL_REVIEW.md, D-1 and S-5).
                            Box(
                                Modifier
                                    .size(MarbleSpacing.touchTarget)
                                    .selectable(selected = selectedSwatch, role = Role.RadioButton) { colorArgb = option }
                                    .semantics { contentDescription = colorLabel },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(option.toInt()))
                                        .then(if (selectedSwatch) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selectedSwatch) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = Color(MarbleContrast.bestInk(option)),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (task.id != 0L) {
                    IosGroup {
                        IosRow(
                            title = stringResource(if (task.isArchived) R.string.tasks_unarchive else R.string.tasks_archive),
                            icon = if (task.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            iconColor = IosColors.Indigo,
                            onClick = if (task.isArchived) onUnarchive else onArchive,
                        )
                        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                        IosRow(
                            title = stringResource(R.string.tasks_delete),
                            titleColor = MaterialTheme.colorScheme.error,
                            icon = Icons.Outlined.Delete,
                            iconColor = IosColors.Red,
                            onClick = onDelete,
                        )
                    }
                }
            }
            IosSeparator(startInset = 0.dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.md),
            ) {
                IosGrayButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.tasks_cancel)) }
                IosFilledButton(
                    onClick = {
                        onSave(
                            buildEditedTask(
                                original = task,
                                title = title,
                                description = description,
                                tags = tags,
                                project = project,
                                category = category,
                                priority = priority,
                                frequency = frequency,
                                persianRepeat = persianRepeat,
                                dueAtEpochMillis = dueMillis,
                                isAllDay = schedule.time == null,
                                countdownEnabled = countdownEnabled,
                                themeId = themeId,
                                link = link,
                                attachmentUri = attachment,
                                checklist = checklist.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotBlank() },
                                colorArgb = colorArgb,
                                focusMinutes = focusMinutes,
                                zone = zone,
                            ),
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.tasks_save)) }
            }
        }
    }

    if (showPicker) {
        SchedulePickerDialog(
            title = stringResource(R.string.tasks_schedule_title),
            mode = SchedulePickerMode.DATE_AND_TIME,
            initialDate = schedule.date,
            initialTime = schedule.time,
            languageTag = languageTag,
            numeralMode = numeralMode,
            weekStartsSaturday = weekStartsSaturday,
            calendarMode = pickerCalendar,
            onCalendarModeChange = onPickerCalendarChange,
            onConfirm = { date, time ->
                dateIso = date.toString()
                timeIso = time?.toString()
                showPicker = false
            },
            onDismiss = { showPicker = false },
            onClear = {
                clearSchedule()
                showPicker = false
            },
        )
    }

    if (showCategoryDialog) {
        CategoryNameAlert(
            draft = categoryDraft,
            onDraftChange = { categoryDraft = it },
            onSave = {
                val name = categoryDraft.trim()
                if (name.isNotBlank()) {
                    category = name
                    if (availableCategories.none { TextNormalizer.searchKey(it) == TextNormalizer.searchKey(name) }) onAddCategory(name)
                }
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false },
        )
    }
}

private val checklistSaver: Saver<SnapshotStateList<ChecklistItem>, Any> = listSaver(
    save = { items -> items.map(::encodeChecklistItem) },
    restore = { encoded -> encoded.map(::decodeChecklistItem).toMutableStateList() },
)

private fun encodeChecklistItem(item: ChecklistItem): String =
    listOf(item.id, if (item.isDone) "1" else "0", item.text).joinToString("|")

private fun decodeChecklistItem(encoded: String): ChecklistItem {
    val parts = encoded.split('|', limit = 3)
    return ChecklistItem(
        id = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
        text = parts.getOrNull(2).orEmpty(),
        isDone = parts.getOrNull(1) == "1",
    )
}

private fun parseIsoDate(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()

private fun parseIsoTime(value: String): LocalTime? = runCatching { LocalTime.parse(value) }.getOrNull()

private fun isWebLink(value: String): Boolean {
    val trimmed = value.trim()
    return (trimmed.startsWith("https://") || trimmed.startsWith("http://")) &&
        trimmed.length > "https://".length &&
        trimmed.none(Char::isWhitespace)
}

private fun attachmentName(uriString: String, fallback: String): String =
    runCatching { Uri.parse(uriString).lastPathSegment }.getOrNull()
        ?.substringAfterLast(':')
        ?.substringAfterLast('/')
        ?.takeIf { it.isNotBlank() }
        ?: fallback

private fun openAttachment(context: Context, uriString: String) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setData(Uri.parse(uriString))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, R.string.tasks_attachment_unavailable, Toast.LENGTH_SHORT).show() }
}

/**
 * Repeat rule for the chosen frequency. A Persian-calendar rule is only kept for monthly and yearly repeats,
 * because the recurrence calculator supports the Persian calendar for those two frequencies alone.
 */
private fun buildRecurrence(
    current: RecurrenceRule?,
    frequency: RepeatFrequency,
    persianRepeat: Boolean,
    dueAtEpochMillis: Long?,
    zone: ZoneId,
): RecurrenceRule? {
    if (frequency == RepeatFrequency.NONE || dueAtEpochMillis == null) return null
    val usePersian = persianRepeat && (frequency == RepeatFrequency.MONTHLY || frequency == RepeatFrequency.YEARLY)
    val monthDay = if (usePersian) {
        persianCalendar(android.icu.util.TimeZone.getTimeZone(zone.id))
            .apply { timeInMillis = dueAtEpochMillis }
            .get(android.icu.util.Calendar.DAY_OF_MONTH)
    } else {
        Instant.ofEpochMilli(dueAtEpochMillis).atZone(zone).dayOfMonth
    }
    // Editing the title of an "every two weeks, on Mondays" task must not turn it into "every week":
    // the interval and the weekdays have no control here, so they are carried over.
    val kept = current?.takeIf { it.frequency == frequency } ?: RecurrenceRule(frequency)
    return kept.copy(
        // One weekday only repeats the day of the date, so it follows the date when that moves.
        daysOfWeek = kept.daysOfWeek.takeIf { it.size > 1 }.orEmpty(),
        monthDay = monthDay,
        calendar = if (usePersian) RepeatCalendar.PERSIAN else RepeatCalendar.GREGORIAN,
    )
}

private fun buildEditedTask(
    original: Task,
    title: String,
    description: String,
    tags: String,
    project: String,
    category: String,
    priority: TaskPriority,
    frequency: RepeatFrequency,
    persianRepeat: Boolean,
    dueAtEpochMillis: Long?,
    isAllDay: Boolean,
    countdownEnabled: Boolean,
    themeId: String,
    link: String,
    attachmentUri: String?,
    checklist: List<ChecklistItem>,
    colorArgb: Long,
    focusMinutes: Int,
    zone: ZoneId,
): Task = original.copy(
    title = title.trim(),
    description = description.trim(),
    dueAtEpochMillis = dueAtEpochMillis,
    isAllDay = isAllDay,
    priority = priority,
    tags = tags.split(',', '،', ';', '؛').map(String::trim).filter(String::isNotBlank),
    project = project.trim(),
    category = category.trim(),
    checklist = checklist,
    link = link.trim().takeIf { it.isNotBlank() },
    attachmentUri = attachmentUri,
    recurrence = buildRecurrence(original.recurrence, frequency, persianRepeat, dueAtEpochMillis, zone),
    countdownEnabled = countdownEnabled,
    countdownTheme = themeId,
    colorArgb = colorArgb,
    focusMinutes = focusMinutes,
    updatedAtEpochMillis = System.currentTimeMillis(),
)
