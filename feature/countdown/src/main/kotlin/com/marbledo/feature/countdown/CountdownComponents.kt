package com.marbledo.feature.countdown

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosButton
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosCheckRow
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosCircleButton
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosChevron
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.CountdownTheme
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.TaskPriority
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.tasks.SmartTaskParser
import com.marbledo.feature.calendar.SchedulePickerDialog
import com.marbledo.feature.calendar.SchedulePickerField
import com.marbledo.feature.calendar.SchedulePickerMode
import com.marbledo.feature.calendar.formatScheduleSummary
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Immersive, read-only countdown view. Theme selection lives in Settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownFocusDialog(
    task: Task,
    themeId: String,
    calendarDisplay: CalendarDisplayMode = CalendarDisplayMode.PERSIAN,
    onDismiss: () -> Unit,
) {
    val theme = CountdownTheme.from(themeId)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                IosCircleButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.countdown_close),
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(MarbleSpacing.md),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    task.dueAtEpochMillis?.let { due ->
                        CountdownFace(task.title, due, theme, Modifier.fillMaxWidth(), compact = false)
                        // The target is the one line kept under the digits; the face itself now prints
                        // nothing but the remaining time.
                        Text(
                            countdownDateLabel(due, calendarDisplay),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** Horizontal strip of theme swatches used by the hero card and the focus view. */
@Composable
fun ThemeSwatchRow(
    selected: CountdownTheme,
    onSelect: (CountdownTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(CountdownTheme.entries, key = { it.id }) { theme ->
            CountdownThemeSwatch(theme = theme, selected = theme == selected, onClick = { onSelect(theme) })
        }
    }
}

/** Bottom sheet gallery with a live preview of every redesigned theme. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownThemeGallerySheet(
    selectedThemeId: String,
    previewTitle: String,
    previewDueAtEpochMillis: Long,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = CountdownTheme.from(selectedThemeId)
    IosSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        IosSheetHeader(
            title = stringResource(R.string.countdown_gallery_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            trailing = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.countdown_done), fontWeight = FontWeight.SemiBold) } },
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.lg),
        ) {
            item { IosSectionFooter(stringResource(R.string.countdown_gallery_hint)) }
            items(CountdownTheme.entries, key = { it.id }) { theme ->
                IosGroup {
                    IosCheckRow(
                        title = countdownThemeLabel(theme),
                        subtitle = countdownThemeCaption(theme),
                        selected = theme == selected,
                        onSelect = { onThemeSelected(theme.id) },
                    )
                    CountdownFace(
                        previewTitle,
                        previewDueAtEpochMillis,
                        theme,
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MarbleSpacing.md)
                            .padding(bottom = MarbleSpacing.md)
                            .clearAndSetSemantics { }
                            .clickable { onThemeSelected(theme.id) },
                        compact = true,
                    )
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** Small card for the dashboard's "upcoming moments" strip. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CountdownMiniCard(
    title: String,
    dueAtEpochMillis: Long,
    themeId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    onLongPress: (() -> Unit)? = null,
) {
    val theme = CountdownTheme.from(themeId)
    val units = rememberCountdownUnits(dueAtEpochMillis, includeSeconds = false)
    val numeralMode = LocalNumeralMode.current
    val dayWord = stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline)
    val remaining = TextNormalizer.formatDigits(remainingShort(units, dayWord), numeralMode)
    val press = if (onLongPress != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongPress, role = Role.Button)
    } else {
        Modifier.clickable(onClick = onClick, role = Role.Button)
    }
    if (fillWidth) {
        // A cell of a grouped block: the theme's own colours on the tile, the time left at the end.
        Row(
            modifier.fillMaxWidth().then(press).heightIn(min = IosMetrics.rowHeight).padding(horizontal = IosMetrics.inset, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
        ) {
            CountdownTile(theme)
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(remaining, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IosChevron()
        }
    } else {
        Column(
            modifier
                .width(184.dp)
                .clip(RoundedCornerShape(IosMetrics.groupRadius))
                .background(MaterialTheme.colorScheme.surface)
                .then(press)
                .padding(IosMetrics.inset),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CountdownTile(theme)
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(remaining, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The icon tile of a countdown, painted with its theme's signature gradient. */
@Composable
private fun CountdownTile(theme: CountdownTheme) {
    Box(
        Modifier.size(IosMetrics.tile).clip(RoundedCornerShape(IosMetrics.tileRadius)).background(countdownThemeBrush(theme)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

/**
 * Countdown creation: a title, one-tap presets, and a full date and time picker. The target has to be in the
 * future, and the chosen calendar is reported back so it can be saved for next time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownCreateSheet(
    calendarDisplay: CalendarDisplayMode,
    onCalendarDisplaySelected: (CalendarDisplayMode) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (Task) -> Unit,
    defaultThemeId: String = CountdownTheme.DEFAULT.id,
    weekStartsSaturday: Boolean = true,
) {
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    val locales = LocalConfiguration.current.locales
    val languageTag = if (!locales.isEmpty && locales[0].language == "fa") "fa" else "en"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable { mutableStateOf("") }
    var selectedCalendar by rememberSaveable { mutableStateOf(calendarDisplay) }
    var targetMillis by rememberSaveable { mutableStateOf(defaultCountdownTarget(zone)) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    // A target read out of what the user typed, so "ده روز بعد" fills the date instead of becoming
    // part of the name.
    var detectedMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    val parsedTitle = remember(title) { SmartTaskParser.parseSchedule(title) }
    val cleanTitle = parsedTitle?.title.orEmpty().ifBlank { title.trim() }
    val target = remember(targetMillis, zone) { Instant.ofEpochMilli(targetMillis).atZone(zone) }
    val isFuture = targetMillis > System.currentTimeMillis()
    val summary = formatScheduleSummary(
        date = target.toLocalDate(),
        time = target.toLocalTime(),
        calendarMode = selectedCalendar,
        languageTag = languageTag,
        numeralMode = numeralMode,
        zone = zone,
    )

    fun presetAt(moment: ZonedDateTime) {
        targetMillis = moment.withSecond(0).withNano(0).toInstant().toEpochMilli()
        detectedMillis = null
    }

    fun create() = onCreate(
        Task(
            title = cleanTitle,
            dueAtEpochMillis = targetMillis,
            isAllDay = false,
            priority = TaskPriority.NORMAL,
            countdownEnabled = true,
            countdownTheme = defaultThemeId,
        ),
    )

    IosSheet(onDismissRequest = onDismiss, modifier = Modifier.imePadding(), sheetState = sheetState) {
        IosSheetHeader(
            title = stringResource(R.string.countdown_create_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.countdown_cancel)) } },
        )
        IosSheetBody {
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                IosTextField(
                    value = title,
                    onValueChange = { value ->
                        title = value
                        val due = SmartTaskParser.parseSchedule(value)?.dueAtEpochMillis
                        val detected = due?.takeIf { it > System.currentTimeMillis() }
                        if (detected != null) targetMillis = detected
                        detectedMillis = detected
                    },
                    label = { Text(stringResource(R.string.countdown_title_field)) },
                    placeholder = { Text(stringResource(R.string.countdown_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                IosSectionFooter(
                    if (detectedMillis != null && detectedMillis == targetMillis) {
                        stringResource(R.string.countdown_detected_hint, summary)
                    } else {
                        stringResource(R.string.countdown_create_hint)
                    },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                SchedulePickerField(
                    label = stringResource(R.string.countdown_date_field),
                    value = summary,
                    onClick = { showPicker = true },
                )
                if (!isFuture) {
                    Text(
                        stringResource(R.string.countdown_past_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = IosMetrics.inset),
                    )
                }
                // "فردا همین زمان" and "ده روز بعد" are the two phrases people actually say; they sit at
                // the head of the row, before the week, month and year jumps.
                val presets = listOf<Pair<Int, (ZonedDateTime) -> ZonedDateTime>>(
                    R.string.countdown_preset_hour to { it.plusHours(1) },
                    R.string.countdown_preset_tomorrow_same_time to { it.plusDays(1) },
                    R.string.countdown_preset_ten_days to { it.plusDays(10) },
                    R.string.countdown_preset_week to { it.plusWeeks(1) },
                    R.string.countdown_preset_month to { it.plusMonths(1) },
                    R.string.countdown_preset_year to { it.plusYears(1) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                    items(presets) { (label, jump) ->
                        IosChip(selected = false, onClick = { presetAt(jump(ZonedDateTime.now(zone))) }, label = { Text(stringResource(label)) })
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                IosSectionHeader(stringResource(R.string.countdown_calendar_display))
                IosSegmentedControl(
                    options = CalendarDisplayMode.entries.map { countdownCalendarLabel(it) },
                    selectedIndex = selectedCalendar.ordinal,
                    onSelect = {
                        selectedCalendar = CalendarDisplayMode.entries[it]
                        onCalendarDisplaySelected(selectedCalendar)
                    },
                )
            }
            IosButton(
                text = stringResource(R.string.countdown_create_action),
                onClick = ::create,
                enabled = cleanTitle.isNotBlank() && isFuture,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showPicker) {
        SchedulePickerDialog(
            title = stringResource(R.string.countdown_picker_title),
            mode = SchedulePickerMode.DATE_AND_TIME,
            initialDate = target.toLocalDate(),
            initialTime = target.toLocalTime(),
            languageTag = languageTag,
            numeralMode = numeralMode,
            weekStartsSaturday = weekStartsSaturday,
            calendarMode = selectedCalendar,
            onCalendarModeChange = { mode ->
                selectedCalendar = mode
                onCalendarDisplaySelected(mode)
            },
            onConfirm = { date, time ->
                targetMillis = date.atTime(time ?: LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()
                showPicker = false
            },
            onDismiss = { showPicker = false },
            allowAnyTime = false,
        )
    }
}

private fun defaultCountdownTarget(zone: ZoneId): Long =
    defaultCountdownPreset(zone).toInstant().toEpochMilli()

/** Tomorrow at 09:00, the default target for a new countdown. */
private fun defaultCountdownPreset(zone: ZoneId): ZonedDateTime =
    ZonedDateTime.now(zone).plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0)

/** Delete affordance kept next to the countdown list in the dashboard. */
@Composable
fun CountdownRemoveAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.countdown_disable))
    }
}

@Composable
internal fun countdownDateLabel(epochMillis: Long, mode: CalendarDisplayMode): String {
    val locales = LocalConfiguration.current.locales
    val locale = if (!locales.isEmpty) locales[0] else java.util.Locale.forLanguageTag("fa")
    val numeralMode = LocalNumeralMode.current
    return remember(epochMillis, mode, locale, numeralMode) {
        CountdownDateUtils.format(epochMillis, mode, locale, numeralMode)
    }
}

@Composable
internal fun countdownCalendarLabel(mode: CalendarDisplayMode): String = when (mode) {
    CalendarDisplayMode.PERSIAN -> stringResource(R.string.countdown_calendar_persian)
    CalendarDisplayMode.GREGORIAN -> stringResource(R.string.countdown_calendar_gregorian)
    CalendarDisplayMode.ISLAMIC_CIVIL -> stringResource(R.string.countdown_calendar_lunar)
}

internal fun remainingShort(units: CountdownUnits, dayWord: String): String = when {
    // Latin digits on purpose: callers localise with TextNormalizer, and a literal Persian zero
    // stayed Persian even when the user had chosen Latin numerals.
    units.isFinished -> "0"
    // The hours only matter on the last days; before that they are noise after the number of days.
    units.days >= 3 -> "${units.days} $dayWord"
    units.days > 0 -> "${units.days} $dayWord · ${units.hours.toString().padStart(2, '0')}:${units.minutes.toString().padStart(2, '0')}"
    else -> "${units.hours.toString().padStart(2, '0')}:${units.minutes.toString().padStart(2, '0')}:${units.seconds.toString().padStart(2, '0')}"
}

internal fun remainingLabel(dueAtEpochMillis: Long): String {
    val duration = Duration.ofMillis((dueAtEpochMillis - System.currentTimeMillis()).coerceAtLeast(0))
    val totalSeconds = duration.seconds
    val days = totalSeconds / 86_400
    val hours = ((totalSeconds / 3_600) % 24).toInt()
    val minutes = ((totalSeconds / 60) % 60).toInt()
    return "$days · ${hours.toString().padStart(2, '0')} · ${minutes.toString().padStart(2, '0')}"
}
