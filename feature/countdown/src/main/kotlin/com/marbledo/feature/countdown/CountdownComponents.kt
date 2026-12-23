package com.marbledo.feature.countdown

import com.marbledo.core.designsystem.IosCoverWindow
import com.marbledo.core.designsystem.IosProgressBar
import com.marbledo.feature.calendar.LunarAnchors
import com.marbledo.feature.calendar.PersianDateUtils
import androidx.compose.ui.unit.Dp
import com.marbledo.core.designsystem.CounterDigits
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosSeparator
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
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
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * One countdown on a page of its own: the face, how much of the wait is over, and the day in all three
 * calendars. The face is chosen in Settings.
 */
@Composable
fun CountdownFocusDialog(
    task: Task,
    themeId: String,
    calendarDisplay: CalendarDisplayMode = CalendarDisplayMode.PERSIAN,
    lunarOffsetDays: Int = 0,
    lunarAnchors: LunarAnchors? = null,
    onDismiss: () -> Unit,
) {
    val theme = CountdownTheme.from(themeId)
    IosCoverWindow(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(MarbleSpacing.md), horizontalArrangement = Arrangement.End) {
                IosCircleButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.countdown_close),
                    onClick = onDismiss,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MarbleSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(MarbleSpacing.lg, Alignment.CenterVertically),
            ) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                task.dueAtEpochMillis?.let { due ->
                    CountdownFace(task.title, due, theme, corner = IosMetrics.groupRadius)
                    WaitProgress(from = task.createdAtEpochMillis, until = due)
                    val language = if (LocalConfiguration.current.locales[0].language == "fa") "fa" else "en"
                    val numeralMode = LocalNumeralMode.current
                    // The same three dates as on the home page, corrections of the lunar month included.
                    val dates = remember(due, language, numeralMode, lunarOffsetDays, lunarAnchors) {
                        PersianDateUtils.tripleDate(due, language, numeralMode, lunarOffsetDays, lunarAnchors = lunarAnchors).split(TRIPLE_SEPARATOR)
                    }
                    IosGroup {
                        // The calendar of the countdown comes first, the other two follow.
                        listOf(CalendarDisplayMode.PERSIAN, CalendarDisplayMode.GREGORIAN, CalendarDisplayMode.ISLAMIC_CIVIL)
                            .zip(dates)
                            .sortedBy { (mode, _) -> mode != calendarDisplay }
                            .forEachIndexed { index, (mode, date) ->
                                if (index > 0) IosSeparator()
                                IosRow(title = countdownCalendarLabel(mode), value = date)
                            }
                        if (!task.isAllDay) {
                            IosSeparator()
                            IosRow(title = stringResource(R.string.countdown_time_field), value = countdownTimeLabel(due))
                        }
                    }
                }
                Spacer(Modifier.height(MarbleSpacing.xl))
            }
        }
    }
}

private const val TRIPLE_SEPARATOR = "  ·  "

/** How much of the way from the day the countdown was made to its moment is over. */
@Composable
private fun WaitProgress(from: Long, until: Long) {
    val units = rememberCountdownUnits(until, includeSeconds = false)
    val whole = (until - from).coerceAtLeast(1L)
    val done = (1f - units.totalSeconds * 1000f / whole).coerceIn(0f, 1f)
    val percent = TextNormalizer.formatDigits((done * 100).toInt().toString(), LocalNumeralMode.current)
    Column(Modifier.padding(horizontal = MarbleSpacing.sm), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        IosProgressBar(done, color = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.countdown_wait_done, percent),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

/** A countdown as a cell of a grouped block: its look on the tile, the time left in large digits at the end. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CountdownRow(
    title: String,
    dueAtEpochMillis: Long,
    themeId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    val theme = CountdownTheme.from(themeId)
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongPress, role = Role.Button)
            .heightIn(min = IosMetrics.rowHeight)
            .padding(horizontal = IosMetrics.inset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
    ) {
        CountdownTile(theme)
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        CountdownValue(dueAtEpochMillis)
        IosChevron()
    }
}

/** A countdown as a card of the grid layout. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CountdownCard(
    title: String,
    dueAtEpochMillis: Long,
    themeId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(IosMetrics.groupRadius))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress, role = Role.Button)
            .padding(IosMetrics.inset),
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md),
    ) {
        CountdownTile(CountdownTheme.from(themeId))
        // A fixed height: a row aligned on the baseline reports too little to the grid, which cut the title.
        Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) { CountdownValue(dueAtEpochMillis, size = 34.dp) }
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** The time left, short: "۲۴ روز", and on the last day the running clock. */
@Composable
fun CountdownValue(dueAtEpochMillis: Long, modifier: Modifier = Modifier, size: Dp = 23.dp, color: Color = MaterialTheme.colorScheme.onSurface) {
    val units = rememberCountdownUnits(dueAtEpochMillis, includeSeconds = false)
    val mode = LocalNumeralMode.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        when {
            units.isFinished -> Text(
                stringResource(R.string.countdown_finished),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
            units.days > 0L -> {
                CounterDigits(TextNormalizer.formatDigits(units.days.toString(), mode), size, Modifier.alignByBaseline(), color = color)
                Text(
                    stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            else -> {
                fun two(value: Int) = value.toString().padStart(2, '0')
                CounterDigits(
                    TextNormalizer.formatDigits("${two(units.hours)}:${two(units.minutes)}:${two(units.seconds)}", mode),
                    size * 0.86f,
                    Modifier.alignByBaseline(),
                    color = color,
                )
            }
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
        // Two of the looks are light; white on them could not be seen.
        val light = theme == CountdownTheme.FLIP_STUDIO || theme == CountdownTheme.PAPER_TYPE
        Icon(Icons.Outlined.Timer, contentDescription = null, tint = if (light) Color(0xFF3A3040) else Color.White, modifier = Modifier.size(18.dp))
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

@Composable
private fun countdownTimeLabel(epochMillis: Long): String {
    val numeralMode = LocalNumeralMode.current
    return remember(epochMillis, numeralMode) {
        val time = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        TextNormalizer.formatDigits("${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}", numeralMode)
    }
}

@Composable
internal fun countdownCalendarLabel(mode: CalendarDisplayMode): String = when (mode) {
    CalendarDisplayMode.PERSIAN -> stringResource(R.string.countdown_calendar_persian)
    CalendarDisplayMode.GREGORIAN -> stringResource(R.string.countdown_calendar_gregorian)
    CalendarDisplayMode.ISLAMIC_CIVIL -> stringResource(R.string.countdown_calendar_lunar)
}
