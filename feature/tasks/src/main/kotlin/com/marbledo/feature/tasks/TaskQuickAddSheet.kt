package com.marbledo.feature.tasks

import androidx.compose.foundation.layout.PaddingValues
import com.marbledo.core.designsystem.iosBleed
import com.marbledo.core.designsystem.IosIconButton
import androidx.compose.foundation.layout.ColumnScope
import com.marbledo.core.designsystem.IosSwitchRow
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosButton
import com.marbledo.core.designsystem.IosAlert
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosGroup
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.domain.model.CalendarDisplayMode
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

private enum class VoiceStep { CATEGORY, TITLE, DATE, TIME, PRIORITY }

private class SpeechLauncherHolder(var launch: (Intent) -> Unit = {})

/** How the due date is chosen: follow the typed text, clear it, or use the picked values. */
private const val SCHEDULE_AUTO = "auto"
private const val SCHEDULE_NONE = "none"
private const val SCHEDULE_SET = "set"

/**
 * The creation flow: one free-text box with live offline parsing, a full date and time picker, one-tap date
 * and time presets, priority and category chips, a voice assistant and an explicit countdown switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskQuickAddSheet(
    categories: List<String>,
    languageTag: String,
    countdownThemeId: String,
    onAddCategory: (String) -> Unit,
    onSubmit: (Task) -> Unit,
    onDismiss: () -> Unit,
    initialText: String = "",
    modifier: Modifier = Modifier,
    /** Starts the countdown switch on or off, so an occasion can be planned as a countdown. */
    initialCountdownEnabled: Boolean = true,
    /** ISO date (yyyy-MM-dd) to preselect, for example when the user taps a day in the calendar. */
    initialDateIso: String? = null,
    weekStartsSaturday: Boolean,
    pickerCalendar: CalendarDisplayMode,
    onPickerCalendarChange: (CalendarDisplayMode) -> Unit,
    /** Slots supplied by the app module so this feature does not depend on the countdown feature. */
    countdownThemePicker: @Composable (selectedThemeId: String, onSelect: (String) -> Unit) -> Unit = { _, _ -> },
    countdownThemeLabel: @Composable (themeId: String) -> String = { it },
) {
    val context = LocalContext.current
    val noCategoryLabel = stringResource(R.string.tasks_category_none)
    val voicePrompts = mapOf(
        VoiceStep.CATEGORY to stringResource(R.string.tasks_voice_prompt_category),
        VoiceStep.TITLE to stringResource(R.string.tasks_voice_prompt_title),
        VoiceStep.DATE to stringResource(R.string.tasks_voice_prompt_date),
        VoiceStep.TIME to stringResource(R.string.tasks_voice_prompt_time),
        VoiceStep.PRIORITY to stringResource(R.string.tasks_voice_prompt_priority),
    )
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    var input by rememberSaveable { mutableStateOf(initialText) }
    var scheduleMode by rememberSaveable { mutableStateOf(if (initialDateIso != null) SCHEDULE_SET else SCHEDULE_AUTO) }
    var pickedDateIso by rememberSaveable { mutableStateOf(initialDateIso) }
    var pickedTimeIso by rememberSaveable { mutableStateOf<String?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var priority by rememberSaveable { mutableStateOf(TaskPriority.NORMAL) }
    var category by rememberSaveable { mutableStateOf("") }
    var countdownEnabled by rememberSaveable { mutableStateOf(initialCountdownEnabled) }
    var themeId by rememberSaveable { mutableStateOf(countdownThemeId) }
    var showCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var categoryDraft by rememberSaveable { mutableStateOf("") }
    var showVoiceGuide by rememberSaveable { mutableStateOf(false) }
    var voiceStep by rememberSaveable { mutableStateOf<VoiceStep?>(null) }
    var voiceCategory by rememberSaveable { mutableStateOf("") }
    var voiceTitle by rememberSaveable { mutableStateOf("") }
    var voiceDate by rememberSaveable { mutableStateOf("") }
    var voiceTime by rememberSaveable { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }

    // Date and time recognized in the typed text. The title is whatever text remains once the schedule is removed.
    val parsedSchedule = remember(input) { SmartTaskParser.parseSchedule(input) }
    val titleDraft = parsedSchedule?.title.orEmpty()
    val textSchedule = remember(parsedSchedule, zone) {
        val millis = parsedSchedule?.dueAtEpochMillis
        if (parsedSchedule == null || millis == null) {
            TaskSchedule(null, null)
        } else {
            val zoned = Instant.ofEpochMilli(millis).atZone(zone)
            TaskSchedule(
                date = if (parsedSchedule.recognizedDate || parsedSchedule.recognizedTime) zoned.toLocalDate() else null,
                time = if (parsedSchedule.recognizedTime) zoned.toLocalTime() else null,
            )
        }
    }
    val pickedDate = remember(pickedDateIso) { pickedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }
    val pickedTime = remember(pickedTimeIso) { pickedTimeIso?.let { runCatching { LocalTime.parse(it) }.getOrNull() } }
    val schedule: TaskSchedule = when (scheduleMode) {
        SCHEDULE_NONE -> TaskSchedule(null, null)
        SCHEDULE_SET -> TaskSchedule(pickedDate, pickedTime)
        else -> textSchedule
    }
    val resolvedDue = remember(schedule, zone) { schedule.toDueMillis(zone, LocalDate.now(zone)) }
    val resolvedAllDay = resolvedDue != null && schedule.time == null
    val availableCategories = remember(categories) { categories.map { it.trim() }.filter { it.isNotBlank() }.distinct() }

    fun applySchedule(date: LocalDate, time: LocalTime?) {
        scheduleMode = SCHEDULE_SET
        pickedDateIso = date.toString()
        pickedTimeIso = time?.toString()
    }

    fun pickDate(date: LocalDate) = applySchedule(date, schedule.time)

    fun pickTime(time: LocalTime?) =
        applySchedule(schedule.date ?: defaultDateFor(time, ZonedDateTime.now(zone)), time)

    fun clearSchedule() {
        scheduleMode = SCHEDULE_NONE
        pickedDateIso = null
        pickedTimeIso = null
    }

    fun submit(categoryOverride: String? = null) {
        val title = titleDraft.trim()
        if (title.isBlank()) {
            Toast.makeText(context, R.string.tasks_task_title_hint, Toast.LENGTH_SHORT).show()
            return
        }
        val chosenCategory = (categoryOverride ?: category).trim()
        if (chosenCategory.isNotBlank() && availableCategories.none { TextNormalizer.searchKey(it) == TextNormalizer.searchKey(chosenCategory) }) {
            onAddCategory(chosenCategory)
        }
        onSubmit(
            Task(
                title = title,
                dueAtEpochMillis = resolvedDue,
                isAllDay = resolvedAllDay,
                priority = priority,
                category = chosenCategory,
                countdownEnabled = countdownEnabled,
                countdownTheme = themeId,
            ),
        )
    }

    // ---- voice assistant -------------------------------------------------
    val speechLauncherHolder = remember { SpeechLauncherHolder() }

    fun resetVoiceDraft() {
        voiceCategory = ""
        voiceTitle = ""
        voiceDate = ""
        voiceTime = ""
        voiceStep = null
    }

    fun promptFor(step: VoiceStep): String = voicePrompts.getValue(step)

    fun startVoiceRecognition(step: VoiceStep) {
        voiceStep = step
        val activity = context as? Activity ?: return
        val recognizerLanguage = if (languageTag == "fa") "fa-IR" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, recognizerLanguage)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, recognizerLanguage)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptFor(step))
        }
        try {
            speechLauncherHolder.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, R.string.tasks_speech_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    fun finishVoiceTask(priorityPhrase: String?) {
        val combinedInput = listOf(voiceTitle, voiceDate, voiceTime).filter { it.isNotBlank() }.joinToString(" ")
        val voiceParsed = SmartTaskParser.parse(combinedInput)
        if (voiceParsed == null) {
            Toast.makeText(context, R.string.tasks_voice_title_required, Toast.LENGTH_SHORT).show()
            resetVoiceDraft()
            return
        }
        if (voiceDate.isNotBlank() && !voiceParsed.recognizedDate) {
            voiceStep = VoiceStep.DATE
            Toast.makeText(context, R.string.tasks_voice_date_retry, Toast.LENGTH_SHORT).show()
            return
        }
        if (voiceTime.isNotBlank() && !voiceParsed.recognizedTime) {
            voiceStep = VoiceStep.TIME
            Toast.makeText(context, R.string.tasks_voice_time_retry, Toast.LENGTH_SHORT).show()
            return
        }
        val voiceCategoryName = voiceCategory.trim().takeUnless(::isVoiceSkipPhrase).orEmpty()
        if (voiceCategoryName.isNotBlank() && availableCategories.none { TextNormalizer.searchKey(it) == TextNormalizer.searchKey(voiceCategoryName) }) {
            onAddCategory(voiceCategoryName)
        }
        onSubmit(
            voiceParsed.task.copy(
                category = voiceCategoryName,
                priority = priorityPhrase?.let(::priorityFromVoice) ?: TaskPriority.NORMAL,
            ),
        )
        resetVoiceDraft()
        Toast.makeText(context, R.string.tasks_voice_task_created, Toast.LENGTH_SHORT).show()
    }

    fun acceptVoiceAnswer(step: VoiceStep, answer: String) {
        if (answer.isBlank()) {
            Toast.makeText(context, R.string.tasks_voice_try_again, Toast.LENGTH_SHORT).show()
            return
        }
        when (step) {
            VoiceStep.CATEGORY -> {
                voiceCategory = answer.trim().takeUnless(::isVoiceSkipPhrase).orEmpty()
                startVoiceRecognition(VoiceStep.TITLE)
            }
            VoiceStep.TITLE -> {
                if (isVoiceSkipPhrase(answer)) {
                    Toast.makeText(context, R.string.tasks_voice_title_required, Toast.LENGTH_SHORT).show()
                    resetVoiceDraft()
                } else {
                    voiceTitle = answer.trim()
                    startVoiceRecognition(VoiceStep.DATE)
                }
            }
            VoiceStep.DATE -> {
                voiceDate = answer.trim().takeUnless(::isVoiceSkipPhrase).orEmpty()
                startVoiceRecognition(VoiceStep.TIME)
            }
            VoiceStep.TIME -> {
                voiceTime = answer.trim().takeUnless(::isVoiceSkipPhrase).orEmpty()
                startVoiceRecognition(VoiceStep.PRIORITY)
            }
            VoiceStep.PRIORITY -> finishVoiceTask(answer.trim())
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val step = voiceStep
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (step != null && !spoken.isNullOrBlank()) acceptVoiceAnswer(step, spoken)
        else if (step != null) Toast.makeText(context, R.string.tasks_voice_try_again, Toast.LENGTH_SHORT).show()
    }
    SideEffect { speechLauncherHolder.launch = { intent -> speechLauncher.launch(intent) } }

    val microphonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecognition(VoiceStep.CATEGORY)
        else Toast.makeText(context, R.string.tasks_speech_unavailable, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    val scheduleText = if (resolvedDue == null) {
        stringResource(R.string.tasks_date_none)
    } else {
        formatScheduleSummary(schedule.date ?: LocalDate.now(zone), schedule.time, pickerCalendar, languageTag, numeralMode, zone)
    }
    val hasTextSchedule = textSchedule.date != null || textSchedule.time != null

    IosSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.imePadding(),
    ) {
        IosSheetHeader(
            title = stringResource(R.string.tasks_quick_add_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.tasks_cancel)) } },
            trailing = {
                IosIconButton(onClick = { showVoiceGuide = true }) {
                    Icon(Icons.Outlined.Mic, contentDescription = stringResource(R.string.tasks_voice_input), tint = MaterialTheme.colorScheme.primary)
                }
            },
        )
        // Scrollable form + pinned action bar. The submit button used to sit at the very end of a
        // long scroll, so it was both hard to find and — while disabled — almost invisible against
        // the sheet (docs/UI_REFRESH.md, V-9).
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MarbleSpacing.lg)
                .padding(top = MarbleSpacing.sm, bottom = MarbleSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                IosTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    placeholder = { Text(stringResource(R.string.tasks_quick_add_hint), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        if (input.isNotBlank()) {
                            IosIconButton(onClick = { input = "" }) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.tasks_clear_input)) }
                        }
                    },
                    singleLine = true,
                )
                // The hint used to say "a date was read"; it now says which one, so the user sees
                // "ده روز بعد" turn into an actual date while typing.
                val readFromText = hasTextSchedule && scheduleMode == SCHEDULE_AUTO
                IosSectionFooter(
                    if (readFromText) stringResource(R.string.tasks_parsed_hint_format, scheduleText) else stringResource(R.string.tasks_quick_add_subtitle),
                )
            }

            // ---- when: the primary decision of this sheet --------------------------------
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
                        applySchedule(LocalDate.now(zone).plusDays(1), LocalTime.now(zone).withSecond(0).withNano(0))
                    },
                )
            }

            // ---- priority -----------------------------------------------------------------
            SheetSection(stringResource(R.string.tasks_priority)) {
                IosSegmentedControl(
                    options = TaskPriority.entries.map { priorityLabel(it) },
                    selectedIndex = priority.ordinal,
                    onSelect = { priority = TaskPriority.entries[it] },
                )
            }

            // ---- category -----------------------------------------------------------------
            SheetSection(stringResource(R.string.tasks_category)) {
                CategoryChips(
                    categories = availableCategories,
                    selected = category,
                    onSelect = { category = it },
                    onCreate = { categoryDraft = ""; showCategoryDialog = true },
                )
            }

            // ---- countdown ----------------------------------------------------------------
            CountdownBlock(
                enabled = countdownEnabled,
                hasDate = resolvedDue != null,
                onEnabledChange = { countdownEnabled = it },
                themeLabel = countdownThemeLabel(themeId),
                themePicker = { countdownThemePicker(themeId) { selected -> themeId = selected } },
            )
        }

        // Pinned action bar: full-width primary action, always visible, with a real disabled
        // container and a hint that explains why it is disabled.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
        ) {
            if (titleDraft.isBlank()) {
                IosSectionFooter(stringResource(R.string.tasks_submit_hint))
            }
            IosButton(
                text = stringResource(R.string.tasks_add),
                icon = Icons.Outlined.Add,
                onClick = { submit() },
                enabled = titleDraft.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showPicker) {
        SchedulePickerDialog(
            title = stringResource(R.string.tasks_schedule_title),
            mode = SchedulePickerMode.DATE_AND_TIME,
            initialDate = schedule.date ?: LocalDate.now(zone),
            initialTime = schedule.time,
            languageTag = languageTag,
            numeralMode = numeralMode,
            weekStartsSaturday = weekStartsSaturday,
            calendarMode = pickerCalendar,
            onCalendarModeChange = onPickerCalendarChange,
            onConfirm = { date, time ->
                applySchedule(date, time)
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

    if (showVoiceGuide) {
        IosAlert(
            onDismissRequest = { showVoiceGuide = false },
            title = { Text(stringResource(R.string.tasks_voice_guide_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.tasks_voice_guide_body))
                    Text(stringResource(R.string.tasks_voice_guide_example), color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.tasks_voice_guide_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                IosTextButton(onClick = {
                    showVoiceGuide = false
                    if (SpeechRecognizer.isRecognitionAvailable(context)) microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                    else Toast.makeText(context, R.string.tasks_speech_unavailable, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.tasks_voice_start)) }
            },
            dismissButton = { IosTextButton(onClick = { showVoiceGuide = false }) { Text(stringResource(R.string.tasks_cancel)) } },
        )
    }

    voiceStep?.let { step ->
        val stepNumber = VoiceStep.entries.indexOf(step) + 1
        IosAlert(
            onDismissRequest = { resetVoiceDraft() },
            title = { Text(stringResource(R.string.tasks_voice_progress_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(TextNormalizer.formatDigits(stringResource(R.string.tasks_voice_step_count, stepNumber, VoiceStep.entries.size), numeralMode))
                    Text(promptFor(step), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.tasks_voice_current_category, voiceCategory.ifBlank { noCategoryLabel }),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (voiceTitle.isNotBlank()) Text(stringResource(R.string.tasks_voice_current_title, voiceTitle), style = MaterialTheme.typography.bodySmall)
                    if (voiceDate.isNotBlank()) Text(stringResource(R.string.tasks_voice_current_date, voiceDate), style = MaterialTheme.typography.bodySmall)
                    if (voiceTime.isNotBlank()) Text(stringResource(R.string.tasks_voice_current_time, voiceTime), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { IosTextButton(onClick = { startVoiceRecognition(step) }) { Text(stringResource(R.string.tasks_voice_repeat)) } },
            dismissButton = {
                IosTextButton(onClick = {
                    when (step) {
                        VoiceStep.CATEGORY -> { voiceCategory = ""; startVoiceRecognition(VoiceStep.TITLE) }
                        VoiceStep.TITLE -> {
                            Toast.makeText(context, R.string.tasks_voice_title_required, Toast.LENGTH_SHORT).show()
                            resetVoiceDraft()
                        }
                        VoiceStep.DATE -> { voiceDate = ""; startVoiceRecognition(VoiceStep.TIME) }
                        VoiceStep.TIME -> { voiceTime = ""; startVoiceRecognition(VoiceStep.PRIORITY) }
                        VoiceStep.PRIORITY -> finishVoiceTask(null)
                    }
                }) { Text(stringResource(R.string.tasks_voice_skip)) }
                IosTextButton(onClick = { resetVoiceDraft() }) { Text(stringResource(R.string.tasks_cancel)) }
            },
        )
    }
}

private fun isVoiceSkipPhrase(value: String): Boolean {
    val compact = TextNormalizer.searchKey(value).replace(" ", "")
    return compact in setOf(
        "skip", "none", "no", "nocategory", "nodate", "notime", "ندارد", "هیچ", "هیچکدام", "ردکن", "بعدی", "نه", "خیر",
        "بدوندسته", "بدونتاریخ", "بدونساعت", "ندارم",
    )
}

private fun priorityFromVoice(value: String): TaskPriority {
    val phrase = TextNormalizer.searchKey(value)
    val compact = phrase.replace(" ", "")
    return when {
        listOf("فوری", "اضطراری", "خیلی مهم", "urgent", "asap").any { phrase.contains(it) } -> TaskPriority.URGENT
        listOf("زیاد", "بالا", "مهم", "high").any { phrase.contains(it) } -> TaskPriority.HIGH
        listOf("کم", "پایین", "low").any { phrase.contains(it) } -> TaskPriority.LOW
        compact in setOf("معمولی", "عادی", "normal", "medium") -> TaskPriority.NORMAL
        else -> TaskPriority.NORMAL
    }
}

/** A labelled part of a task sheet whose controls bring their own surface. */
@Composable
internal fun SheetSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        IosSectionHeader(title)
        content()
    }
}

/** The user's categories as chips, with "none" first and "new" last. */
@Composable
internal fun CategoryChips(categories: List<String>, selected: String, onSelect: (String) -> Unit, onCreate: () -> Unit) {
    LazyRow(
        modifier = Modifier.iosBleed(),
        contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        item {
            IosChip(
                selected = selected.isBlank(),
                onClick = { onSelect("") },
                label = { Text(stringResource(R.string.tasks_category_none)) },
            )
        }
        items(categories) { name ->
            IosChip(selected = selected == name, onClick = { onSelect(name) }, label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) })
        }
        item {
            IosChip(
                selected = false,
                onClick = onCreate,
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(R.string.tasks_create_category)) },
            )
        }
    }
}

/** The live-countdown switch, and the look it will have once it is on. */
@Composable
internal fun CountdownBlock(
    enabled: Boolean,
    hasDate: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    themeLabel: String,
    themePicker: @Composable () -> Unit,
) {
    IosGroup(
        footer = stringResource(if (hasDate) R.string.tasks_countdown_toggle_body else R.string.tasks_countdown_needs_date),
    ) {
        IosSwitchRow(
            title = stringResource(R.string.tasks_countdown_toggle_title),
            checked = enabled && hasDate,
            enabled = hasDate,
            onCheckedChange = onEnabledChange,
            icon = Icons.Outlined.Timer,
            iconColor = IosColors.Orange,
        )
        if (enabled && hasDate) {
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            Column(Modifier.padding(IosMetrics.inset), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                Text(
                    stringResource(R.string.tasks_countdown_theme, themeLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                themePicker()
            }
        }
    }
}

/** Asks for the name of a new category. */
@Composable
internal fun CategoryNameAlert(draft: String, onDraftChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    IosAlert(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tasks_create_category)) },
        text = {
            IosTextField(
                value = draft,
                onValueChange = onDraftChange,
                label = { Text(stringResource(R.string.tasks_category_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { IosTextButton(onClick = onSave, enabled = draft.isNotBlank()) { Text(stringResource(R.string.tasks_save)) } },
        dismissButton = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.tasks_cancel)) } },
    )
}
