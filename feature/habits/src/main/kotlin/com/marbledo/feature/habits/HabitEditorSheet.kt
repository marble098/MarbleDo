package com.marbledo.feature.habits

import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import com.marbledo.core.designsystem.IosCheckRow
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitDifficulty
import com.marbledo.domain.model.HabitKind
import com.marbledo.domain.model.HabitSchedule
import com.marbledo.domain.model.HabitScheduleType
import com.marbledo.domain.model.HabitTheme
import com.marbledo.domain.model.HabitTracking
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer
import java.time.LocalDate
import java.time.LocalTime

/** Reminder presets offered in the editor, in minutes of day. */
private val REMINDER_PRESETS = listOf(Habit.NO_REMINDER, 7 * 60, 9 * 60, 13 * 60, 18 * 60, 21 * 60)

/**
 * Creates or edits a habit. Beyond the name and schedule it asks for the three things that make a
 * habit stick: a cue to attach it to, the identity it serves, and a reason to come back to.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    habit: Habit?,
    kind: HabitKind,
    palette: HabitPalette,
    dark: Boolean,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit,
    onDismiss: () -> Unit,
) {
    val numeralMode = LocalNumeralMode.current
    val locales = LocalConfiguration.current.locales
    val languageTag = if (!locales.isEmpty && locales[0].language == "fa") "fa" else "en"
    val existing = habit != null
    val habitKey = "${habit?.id ?: 0L}:${kind.name}"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable(habitKey) { mutableStateOf(habit?.name.orEmpty()) }
    var icon by rememberSaveable(habitKey) { mutableStateOf(habit?.icon ?: Habit.DEFAULT_ICON) }
    var habitKind by rememberSaveable(habitKey) { mutableStateOf(habit?.kind ?: kind) }
    var tracking by rememberSaveable(habitKey) { mutableStateOf(habit?.tracking ?: HabitTracking.CHECK) }
    var scheduleType by rememberSaveable(habitKey) { mutableStateOf(habit?.schedule?.type ?: HabitScheduleType.EVERY_DAY) }
    var weekdaysCsv by rememberSaveable(habitKey) {
        mutableStateOf((habit?.schedule?.weekdays ?: setOf(1, 2, 3, 4, 5)).sorted().joinToString(","))
    }
    val weekdays = remember(weekdaysCsv) {
        weekdaysCsv.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
    }
    var timesPerWeek by rememberSaveable(habitKey) { mutableIntStateOf(habit?.schedule?.timesPerWeek ?: 3) }
    var targetText by rememberSaveable(habitKey) { mutableStateOf(TextNormalizer.formatDigits((habit?.dailyTarget ?: 1).toString(), numeralMode)) }
    var unit by rememberSaveable(habitKey) { mutableStateOf(habit?.unitLabel.orEmpty()) }
    var difficulty by rememberSaveable(habitKey) { mutableStateOf(habit?.difficulty ?: HabitDifficulty.MEDIUM) }
    var reminder by rememberSaveable(habitKey) { mutableIntStateOf(habit?.reminderMinuteOfDay ?: Habit.NO_REMINDER) }
    var cue by rememberSaveable(habitKey) { mutableStateOf(habit?.cue.orEmpty()) }
    var identity by rememberSaveable(habitKey) { mutableStateOf(habit?.identity.orEmpty()) }
    var why by rememberSaveable(habitKey) { mutableStateOf(habit?.why.orEmpty()) }
    var themeId by rememberSaveable(habitKey) { mutableStateOf(habit?.themeId ?: HabitTheme.DEFAULT.id) }
    var nameError by rememberSaveable(habitKey) { mutableStateOf(false) }

    var confirmDelete by rememberSaveable(habitKey) { mutableStateOf(false) }

    fun save() {
        if (name.isBlank()) {
            nameError = true
            return
        }
        val schedule = when (scheduleType) {
            HabitScheduleType.EVERY_DAY -> HabitSchedule(HabitScheduleType.EVERY_DAY)
            HabitScheduleType.SPECIFIC_DAYS -> HabitSchedule(
                type = HabitScheduleType.SPECIFIC_DAYS,
                weekdays = weekdays.ifEmpty { setOf(1, 2, 3, 4, 5) },
            )
            HabitScheduleType.TIMES_PER_WEEK -> HabitSchedule(
                type = HabitScheduleType.TIMES_PER_WEEK,
                timesPerWeek = timesPerWeek,
            )
        }
        val target = targetText.toIntOrNull()?.coerceIn(1, 99) ?: 1
        onSave(
            (habit ?: Habit(
                name = name.trim(),
                startDate = LocalDate.now().toString(),
                createdAtEpochMillis = System.currentTimeMillis(),
            )).copy(
                name = name.trim(),
                kind = habitKind,
                tracking = if (habitKind == HabitKind.QUIT) HabitTracking.CHECK else tracking,
                schedule = schedule,
                dailyTarget = if (habitKind == HabitKind.QUIT) 1 else target,
                unitLabel = unit.trim(),
                icon = icon,
                themeId = themeId,
                cue = cue.trim(),
                identity = identity.trim(),
                why = why.trim(),
                difficulty = difficulty,
                reminderMinuteOfDay = reminder,
            ),
        )
    }

    IosSheet(onDismissRequest = onDismiss, modifier = Modifier.imePadding(), sheetState = sheetState) {
        IosSheetHeader(
            title = stringResource(if (existing) R.string.habit_editor_edit else R.string.habit_editor_new),
            modifier = Modifier.padding(horizontal = 8.dp),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.habit_cancel)) } },
            trailing = { IosTextButton(onClick = ::save) { Text(stringResource(R.string.habit_save_short), fontWeight = FontWeight.SemiBold) } },
        )
        IosSheetBody {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HabitTile(icon, palette, size = 64.dp)
            }
            IosTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text(stringResource(R.string.habit_field_name)) },
                isError = nameError,
                supportingText = if (nameError) ({ Text(stringResource(R.string.habit_name_required)) }) else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            IosGroup(header = stringResource(R.string.habit_field_kind)) {
                HabitKind.entries.forEachIndexed { index, option ->
                    if (index > 0) IosSeparator()
                    IosCheckRow(
                        title = stringResource(if (option == HabitKind.BUILD) R.string.habit_kind_build else R.string.habit_kind_quit),
                        selected = habitKind == option,
                        onSelect = { habitKind = option },
                    )
                }
            }

            IosGroup(header = stringResource(R.string.habit_field_icon), contentPadding = PaddingValues(IosMetrics.inset)) {
                HabitIconPicker(selected = icon, onSelect = { icon = it }, palette = palette)
            }

            if (habitKind == HabitKind.BUILD) {
                EditorSection(stringResource(R.string.habit_field_tracking)) {
                    IosSegmentedControl(
                        options = listOf(stringResource(R.string.habit_tracking_check), stringResource(R.string.habit_tracking_count)),
                        selectedIndex = if (tracking == HabitTracking.CHECK) 0 else 1,
                        onSelect = { tracking = if (it == 0) HabitTracking.CHECK else HabitTracking.COUNT },
                    )
                    if (tracking == HabitTracking.COUNT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IosTextField(
                                value = targetText,
                                onValueChange = { targetText = TextNormalizer.formatDigits(it.filter(Char::isDigit).take(2), numeralMode) },
                                label = { Text(stringResource(R.string.habit_field_target)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            IosTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                label = { Text(stringResource(R.string.habit_field_unit)) },
                                placeholder = { Text(stringResource(R.string.habit_unit_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            EditorSection(stringResource(R.string.habit_field_schedule)) {
                val schedules = listOf(
                    HabitScheduleType.EVERY_DAY to R.string.habit_schedule_every_day,
                    HabitScheduleType.SPECIFIC_DAYS to R.string.habit_schedule_specific,
                    HabitScheduleType.TIMES_PER_WEEK to R.string.habit_schedule_times,
                )
                IosSegmentedControl(
                    options = schedules.map { stringResource(it.second) },
                    selectedIndex = schedules.indexOfFirst { it.first == scheduleType },
                    onSelect = { scheduleType = schedules[it].first },
                )
            when (scheduleType) {
                HabitScheduleType.SPECIFIC_DAYS -> {
                    val orderedDays = if (languageTag == "fa") listOf(6, 7, 1, 2, 3, 4, 5) else (1..7).toList()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        orderedDays.forEach { day ->
                            val selected = day in weekdays
                            CompactSelectorPill(
                                label = weekdayName(day, languageTag, short = true),
                                selected = selected,
                                onClick = {
                                    val next = if (selected) weekdays - day else weekdays + day
                                    weekdaysCsv = next.sorted().joinToString(",")
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                HabitScheduleType.TIMES_PER_WEEK -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..7).forEach { times ->
                            CompactSelectorPill(
                                label = TextNormalizer.formatDigits(times.toString(), numeralMode),
                                selected = timesPerWeek == times,
                                onClick = { timesPerWeek = times },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.habit_times_per_week, TextNormalizer.formatDigits(timesPerWeek.toString(), numeralMode)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HabitScheduleType.EVERY_DAY -> Unit
            }
            }

            EditorSection(stringResource(R.string.habit_field_difficulty)) {
                IosSegmentedControl(
                    options = HabitDifficulty.entries.map { difficultyLabel(it) },
                    selectedIndex = difficulty.ordinal,
                    onSelect = { difficulty = HabitDifficulty.entries[it] },
                )
            }

            EditorSection(stringResource(R.string.habit_field_reminder)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMINDER_PRESETS.forEach { minute ->
                        IosChip(
                            selected = reminder == minute,
                            onClick = { reminder = minute },
                            label = { Text(reminderLabel(minute, numeralMode)) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    label = { Text(stringResource(R.string.habit_field_cue)) },
                    placeholder = { Text(stringResource(R.string.habit_cue_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                IosTextField(
                    value = identity,
                    onValueChange = { identity = it },
                    label = { Text(stringResource(R.string.habit_field_identity)) },
                    placeholder = { Text(stringResource(R.string.habit_identity_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                IosTextField(
                    value = why,
                    onValueChange = { why = it },
                    label = { Text(stringResource(R.string.habit_field_why)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            EditorSection(stringResource(R.string.habit_field_theme)) {
                HabitThemeSwatchRow(
                    selected = HabitTheme.from(themeId),
                    onSelect = { themeId = it.id },
                    dark = dark,
                )
            }

            if (existing) {
                IosGroup {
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
    }
    if (confirmDelete && habit != null) {
        HabitDeleteAlert(habit.name, onDelete = { onDelete(habit) }, onDismiss = { confirmDelete = false })
    }
}

@Composable
private fun CompactSelectorPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            // A 38dp pill was below the 48dp target, and the option is one of a set, so it is a
            // radio option rather than a bare clickable (docs/UI_COUNCIL_REVIEW.md, D-1 and S-5).
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primary else colors.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

/** A labelled control of the editor that brings its own surface, like a segmented control. */
@Composable
private fun EditorSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IosSectionHeader(title)
        content()
    }
}

@Composable
fun difficultyLabel(level: HabitDifficulty): String = stringResource(
    when (level) {
        HabitDifficulty.EASY -> R.string.habit_difficulty_easy
        HabitDifficulty.MEDIUM -> R.string.habit_difficulty_medium
        HabitDifficulty.HARD -> R.string.habit_difficulty_hard
    },
)

@Composable
fun reminderLabel(minuteOfDay: Int, numeralMode: NumeralMode): String {
    if (minuteOfDay < 0) return stringResource(R.string.habit_reminder_off)
    val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
    val text = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
    return stringResource(R.string.habit_reminder_at, TextNormalizer.formatDigits(text, numeralMode))
}
