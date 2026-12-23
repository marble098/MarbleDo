package com.marbledo.feature.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.marbledo.core.designsystem.IosIconButton
import com.marbledo.core.designsystem.IosSpinner
import kotlin.math.abs
import com.marbledo.core.designsystem.IosMotion
import androidx.compose.foundation.lazy.rememberLazyListState
import com.marbledo.core.designsystem.iosTopFade
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.outlined.IosShare
import com.marbledo.core.designsystem.iosCell
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSearchField
import com.marbledo.core.designsystem.IosCircleButton
import com.marbledo.core.designsystem.IosExpandChevron
import com.marbledo.core.designsystem.IosChevron
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.AccountBalance
import com.marbledo.core.designsystem.IosColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.marbledo.core.designsystem.LocalGlassNavInset
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.LocalReduceMotion
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.MarbleMotion
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.OccasionCulture
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.TextNormalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private enum class CalendarViewMode { MONTH, AGENDA, OCCASIONS, YEAR }

private data class DayCell(
    val epochMillis: Long,
    val year: Int,
    val month: Int,
    val day: Int,
    val weekdayIndex: Int,
    val inDisplayedMonth: Boolean,
    val isToday: Boolean,
    val taskCount: Int,
)

private data class MonthData(val monthIndex: Int, val year: Int, val cells: List<DayCell>)

/** An occasion the user wants to turn into a task, a preparation task or a countdown. */
private data class PlannedOccasion(val occasion: Occasion, val epochMillis: Long)

/** One month of the browsable occasion list. */
private data class OccasionMonthGroup(val month: Int, val year: Int, val rows: List<DatedOccasion>)

/** Rows a month shows before its "show more" line, so a year of occasions stays scannable. */
private const val OCCASIONS_PER_MONTH = 10

/**
 * Wise, architectural Calendar Screen:
 *  - A unified top command card combines the month/year navigator, today's triple-date pulse,
 *    quick tools (Go to Date, Smart Workday Advisor, Jump to Today), and the 4-mode view switcher
 *    so the month grid has full vertical breathing room.
 *  - Five-week months render 5 rows instead of 6, eliminating dead trailing rows.
 *  - Selecting any day updates the Smart Day Inspector below the grid with relative day context,
 *    actionable occasions, scheduled tasks, and the compact month bloom ribbon.
 */
@Composable
fun CalendarScreen(
    tasks: List<Task>,
    catalog: OccasionCatalog,
    occasionState: OccasionState,
    enabledCategories: Set<OccasionCategory>,
    languageTag: String,
    weekStartsSaturday: Boolean,
    lunarOffsetDays: Int,
    onRefreshOccasions: () -> Unit = {},
    pickerCalendar: CalendarDisplayMode,
    onPickerCalendarChange: (CalendarDisplayMode) -> Unit,
    onAddTask: (LocalDate) -> Unit,
    onOpenTask: (Task) -> Unit,
    favoriteOccasionIds: Set<String> = emptySet(),
    occasionReminderLeadDays: Int = 0,
    onToggleFavorite: (String) -> Unit = {},
    onPlanOccasion: (OccasionPlanRequest) -> Unit = {},
    modifier: Modifier = Modifier,
    thursdayWeekendEnabled: Boolean = false,
    onExport: (CalendarExportRequest) -> Unit = {},
    exportInProgress: Boolean = false,
    enabledCultures: Set<OccasionCulture> = OccasionCulture.all,
    onCreatePreparation: (List<Task>) -> Unit = {},
) {
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    val context = LocalContext.current
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var todayIsoDate by remember(zone) { mutableStateOf(LocalDate.now(zone).toString()) }
    var selectedIsoDate by rememberSaveable { mutableStateOf(LocalDate.now(zone).toString()) }
    var viewMode by rememberSaveable { mutableStateOf(CalendarViewMode.MONTH) }
    var occasionQuery by rememberSaveable { mutableStateOf("") }
    var showGoToDate by rememberSaveable { mutableStateOf(false) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var plannedOccasion by remember { mutableStateOf<PlannedOccasion?>(null) }
    var filterCategory by rememberSaveable { mutableStateOf<OccasionCategory?>(null) }
    var filterCulture by rememberSaveable { mutableStateOf<OccasionCulture?>(null) }
    var filterCalendar by rememberSaveable { mutableStateOf<OccasionCalendar?>(null) }
    var holidaysOnly by rememberSaveable { mutableStateOf(false) }
    var culturalOnly by rememberSaveable { mutableStateOf(false) }
    var educationOnly by rememberSaveable { mutableStateOf(false) }
    var academicYear by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showPrograms by rememberSaveable { mutableStateOf(false) }
    var showWorkday by rememberSaveable { mutableStateOf(false) }
    var upcomingOnly by rememberSaveable { mutableStateOf(true) }
    var occasionMonth by rememberSaveable { mutableStateOf<Int?>(null) }
    var occasionSearchOpen by rememberSaveable { mutableStateOf(false) }
    var expandedMonths by rememberSaveable { mutableStateOf("") }
    val educationEnabled = OccasionCategory.EDUCATIONAL in enabledCategories
    LaunchedEffect(enabledCategories, enabledCultures) {
        if (filterCulture !in enabledCultures) filterCulture = null
        if (plannedOccasion?.occasion?.cultures?.none { it in enabledCultures } == true) plannedOccasion = null
        if (filterCategory !in enabledCategories) filterCategory = null
        if (!educationEnabled) {
            educationOnly = false
            academicYear = false
            showPrograms = false
            if (plannedOccasion?.occasion?.category == OccasionCategory.EDUCATIONAL) plannedOccasion = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(zone, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                todayIsoDate = LocalDate.now(zone).toString()
                kotlinx.coroutines.delay(60_000L)
            }
        }
    }
    val todayDate = remember(todayIsoDate) { LocalDate.parse(todayIsoDate) }
    val todayEpoch = remember(todayDate, zone) { todayDate.atStartOfDay(zone).toInstant().toEpochMilli() }
    val selectedDate = remember(selectedIsoDate, zone, todayDate) {
        runCatching { LocalDate.parse(selectedIsoDate) }.getOrDefault(todayDate)
    }
    val selectedDateEpoch = remember(selectedDate, zone) { selectedDate.atStartOfDay(zone).toInstant().toEpochMilli() }
    val monthData = remember(monthOffset, tasks, weekStartsSaturday, zone, todayDate) {
        buildMonth(monthOffset, tasks, zone, weekStartsSaturday, todayEpoch)
    }
    val index = remember(catalog, enabledCategories, enabledCultures, lunarOffsetDays, monthData.year, monthData.monthIndex) {
        OccasionIndex.build(
            catalog = catalog,
            jalaliYears = buildSet {
                add(monthData.year)
                add(monthData.year + 1)
                monthData.cells.forEach { add(it.year) }
            },
            lunarOffsetDays = lunarOffsetDays,
            enabledCategories = enabledCategories,
            enabledCultures = enabledCultures,
            zone = zone,
        )
    }
    val selectedPersian = remember(selectedDateEpoch, zone) { PersianDateUtils.of(selectedDateEpoch, zone) }
    val selectedOccasions = remember(index, selectedPersian) { index.on(selectedPersian.year, selectedPersian.month, selectedPersian.day) }
    val matchingTasks = remember(tasks, selectedDate, zone) {
        tasks.filter { task ->
            !task.isArchived && task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == selectedDate } == true
        }
    }
    val monthBloom = remember(index, monthData.year, monthData.monthIndex) {
        index.forMonth(monthData.year, monthData.monthIndex)
    }
    val yearRows = remember(index, monthData.year, educationEnabled, academicYear) {
        if (educationEnabled && academicYear) OccasionSearch.academicYear(index, monthData.year)
        else index.forYear(monthData.year)
    }
    val filter = OccasionFilter(
        query = occasionQuery, category = filterCategory, calendar = filterCalendar,
        holidaysOnly = holidaysOnly, favoritesOnly = favoritesOnly,
        educationOnly = educationEnabled && educationOnly, culturalOnly = culturalOnly, culture = filterCulture,
    )
    val yearOccasions = remember(yearRows, filter, favoriteOccasionIds) {
        OccasionSearch.filter(yearRows, filter, favoriteOccasionIds)
    }
    val favoriteOccasionsCount = remember(yearRows, favoriteOccasionIds) {
        yearRows.count { it.occasion.id in favoriteOccasionIds }
    }
    val upcomingOccasions = remember(yearOccasions, upcomingOnly, zone, todayEpoch) {
        if (!upcomingOnly) yearOccasions
        else yearOccasions.filter { row ->
            val epoch = PersianDateUtils.startOfJalaliDay(row.year, row.month, row.day, zone)
            epoch == null || epoch >= todayEpoch
        }
    }
    val monthCounts = remember(upcomingOccasions) { upcomingOccasions.groupingBy { it.month }.eachCount() }
    val monthGroups = remember(upcomingOccasions, occasionMonth, favoriteOccasionIds) {
        val scoped = if (occasionMonth == null) upcomingOccasions else upcomingOccasions.filter { it.month == occasionMonth }
        scoped.groupBy { it.month }.map { (month, rows) ->
            OccasionMonthGroup(
                month = month,
                year = rows.firstOrNull()?.year ?: monthData.year,
                rows = rows.sortedWith(compareBy({ if (it.occasion.id in favoriteOccasionIds) 0 else 1 }, { it.day })),
            )
        }
    }
    val expandedMonthSet = remember(expandedMonths) {
        expandedMonths.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    }
    val activeFilterCount = listOfNotNull(
        filterCategory,
        filterCalendar,
        filterCulture,
        true.takeIf { holidaysOnly },
        true.takeIf { culturalOnly },
        true.takeIf { educationOnly },
        true.takeIf { academicYear },
        true.takeIf { favoritesOnly },
    ).size

    if (showFilters) {
        OccasionFilterSheet(filterCategory, filterCalendar, enabledCategories,
            onCategory = { filterCategory = it }, onCalendar = { filterCalendar = it }, onDismiss = { showFilters = false },
            culture = filterCulture, enabledCultures = enabledCultures, onCulture = { filterCulture = it })
    }
    if (showPrograms && educationEnabled) {
        SchoolProgramsSheet(catalog, languageTag, onPlan = { showPrograms = false; onPlanOccasion(it) }, onDismiss = { showPrograms = false })
    }
    if (showWorkday) {
        WorkdaySuggestionDialog(selectedDate, catalog, lunarOffsetDays, thursdayWeekendEnabled, tasks, languageTag, zone,
            onAdd = { showWorkday = false; onAddTask(it) },
            onShow = { date ->
                selectedIsoDate = date.toString()
                monthOffset = monthOffsetFor(date, zone, todayEpoch)
                viewMode = CalendarViewMode.MONTH
                showWorkday = false
            },
            onDismiss = { showWorkday = false })
    }

    if (showGoToDate) {
        SchedulePickerDialog(
            title = stringResource(R.string.calendar_go_to_date),
            mode = SchedulePickerMode.DATE_ONLY,
            initialDate = selectedDate,
            initialTime = null,
            languageTag = languageTag,
            numeralMode = numeralMode,
            weekStartsSaturday = weekStartsSaturday,
            calendarMode = pickerCalendar,
            onCalendarModeChange = onPickerCalendarChange,
            onConfirm = { date, _ ->
                selectedIsoDate = date.toString()
                monthOffset = monthOffsetFor(date, zone, todayEpoch)
                showGoToDate = false
            },
            onDismiss = { showGoToDate = false },
            allowAnyTime = false,
        )
    }

    plannedOccasion?.let { planned ->
        OccasionPlanSheet(
            occasion = planned.occasion,
            epochMillis = planned.epochMillis,
            languageTag = languageTag,
            isFavorite = planned.occasion.id in favoriteOccasionIds,
            prepDays = occasionReminderLeadDays.takeIf { it > 0 } ?: DEFAULT_PREP_DAYS,
            onPlan = { request ->
                plannedOccasion = null
                onPlanOccasion(request)
            },
            onToggleFavorite = {
                plannedOccasion = null
                onToggleFavorite(planned.occasion.id)
            },
            onDismiss = { plannedOccasion = null },
            references = catalog.sources.filter { it.id in planned.occasion.sourceIds },
            educationModeEnabled = educationEnabled,
            tasks = tasks,
            holidays = remember(catalog, lunarOffsetDays, planned.epochMillis) {
                val year = PersianDateUtils.of(planned.epochMillis, zone).year
                OccasionPlanner.holidayDates(catalog, listOf(year - 1, year, year + 1), lunarOffsetDays, zone)
            },
            thursdayClosed = thursdayWeekendEnabled,
            onCreatePreparation = onCreatePreparation,
        )
    }

    val isAwayFromToday = monthOffset != 0 || selectedDate != todayDate
    val yearScope = viewMode == CalendarViewMode.YEAR || viewMode == CalendarViewMode.OCCASIONS

    Column(modifier.fillMaxSize()) {
        CalendarCommandCard(
            rtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
            todayEpoch = todayEpoch,
            languageTag = languageTag,
            numeralMode = numeralMode,
            lunarOffsetDays = lunarOffsetDays,
            lunarAnchors = catalog.lunarAnchors,
            monthLabel = if (yearScope) {
                TextNormalizer.formatDigits(monthData.year.toString(), numeralMode)
            } else {
                TextNormalizer.formatDigits(
                    stringResource(R.string.calendar_month_year, PersianDateUtils.monthName(monthData.monthIndex, languageTag), monthData.year),
                    numeralMode,
                )
            },
            yearScope = yearScope,
            isAwayFromToday = isAwayFromToday,
            selectedViewMode = viewMode,
            onSelectViewMode = { viewMode = it },
            onPrevious = { monthOffset -= if (yearScope) 12 else 1 },
            onNext = { monthOffset += if (yearScope) 12 else 1 },
            onToday = {
                monthOffset = 0
                selectedIsoDate = todayDate.toString()
            },
            onOpenGoToDate = { showGoToDate = true },
        )

        val stillViews = LocalReduceMotion.current
        AnimatedContent(
            targetState = viewMode,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = { if (stillViews) IosMotion.none() else IosMotion.view() },
            label = "calendarView",
        ) { shownMode -> Column(Modifier.fillMaxSize()) { when (shownMode) {
            CalendarViewMode.MONTH -> {
                // One scroll axis for the whole month view: weekday header, the day grid and the
                // selected-day card are items of a single LazyColumn. The old layout nested a
                // vertically scrolling card under a weighted lazy grid, which trapped scroll
                // gestures and crushed the grid in landscape (docs/UI_COUNCIL_REVIEW.md, C-3).
                // 42 fixed cells do not need a lazy grid, so the month is plain rows now.
                val monthList = rememberLazyListState()
                LazyColumn(
                    state = monthList,
                    modifier = Modifier.fillMaxWidth().weight(1f).iosTopFade(monthList),
                    contentPadding = PaddingValues(bottom = MarbleSpacing.lg + LocalGlassNavInset.current),
                    verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
                ) {
                    item {
                        IosGroup(
                            Modifier.padding(horizontal = MarbleSpacing.lg),
                            contentPadding = PaddingValues(horizontal = MarbleSpacing.sm, vertical = MarbleSpacing.md),
                        ) {
                            WeekdayHeader(weekStartsSaturday, thursdayWeekendEnabled)
                            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                            val still = LocalReduceMotion.current
                            AnimatedContent(
                                targetState = monthData,
                                contentKey = { it.year * 12 + it.monthIndex },
                                transitionSpec = {
                                    val forward = targetState.year * 12 + targetState.monthIndex > initialState.year * 12 + initialState.monthIndex
                                    if (still) IosMotion.none() else IosMotion.turn(forward, rtl)
                                },
                                modifier = Modifier.monthSwipe(rtl) { step -> monthOffset += step },
                                label = "month",
                            ) { month -> Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                month.cells.chunked(7).forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        week.forEach { cell ->
                                            Box(Modifier.weight(1f)) {
                                                val dayOccasions = index.on(cell.year, cell.month, cell.day)
                                                val isWeekend = cell.weekdayIndex == 6 || (thursdayWeekendEnabled && cell.weekdayIndex == 5)
                                                DayCellView(
                                                    cell = cell,
                                                    occasions = dayOccasions,
                                                    isWeekend = isWeekend,
                                                    hasFavorite = dayOccasions.any { it.id in favoriteOccasionIds },
                                                    selected = Instant.ofEpochMilli(cell.epochMillis).atZone(zone).toLocalDate() == selectedDate,
                                                    languageTag = languageTag,
                                                    onClick = {
                                                        val clicked = Instant.ofEpochMilli(cell.epochMillis).atZone(zone).toLocalDate()
                                                        selectedIsoDate = clicked.toString()
                                                        if (!cell.inDisplayedMonth) monthOffset = monthOffsetFor(clicked, zone, todayEpoch)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            } }
                        }
                    }
                    item {
                        SelectedDayCard(
                            date = selectedDate,
                            todayDate = todayDate,
                            persian = selectedPersian,
                            occasions = selectedOccasions,
                            monthBloom = monthBloom,
                            tasks = matchingTasks,
                            languageTag = languageTag,
                            numeralMode = numeralMode,
                            lunarOffsetDays = lunarOffsetDays,
                            lunarAnchors = catalog.lunarAnchors,
                            favoriteOccasionIds = favoriteOccasionIds,
                            onToggleFavorite = onToggleFavorite,
                            onPlanOccasion = { occasion, epoch -> plannedOccasion = PlannedOccasion(occasion, epoch) },
                            onBloomOccasionClick = { day, occasion ->
                                val epoch = PersianDateUtils.startOfJalaliDay(
                                    monthData.year, monthData.monthIndex, day, zone,
                                )
                                if (epoch != null) {
                                    selectedIsoDate = Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate().toString()
                                    plannedOccasion = PlannedOccasion(occasion, epoch)
                                }
                            },
                            onAddTask = { onAddTask(selectedDate) },
                            onOpenWorkday = { showWorkday = true },
                            onOpenTask = onOpenTask,
                            modifier = Modifier.padding(horizontal = MarbleSpacing.lg),
                        )
                    }
                }
            }

            CalendarViewMode.AGENDA -> {
                val agenda = remember(monthData.cells, index) {
                    monthData.cells.filter { cell ->
                        cell.inDisplayedMonth && (cell.taskCount > 0 || index.on(cell.year, cell.month, cell.day).isNotEmpty())
                    }
                }
                val monthHolidayDays = remember(agenda, index) {
                    agenda.count { cell -> index.on(cell.year, cell.month, cell.day).any(Occasion::isHoliday) }
                }
                val monthTasksCount = remember(monthData.cells) {
                    monthData.cells.filter { it.inDisplayedMonth }.sumOf { it.taskCount }
                }
                if (agenda.isEmpty()) {
                    EmptyMessage(stringResource(R.string.calendar_no_events), Modifier.weight(1f))
                } else {
                    val summary = listOfNotNull(
                        stringResource(R.string.calendar_month_summary, agenda.size),
                        stringResource(R.string.calendar_holidays_count, monthHolidayDays).takeIf { monthHolidayDays > 0 },
                        stringResource(R.string.calendar_tasks_count, monthTasksCount).takeIf { monthTasksCount > 0 },
                    ).joinToString(" · ")
                    val agendaList = rememberLazyListState()
                    LazyColumn(
                        state = agendaList,
                        modifier = Modifier.fillMaxWidth().weight(1f).iosTopFade(agendaList),
                        contentPadding = PaddingValues(
                            start = MarbleSpacing.lg,
                            end = MarbleSpacing.lg,
                            bottom = MarbleSpacing.lg + LocalGlassNavInset.current,
                        ),
                    ) {
                        item(key = "summary") {
                            IosSectionHeader(TextNormalizer.formatDigits(summary, numeralMode), Modifier.padding(bottom = MarbleSpacing.sm))
                        }
                        itemsIndexed(agenda, key = { _, cell -> cell.epochMillis }) { position, cell ->
                            AgendaRow(
                                cell = cell,
                                occasions = index.on(cell.year, cell.month, cell.day),
                                languageTag = languageTag,
                                numeralMode = numeralMode,
                                first = position == 0,
                                last = position == agenda.lastIndex,
                                onClick = {
                                    val date = Instant.ofEpochMilli(cell.epochMillis).atZone(zone).toLocalDate()
                                    selectedIsoDate = date.toString()
                                    monthOffset = monthOffsetFor(date, zone, todayEpoch)
                                    viewMode = CalendarViewMode.MONTH
                                },
                            )
                        }
                    }
                }
            }

            CalendarViewMode.OCCASIONS -> {
                Column(Modifier.fillMaxWidth().weight(1f)) {
                    val lunarNote = stringResource(R.string.calendar_lunar_note)
                    OccasionBrowseToolbar(
                        year = monthData.year,
                        academicYear = educationEnabled && academicYear,
                        visibleCount = upcomingOccasions.size,
                        numeralMode = numeralMode,
                        searchOpen = occasionSearchOpen,
                        activeFilterCount = activeFilterCount,
                        canExport = upcomingOccasions.isNotEmpty() && !exportInProgress,
                        exportInProgress = exportInProgress,
                        onToggleSearch = {
                            occasionSearchOpen = !occasionSearchOpen
                            if (!occasionSearchOpen) occasionQuery = ""
                        },
                        onOpenFilters = { showFilters = true },
                        onExport = {
                            val entries = upcomingOccasions.mapNotNull { dated ->
                                val epoch = PersianDateUtils.startOfJalaliDay(dated.year, dated.month, dated.day, zone) ?: return@mapNotNull null
                                val occasion = dated.occasion
                                val notes = buildList {
                                    add(context.getString(evidenceLabelRes(occasion.evidence)))
                                    add(occasion.note(languageTag))
                                    add(catalog.sources.filter { it.id in occasion.sourceIds }.joinToString("\n") { it.url })
                                    if (occasion.calendar == OccasionCalendar.LUNAR) add(lunarNote)
                                }.filter { it.isNotBlank() }.joinToString("\n")
                                CalendarExportEntry(occasion.id, occasion.title(languageTag),
                                    Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate(), notes, occasion.durationDays)
                            }
                            val scopeLabel = if (educationEnabled && academicYear) "${monthData.year}-${monthData.year + 1}" else monthData.year.toString()
                            onExport(CalendarExportRequest("MarbleDo-$scopeLabel.ics", entries))
                        },
                    )
                    AnimatedVisibility(
                        visible = occasionSearchOpen || occasionQuery.isNotBlank(),
                        enter = IosMotion.unfold(),
                        exit = IosMotion.fold(),
                    ) {
                        IosSearchField(
                            value = occasionQuery,
                            onValueChange = { occasionQuery = it },
                            placeholder = stringResource(R.string.calendar_search_occasions),
                            clearLabel = stringResource(R.string.calendar_search_clear),
                            modifier = Modifier.padding(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.xs),
                        )
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "scope") {
                            IosChip(
                                selected = upcomingOnly,
                                onClick = { upcomingOnly = !upcomingOnly },
                                label = { Text(stringResource(R.string.calendar_filter_upcoming_only)) },
                            )
                        }
                        item(key = "favorites") {
                            IosChip(
                                selected = favoritesOnly,
                                onClick = { favoritesOnly = !favoritesOnly },
                                label = {
                                    Text(
                                        TextNormalizer.formatDigits(
                                            stringResource(R.string.calendar_filter_favorites, favoriteOccasionsCount),
                                            numeralMode,
                                        ),
                                    )
                                },
                                leadingIcon = { Icon(Icons.Outlined.StarBorder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            )
                        }
                        item(key = "holidays") {
                            IosChip(selected = holidaysOnly, onClick = { holidaysOnly = !holidaysOnly },
                                label = { Text(stringResource(R.string.calendar_filter_holidays)) })
                        }
                        item(key = "culture") {
                            IosChip(selected = culturalOnly, onClick = { culturalOnly = !culturalOnly },
                                label = { Text(stringResource(R.string.calendar_filter_culture)) })
                        }
                        if (educationEnabled) {
                            item(key = "school") {
                                IosChip(selected = educationOnly, onClick = { educationOnly = !educationOnly },
                                    label = { Text(stringResource(R.string.calendar_filter_school)) })
                            }
                            item(key = "academic") {
                                IosChip(selected = academicYear, onClick = { academicYear = !academicYear },
                                    label = { Text(stringResource(R.string.calendar_academic_scope)) })
                            }
                            item(key = "programs") {
                                IosTextButton(onClick = { showPrograms = true }) { Text(stringResource(R.string.school_programs_title)) }
                            }
                        }
                        if (activeFilterCount > 0 || occasionQuery.isNotBlank()) {
                            item(key = "reset") {
                                IosTextButton(onClick = {
                                    occasionQuery = ""
                                    filterCategory = null
                                    filterCalendar = null
                                    filterCulture = null
                                    favoritesOnly = false
                                    holidaysOnly = false
                                    culturalOnly = false
                                    educationOnly = false
                                    academicYear = false
                                    occasionMonth = null
                                    upcomingOnly = true
                                }) { Text(stringResource(R.string.calendar_filters_reset)) }
                            }
                        }
                    }
                    if (monthCounts.size > 1) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            item(key = "all-months") {
                                IosChip(
                                    selected = occasionMonth == null,
                                    onClick = { occasionMonth = null },
                                    label = { Text(stringResource(R.string.calendar_month_all)) },
                                )
                            }
                            items((1..12).filter { (monthCounts[it] ?: 0) > 0 }, key = { it }) { month ->
                                IosChip(
                                    selected = occasionMonth == month,
                                    onClick = { occasionMonth = if (occasionMonth == month) null else month },
                                    label = {
                                        Text(
                                            TextNormalizer.formatDigits(
                                                "${PersianDateUtils.monthName(month, languageTag)} ${monthCounts[month] ?: 0}",
                                                numeralMode,
                                            ),
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    if (occasionListIsEmpty(monthGroups)) {
                        EmptyMessage(
                            stringResource(
                                when {
                                    occasionQuery.isNotBlank() -> R.string.calendar_no_matching_occasions
                                    occasionMonth != null -> R.string.calendar_no_month_occasions
                                    else -> R.string.calendar_no_year_occasions
                                },
                            ),
                            Modifier.weight(1f),
                        )
                    } else {
                        val occasionList = rememberLazyListState()
                        LazyColumn(
                            state = occasionList,
                            modifier = Modifier.weight(1f).iosTopFade(occasionList),
                            contentPadding = PaddingValues(
                                start = MarbleSpacing.lg,
                                end = MarbleSpacing.lg,
                                bottom = MarbleSpacing.lg + LocalGlassNavInset.current,
                            ),
                        ) {
                            monthGroups.forEach { group ->
                                item(key = "occasions-month-${group.month}-${group.year}") {
                                    OccasionMonthHeader(
                                        month = group.month,
                                        languageTag = languageTag,
                                        count = group.rows.size,
                                        numeralMode = numeralMode,
                                    )
                                }
                                val expanded = group.month in expandedMonthSet || occasionQuery.isNotBlank()
                                val shown = if (expanded) group.rows else group.rows.take(OCCASIONS_PER_MONTH)
                                val foldable = group.rows.size > OCCASIONS_PER_MONTH && occasionQuery.isBlank()
                                itemsIndexed(shown, key = { _, it -> "${it.year}-${it.month}-${it.day}-${it.occasion.id}" }) { position, dated ->
                                    val rowEpoch = remember(dated.year, dated.month, dated.day, zone) {
                                        PersianDateUtils.startOfJalaliDay(dated.year, dated.month, dated.day, zone)
                                    }
                                    val rowWeekday = remember(dated.year, dated.month, dated.day, zone) {
                                        weekdayIndexFor(dated.year, dated.month, dated.day, zone)
                                    }
                                    OccasionRow(
                                        first = position == 0,
                                        last = position == shown.lastIndex && !foldable,
                                        day = dated.day,
                                        occasion = dated.occasion,
                                        languageTag = languageTag,
                                        numeralMode = numeralMode,
                                        weekdayIndex = rowWeekday,
                                        isFavorite = dated.occasion.id in favoriteOccasionIds,
                                        daysUntil = rowEpoch?.let { epoch ->
                                            ChronoUnit.DAYS.between(
                                                todayDate,
                                                Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate(),
                                            )
                                        },
                                        onToggleFavorite = { onToggleFavorite(dated.occasion.id) },
                                        onPlan = rowEpoch?.let { epoch ->
                                            { plannedOccasion = PlannedOccasion(dated.occasion, epoch) }
                                        },
                                    )
                                }
                                if (foldable) {
                                    item(key = "occasions-more-${group.month}") {
                                        IosRow(
                                            title = if (expanded) {
                                                stringResource(R.string.calendar_show_less)
                                            } else {
                                                TextNormalizer.formatDigits(
                                                    stringResource(R.string.calendar_show_more_occasions, group.rows.size - OCCASIONS_PER_MONTH),
                                                    numeralMode,
                                                )
                                            },
                                            titleColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.iosCell(first = false, last = true),
                                            onClick = {
                                                val next = if (expanded) expandedMonthSet - group.month else expandedMonthSet + group.month
                                                expandedMonths = next.joinToString(",")
                                            },
                                            trailing = { IosExpandChevron(expanded) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.YEAR -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 108.dp),
                    modifier = Modifier.weight(1f).padding(horizontal = MarbleSpacing.lg),
                    contentPadding = PaddingValues(bottom = MarbleSpacing.lg + LocalGlassNavInset.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items((1..12).toList()) { month ->
                        val monthRows = remember(index, monthData.year, month) {
                            index.forMonth(monthData.year, month)
                        }
                        val count = monthRows.size
                        val holidayCount = monthRows.count { it.second.isHoliday }
                        val isCurrentMonth = month == monthData.monthIndex
                        val colors = MaterialTheme.colorScheme
                        Surface(
                            onClick = {
                                monthOffset += month - monthData.monthIndex
                                viewMode = CalendarViewMode.MONTH
                            },
                            shape = MaterialTheme.shapes.extraLarge,
                            color = colors.surface,
                            modifier = Modifier.heightIn(min = 104.dp),
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
                            ) {
                                Text(
                                    PersianDateUtils.monthName(month, languageTag),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrentMonth) colors.primary else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    TextNormalizer.formatDigits(stringResource(R.string.calendar_occasions_short, count), numeralMode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (holidayCount > 0) {
                                    Text(
                                        TextNormalizer.formatDigits(stringResource(R.string.calendar_holidays_count, holidayCount), numeralMode),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.error,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } } }
    }
}

/** True when the browsable list has nothing left to show. */
private fun occasionListIsEmpty(groups: List<OccasionMonthGroup>): Boolean = groups.all { it.rows.isEmpty() }

/**
 * The calendar's header: the month as a large title with today's three dates above it, the two
 * arrows, the four views and the two shortcuts. It sits on the page, not in a card.
 */
@Composable
private fun CalendarCommandCard(
    rtl: Boolean,
    todayEpoch: Long,
    languageTag: String,
    numeralMode: NumeralMode,
    lunarOffsetDays: Int,
    lunarAnchors: LunarAnchors?,
    monthLabel: String,
    yearScope: Boolean,
    isAwayFromToday: Boolean,
    selectedViewMode: CalendarViewMode,
    onSelectViewMode: (CalendarViewMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onOpenGoToDate: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = MarbleSpacing.lg).padding(top = MarbleSpacing.md, bottom = MarbleSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
        ) {
            // Tapping the month title is the go-to-date action; it is labelled as such
            // instead of also carrying a duplicate edit button in this row (C-1).
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(
                        onClickLabel = stringResource(R.string.calendar_go_to_date),
                        role = Role.Button,
                        onClick = onOpenGoToDate,
                    )
                    .padding(horizontal = MarbleSpacing.xs),
            ) {
                Text(
                    PersianDateUtils.tripleDate(todayEpoch, languageTag, numeralMode, lunarOffsetDays, lunarAnchors = lunarAnchors),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val still = LocalReduceMotion.current
                AnimatedContent(
                    targetState = monthLabel,
                    transitionSpec = { if (still) IosMotion.none() else IosMotion.swap() },
                    label = "calendarMonthLabel",
                ) { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            CalendarStepButton(
                icon = if (rtl) Icons.Outlined.ChevronRight else Icons.Outlined.ChevronLeft,
                description = stringResource(if (yearScope) R.string.calendar_previous_year else R.string.calendar_previous_month),
                onClick = onPrevious,
            )
            CalendarStepButton(
                icon = if (rtl) Icons.Outlined.ChevronLeft else Icons.Outlined.ChevronRight,
                description = stringResource(if (yearScope) R.string.calendar_next_year else R.string.calendar_next_month),
                onClick = onNext,
            )
        }

        CalendarViewSwitch(
            selected = selectedViewMode,
            onSelect = onSelectViewMode,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
            // Filled while the page shows another day, so the way back is the loudest thing here.
            IosChip(
                selected = isAwayFromToday,
                onClick = onToday,
                leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(R.string.calendar_today), maxLines = 1) },
            )
            IosChip(
                selected = false,
                onClick = onOpenGoToDate,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(R.string.calendar_go_to_date), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun CalendarStepButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IosCircleButton(icon = icon, contentDescription = description, onClick = onClick)
}

/** The four views as one segmented control. */
@Composable
private fun CalendarViewSwitch(selected: CalendarViewMode, onSelect: (CalendarViewMode) -> Unit) {
    IosSegmentedControl(
        options = CalendarViewMode.entries.map { mode ->
            when (mode) {
                CalendarViewMode.MONTH -> stringResource(R.string.calendar_view_month)
                CalendarViewMode.AGENDA -> stringResource(R.string.calendar_view_agenda)
                CalendarViewMode.OCCASIONS -> stringResource(R.string.calendar_view_occasions)
                CalendarViewMode.YEAR -> stringResource(R.string.calendar_view_year)
            }
        },
        selectedIndex = CalendarViewMode.entries.indexOf(selected),
        onSelect = { onSelect(CalendarViewMode.entries[it]) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OccasionBrowseToolbar(
    year: Int,
    academicYear: Boolean,
    visibleCount: Int,
    numeralMode: NumeralMode,
    searchOpen: Boolean,
    activeFilterCount: Int,
    canExport: Boolean,
    exportInProgress: Boolean,
    onToggleSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = MarbleSpacing.lg + MarbleSpacing.xs, end = MarbleSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                TextNormalizer.formatDigits(
                    if (academicYear) stringResource(R.string.calendar_academic_year, year, year + 1)
                    else stringResource(R.string.calendar_all_year_occasions, year),
                    numeralMode,
                ),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                TextNormalizer.formatDigits(stringResource(R.string.calendar_year_occasions_count, visibleCount), numeralMode),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IosIconButton(onClick = onToggleSearch) {
            Icon(
                if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                contentDescription = stringResource(R.string.calendar_search_occasions),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Box {
            IosIconButton(onClick = onOpenFilters) {
                Icon(
                    Icons.Outlined.FilterAlt,
                    contentDescription = stringResource(R.string.calendar_filters_title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (activeFilterCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 4.dp),
                ) {
                    Text(
                        TextNormalizer.formatDigits(activeFilterCount.toString(), numeralMode),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 5.dp).padding(bottom = 1.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        IosIconButton(onClick = onExport, enabled = canExport && !exportInProgress) {
            if (exportInProgress) {
                IosSpinner()
            } else {
                Icon(
                    Icons.Outlined.IosShare,
                    contentDescription = stringResource(R.string.calendar_export_ics),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/**
 * A flick over the grid turns the month, the way a page is turned in the reading direction. It is
 * counted when the finger lifts, so a slow drag that comes back changes nothing.
 */
private fun Modifier.monthSwipe(rtl: Boolean, onStep: (Int) -> Unit): Modifier = pointerInput(rtl) {
    var travelled = 0f
    detectHorizontalDragGestures(
        onDragStart = { travelled = 0f },
        onDragEnd = {
            if (abs(travelled) > 56.dp.toPx()) onStep(if ((travelled > 0f) == rtl) 1 else -1)
        },
    ) { change, amount ->
        change.consume()
        travelled += amount
    }
}

@Composable
private fun WeekdayHeader(weekStartsSaturday: Boolean, thursdayWeekendEnabled: Boolean) {
    val order = if (weekStartsSaturday) (0..6).toList() else listOf(1, 2, 3, 4, 5, 6, 0)
    val labels = listOf(
        R.string.calendar_sat, R.string.calendar_sun, R.string.calendar_mon, R.string.calendar_tue,
        R.string.calendar_wed, R.string.calendar_thu, R.string.calendar_fri,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = MarbleSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        order.forEach { weekdayIndex ->
            val isWeekend = weekdayIndex == 6 || (thursdayWeekendEnabled && weekdayIndex == 5)
            Text(
                stringResource(labels[weekdayIndex]),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = if (isWeekend) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun DayCellView(
    cell: DayCell,
    occasions: List<Occasion>,
    isWeekend: Boolean,
    hasFavorite: Boolean,
    selected: Boolean,
    languageTag: String,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val isHoliday = occasions.any(Occasion::isHoliday)
    val colors = MaterialTheme.colorScheme
    val numeralMode = LocalNumeralMode.current
    // The day number sits in its own circle. Filling the whole cell made every selected day read as
    // a big block and made today and the selection fight over the same colour.
    val numberBackground = when {
        selected -> colors.primary
        cell.isToday -> colors.primaryContainer
        else -> Color.Transparent
    }
    // Out-of-month days are de-emphasised by *tone*, not by opacity. A 32% ink computed to about
    // 2:1 against the grid — visible enough to look intentional, too faint to read as a day, which
    // is the "numbers missing from the calendar" report. 62% keeps them clearly secondary while
    // clearing 4.5:1 in both the light and the dark scheme.
    val targetForeground = when {
        selected -> colors.onPrimary
        cell.isToday -> colors.onPrimaryContainer
        !cell.inDisplayedMonth -> colors.onSurface.copy(alpha = 0.62f)
        // Closed days are red, as on every printed Iranian calendar, under the red name of their
        // column. A greyed Friday looked like a day of the next month. A holiday is bold as well.
        isHoliday || isWeekend -> colors.error
        else -> colors.onSurface
    }
    val animatedBackground by animateColorAsState(numberBackground, MarbleMotion.fastEffects(), label = "dayCellBackground")
    val animatedForeground by animateColorAsState(targetForeground, MarbleMotion.fastEffects(), label = "dayCellForeground")
    val background = if (reduceMotion) numberBackground else animatedBackground
    val foreground = if (reduceMotion) targetForeground else animatedForeground
    val holidayLabel = stringResource(R.string.calendar_holiday_badge)
    val tasksLabel = stringResource(R.string.calendar_cell_tasks, cell.taskCount)
    val todayLabel = stringResource(R.string.calendar_today_marker)
    val monthLabel = PersianDateUtils.monthName(cell.month, languageTag)
    // Full spoken date ("12 Farvardin, today, official holiday, 2 tasks"), not a bare number (C-6).
    val cellDescription = listOfNotNull(
        TextNormalizer.formatDigits("${cell.day} $monthLabel", numeralMode),
        todayLabel.takeIf { cell.isToday },
        holidayLabel.takeIf { isHoliday },
        tasksLabel.takeIf { cell.taskCount > 0 },
    ).joinToString(", ")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) { contentDescription = cellDescription; this.selected = selected }
            .clickable(onClick = onClick, role = Role.Button)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(background)
                .then(
                    if (cell.isToday && !selected) {
                        Modifier.border(1.5.dp, colors.primary, CircleShape)
                    } else if (hasFavorite && cell.inDisplayedMonth && !selected) {
                        // A 1 dp hairline at 35% is a smudge on a light grid; 65% keeps it a ring.
                        Modifier.border(1.dp, colors.primary.copy(alpha = 0.65f), CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                TextNormalizer.formatDigits(cell.day.toString(), numeralMode),
                color = foreground,
                style = MarbleTextStyles.cellNumber,
                fontWeight = if (cell.isToday || isHoliday || selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        // One tidy strip: at most three dots, one per distinct category, plus a task dot (V-6).
        // The strip keeps its height when it is empty, so every week of the month is equally tall.
        Box(Modifier.height(8.dp), contentAlignment = Alignment.Center) {
            if (cell.inDisplayedMonth) EnhancedDayBloomDot(occasions = occasions, taskCount = cell.taskCount)
        }
    }
}

@Composable
private fun SelectedDayCard(
    date: LocalDate,
    todayDate: LocalDate,
    persian: PersianDate,
    occasions: List<Occasion>,
    monthBloom: List<Pair<Int, Occasion>>,
    tasks: List<Task>,
    languageTag: String,
    numeralMode: NumeralMode,
    lunarOffsetDays: Int,
    lunarAnchors: LunarAnchors?,
    favoriteOccasionIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onPlanOccasion: (Occasion, Long) -> Unit,
    onBloomOccasionClick: (Int, Occasion) -> Unit,
    onAddTask: () -> Unit,
    onOpenWorkday: () -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val epoch = remember(date, persian.year, persian.month, persian.day) {
        PersianDateUtils.startOfJalaliDay(persian.year, persian.month, persian.day) ?: System.currentTimeMillis()
    }
    val secondaryDates = remember(epoch, languageTag, numeralMode, lunarOffsetDays, zone, lunarAnchors) {
        val day = Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate()
        val month = PersianDateUtils.gregorianMonthNames(languageTag)[day.monthValue - 1]
        val gregorian = if (languageTag == "fa") "${day.dayOfMonth} $month ${day.year}" else "$month ${day.dayOfMonth}, ${day.year}"
        val lunar = PersianDateUtils.lunarDate(epoch, languageTag, NumeralMode.LATIN, lunarOffsetDays, zone, lunarAnchors)
        TextNormalizer.formatDigits("$gregorian  ·  $lunar", numeralMode)
    }
    val daysDelta = remember(date, todayDate) { ChronoUnit.DAYS.between(todayDate, date) }
    val isHoliday = occasions.any(Occasion::isHoliday)
    val colors = MaterialTheme.colorScheme
    // No nested scroll and no height cap: the month view's single LazyColumn scrolls these
    // blocks together with the page (docs/UI_COUNCIL_REVIEW.md, C-3).
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap)) {
        IosGroup {
            // The day opens with its own number tile: the eye lands on "which day is this?" before
            // it starts reading the two other calendars underneath.
            Row(
                Modifier.fillMaxWidth().padding(IosMetrics.inset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
            ) {
                Column(
                    Modifier
                        .width(58.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(if (isHoliday) IosColors.Red else IosColors.Blue)
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        PersianDateUtils.monthName(persian.month, languageTag),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        TextNormalizer.formatDigits(persian.day.toString(), numeralMode),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        PersianDateUtils.fullDateWithWeekday(epoch, languageTag, numeralMode),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        secondaryDates,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    val state = listOfNotNull(
                        TextNormalizer.formatDigits(daysLeftLabel(daysDelta), numeralMode).takeIf { daysDelta >= 0L },
                        stringResource(R.string.calendar_holiday_badge).takeIf { isHoliday },
                    )
                    if (state.isNotEmpty()) {
                        Text(
                            state.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isHoliday) colors.error else colors.primary,
                        )
                    }
                }
            }
            // The two things a day card is for, said in words: add a task, or jump to the next
            // working day. Two bare round icons used to sit here with no label at all.
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.calendar_quick_add),
                icon = Icons.Outlined.Add,
                iconColor = IosColors.Green,
                chevron = true,
                onClick = onAddTask,
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.calendar_workday_title),
                icon = Icons.Outlined.WorkOutline,
                iconColor = IosColors.Brown,
                chevron = true,
                onClick = onOpenWorkday,
            )
        }

        IosGroup(header = stringResource(R.string.calendar_day_occasions_label)) {
            if (occasions.isEmpty()) DayNote(stringResource(R.string.calendar_no_occasions))
            occasions.forEachIndexed { index, occasion ->
                if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                val category = stringResource(categoryLabelRes(occasion.category))
                IosRow(
                    title = occasion.title(languageTag),
                    subtitle = if (occasion.isHoliday) "$category · ${stringResource(R.string.calendar_holiday_badge)}" else category,
                    icon = occasionIcon(occasion.category),
                    iconColor = occasionTile(occasion.category, occasion.isHoliday),
                    chevron = true,
                    onClickLabel = stringResource(R.string.calendar_plan_action),
                    onClick = { onPlanOccasion(occasion, epoch) },
                    trailing = { FavoriteStar(occasion.id in favoriteOccasionIds) { onToggleFavorite(occasion.id) } },
                )
            }
        }

        IosGroup(
            header = stringResource(R.string.calendar_day_tasks_label),
            headerTrailing = {
                if (tasks.isNotEmpty()) {
                    Text(
                        TextNormalizer.formatDigits(tasks.size.toString(), numeralMode),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            },
        ) {
            if (tasks.isEmpty()) DayNote(stringResource(R.string.calendar_day_no_tasks))
            val sortedTasks = remember(tasks) { tasks.sortedBy { it.dueAtEpochMillis ?: Long.MAX_VALUE } }
            val allDayLabel = stringResource(R.string.calendar_all_day)
            sortedTasks.take(MAX_DAY_CARD_TASKS).forEachIndexed { index, task ->
                if (index > 0) IosSeparator()
                val due = task.dueAtEpochMillis
                IosRow(
                    title = task.title,
                    value = when {
                        due == null -> null
                        task.isAllDay -> allDayLabel
                        else -> TextNormalizer.formatDigits(
                            formatClock(Instant.ofEpochMilli(due).atZone(zone).toLocalTime()),
                            numeralMode,
                        )
                    },
                    titleColor = if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
                    chevron = true,
                    onClick = { onOpenTask(task) },
                )
            }
            if (sortedTasks.size > MAX_DAY_CARD_TASKS) {
                IosSeparator()
                DayNote(TextNormalizer.formatDigits(stringResource(R.string.calendar_more_tasks, sortedTasks.size - MAX_DAY_CARD_TASKS), numeralMode))
            }
        }

        if (monthBloom.isNotEmpty()) {
            OccasionBloomStrip(
                monthOccasions = monthBloom,
                languageTag = languageTag,
                onOccasionClick = onBloomOccasionClick,
            )
        }
    }
}

/** The one line a block shows when it has nothing, or nothing more, to list. */
@Composable
private fun DayNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(IosMetrics.inset),
    )
}

@Composable
private fun FavoriteStar(isFavorite: Boolean, onToggle: () -> Unit) {
    IosIconButton(onClick = onToggle) {
        Icon(
            if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.calendar_favorite_remove else R.string.calendar_favorite_add,
            ),
            tint = if (isFavorite) IosColors.Yellow else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** A day number with its weekday, the leading part of a row in a list of days. */
@Composable
private fun DayBadge(day: Int, weekdayIndex: Int, languageTag: String, numeralMode: NumeralMode, isHoliday: Boolean, isToday: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val ink = when {
        isToday -> colors.primary
        isHoliday -> colors.error
        else -> colors.onSurface
    }
    Column(Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            TextNormalizer.formatDigits(day.toString(), numeralMode),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
        Text(
            PersianDateUtils.weekdayShort(weekdayIndex, languageTag),
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday || isHoliday) ink else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Where a separator starts under a row that opens with a [DayBadge]. */
private val DAY_BADGE_SEPARATOR = IosMetrics.inset + 34.dp + IosMetrics.tileGap

@Composable
private fun AgendaRow(
    cell: DayCell,
    occasions: List<Occasion>,
    languageTag: String,
    numeralMode: NumeralMode,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isHoliday = occasions.any(Occasion::isHoliday)
    Column(Modifier.iosCell(first, last)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 60.dp)
                .padding(horizontal = IosMetrics.inset, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
        ) {
            DayBadge(cell.day, cell.weekdayIndex, languageTag, numeralMode, isHoliday, cell.isToday)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                occasions.take(3).forEach { occasion ->
                    Text(
                        occasion.title(languageTag),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (occasion.isHoliday) colors.error else colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val more = listOfNotNull(
                    stringResource(R.string.calendar_today_marker).takeIf { cell.isToday },
                    stringResource(R.string.calendar_more_occasions, occasions.size - 3).takeIf { occasions.size > 3 },
                    stringResource(R.string.calendar_tasks_count, cell.taskCount).takeIf { cell.taskCount > 0 },
                )
                if (more.isNotEmpty()) {
                    Text(
                        TextNormalizer.formatDigits(more.joinToString(" · "), numeralMode),
                        style = if (occasions.isEmpty()) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                        color = if (occasions.isEmpty()) colors.onSurface else colors.onSurfaceVariant,
                    )
                }
            }
            IosChevron()
        }
        if (!last) IosSeparator(startInset = DAY_BADGE_SEPARATOR)
    }
}

/** Month header inside the occasion list; it is what turns a thousand rows into readable chapters. */
@Composable
private fun OccasionMonthHeader(
    month: Int,
    languageTag: String,
    count: Int,
    numeralMode: NumeralMode,
) {
    IosSectionHeader(
        PersianDateUtils.monthName(month, languageTag),
        Modifier.padding(top = MarbleSpacing.xl, bottom = MarbleSpacing.sm),
    ) {
        Text(
            TextNormalizer.formatDigits(stringResource(R.string.calendar_occasions_short, count), numeralMode),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * One occasion in the list: its day, the title with its category and the days left, and the star.
 */
@Composable
private fun OccasionRow(
    first: Boolean,
    last: Boolean,
    day: Int,
    occasion: Occasion,
    languageTag: String,
    numeralMode: NumeralMode,
    weekdayIndex: Int,
    isFavorite: Boolean,
    daysUntil: Long?,
    onToggleFavorite: () -> Unit,
    onPlan: (() -> Unit)?,
) {
    val details = listOfNotNull(
        stringResource(categoryLabelRes(occasion.category)),
        stringResource(R.string.calendar_holiday_badge).takeIf { occasion.isHoliday },
        daysUntil?.takeIf { it >= 0 }?.let { daysLeftLabel(it) },
    ).joinToString(" · ")
    Column(Modifier.iosCell(first, last)) {
        IosRow(
            title = occasion.title(languageTag),
            subtitle = TextNormalizer.formatDigits(details, numeralMode),
            leading = { DayBadge(day, weekdayIndex, languageTag, numeralMode, occasion.isHoliday) },
            chevron = onPlan != null,
            onClickLabel = stringResource(R.string.calendar_plan_action),
            onClick = onPlan,
            trailing = { FavoriteStar(isFavorite, onToggleFavorite) },
        )
        if (!last) IosSeparator(startInset = DAY_BADGE_SEPARATOR)
    }
}

@Composable
private fun daysLeftLabel(days: Long): String = when (days) {
    0L -> stringResource(R.string.calendar_days_today)
    1L -> stringResource(R.string.calendar_days_tomorrow)
    else -> stringResource(R.string.calendar_days_left, days.toInt())
}

@Composable
private fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
    }
}

/**
 * Accent per occasion category. The three hues without a Material role come in light/dark pairs
 * picked for legibility of the small category labels that use them as text color — the previous
 * single hard-coded values failed contrast on one of the two themes (docs/UI_COUNCIL_REVIEW.md, DS-4).
 */
@Composable
fun categoryColor(category: OccasionCategory): Color {
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (category) {
        OccasionCategory.OFFICIAL -> MaterialTheme.colorScheme.primary
        OccasionCategory.NATIONAL -> MaterialTheme.colorScheme.tertiary
        OccasionCategory.RELIGIOUS -> if (darkSurface) Color(0xFF5FD3AE) else Color(0xFF1F7A5C)
        OccasionCategory.PERSONAL -> MaterialTheme.colorScheme.secondary
        OccasionCategory.INTERNATIONAL -> if (darkSurface) Color(0xFF8FB8F8) else Color(0xFF2F62B8)
        OccasionCategory.EDUCATIONAL -> if (darkSurface) Color(0xFFE3B65C) else Color(0xFF8A5A12)
    }
}

/** The glyph of an occasion's icon tile, one per category in every list of the app. */
fun occasionIcon(category: OccasionCategory): ImageVector = when (category) {
    OccasionCategory.OFFICIAL -> Icons.Outlined.AccountBalance
    OccasionCategory.NATIONAL -> Icons.Outlined.Flag
    OccasionCategory.RELIGIOUS -> Icons.Outlined.NightsStay
    OccasionCategory.PERSONAL -> Icons.Outlined.Person
    OccasionCategory.INTERNATIONAL -> Icons.Outlined.Public
    OccasionCategory.EDUCATIONAL -> Icons.Outlined.School
}

/** The tile behind [occasionIcon]. A public holiday is red whatever its category, as on a wall calendar. */
fun occasionTile(category: OccasionCategory, isHoliday: Boolean): Color = if (isHoliday) IosColors.Red else when (category) {
    OccasionCategory.OFFICIAL -> IosColors.Blue
    OccasionCategory.NATIONAL -> IosColors.Green
    OccasionCategory.RELIGIOUS -> IosColors.Teal
    OccasionCategory.PERSONAL -> IosColors.Purple
    OccasionCategory.INTERNATIONAL -> IosColors.Indigo
    OccasionCategory.EDUCATIONAL -> IosColors.Brown
}

internal fun categoryLabelRes(category: OccasionCategory): Int = when (category) {
    OccasionCategory.OFFICIAL -> R.string.calendar_category_official
    OccasionCategory.NATIONAL -> R.string.calendar_category_national
    OccasionCategory.RELIGIOUS -> R.string.calendar_category_religious
    OccasionCategory.PERSONAL -> R.string.calendar_category_personal
    OccasionCategory.INTERNATIONAL -> R.string.calendar_category_international
    OccasionCategory.EDUCATIONAL -> R.string.calendar_category_educational
}

private fun weekdayIndexFor(year: Int, month: Int, day: Int, zone: ZoneId): Int {
    val epoch = PersianDateUtils.startOfJalaliDay(year, month, day, zone) ?: return 0
    return PersianDateUtils.of(epoch, zone).weekdayIndex
}

/** Number of tasks listed in the day card before the "+N more" line. */
private const val MAX_DAY_CARD_TASKS = 6

/** Preparation task lead time used when the user has not picked an occasion reminder lead. */
private const val DEFAULT_PREP_DAYS = 3

/** Persian months between today and [date], used to bring the month grid to the chosen day. */
private fun monthOffsetFor(date: LocalDate, zone: ZoneId, todayEpoch: Long): Int {
    val target = PersianDateUtils.of(date.atStartOfDay(zone).toInstant().toEpochMilli(), zone)
    val today = PersianDateUtils.of(todayEpoch, zone)
    return (target.year * 12 + target.month) - (today.year * 12 + today.month)
}

private fun buildMonth(monthOffset: Int, tasks: List<Task>, zone: ZoneId, weekStartsSaturday: Boolean, nowMillis: Long = System.currentTimeMillis()): MonthData {
    val current = JalaliCalendarMath.persianCalendar(zone).apply {
        timeInMillis = nowMillis
        add(android.icu.util.Calendar.MONTH, monthOffset)
        set(android.icu.util.Calendar.DAY_OF_MONTH, 1)
        set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
        set(android.icu.util.Calendar.MINUTE, 0)
        set(android.icu.util.Calendar.SECOND, 0)
        set(android.icu.util.Calendar.MILLISECOND, 0)
    }
    val month = current.get(android.icu.util.Calendar.MONTH) + 1
    val year = current.get(android.icu.util.Calendar.YEAR)
    val firstDayOfWeek = current.get(android.icu.util.Calendar.DAY_OF_WEEK)
    val firstWeekdayIndex = JalaliCalendarMath.saturdayBasedWeekday(firstDayOfWeek)
    val leadingCells = if (weekStartsSaturday) firstWeekdayIndex else (firstWeekdayIndex + 6) % 7
    val firstCell = (current.clone() as android.icu.util.Calendar).apply { add(android.icu.util.Calendar.DAY_OF_MONTH, -leadingCells) }
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val taskCounts = tasks.asSequence()
        .filter { !it.isArchived }
        .mapNotNull { task -> task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } }
        .groupingBy { it }
        .eachCount()
    val allCells = (0 until 42).map { offset ->
        val day = (firstCell.clone() as android.icu.util.Calendar).apply { add(android.icu.util.Calendar.DAY_OF_MONTH, offset) }
        val epoch = day.timeInMillis
        val localDate = Instant.ofEpochMilli(epoch).atZone(zone).toLocalDate()
        DayCell(
            epochMillis = epoch,
            year = day.get(android.icu.util.Calendar.YEAR),
            month = day.get(android.icu.util.Calendar.MONTH) + 1,
            day = day.get(android.icu.util.Calendar.DAY_OF_MONTH),
            weekdayIndex = JalaliCalendarMath.saturdayBasedWeekday(day.get(android.icu.util.Calendar.DAY_OF_WEEK)),
            inDisplayedMonth = day.get(android.icu.util.Calendar.MONTH) + 1 == month && day.get(android.icu.util.Calendar.YEAR) == year,
            isToday = localDate == today,
            taskCount = taskCounts[localDate] ?: 0,
        )
    }
    val cells = if (allCells.subList(35, 42).none { it.inDisplayedMonth }) allCells.take(35) else allCells
    return MonthData(month, year, cells)
}
