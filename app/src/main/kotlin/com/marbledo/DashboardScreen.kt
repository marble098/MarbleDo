package com.marble098.marbledo

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.marbledo.feature.tasks.taskIsOverdue
import com.marbledo.feature.tasks.taskTickColor
import com.marbledo.feature.tasks.taskTickFill
import com.marbledo.core.designsystem.IosProgressBar
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import com.marbledo.core.designsystem.CounterDigits
import com.marbledo.feature.calendar.LunarAnchors
import com.marbledo.feature.countdown.CountdownCard
import com.marbledo.core.designsystem.IosTitleBar
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import com.marbledo.core.designsystem.IosElevation
import com.marbledo.core.designsystem.IosFilledButton
import com.marbledo.core.designsystem.IosMotion
import com.marbledo.core.designsystem.IosSegmentTrack
import com.marbledo.core.designsystem.IosSinkIndication
import com.marbledo.core.designsystem.IosTick
import com.marbledo.core.designsystem.iosBleed
import com.marbledo.core.designsystem.iosShadow
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.heightIn
import com.marbledo.feature.calendar.occasionTile
import com.marbledo.feature.calendar.occasionIcon
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.DashboardViewMode
import com.marbledo.domain.repository.FinanceRepository
import com.marbledo.domain.repository.FinanceSnapshot
import com.marbledo.feature.tasks.TaskChange
import com.marbledo.feature.tasks.TaskChangeKind
import android.content.Context
import java.time.temporal.ChronoUnit
import com.marbledo.core.designsystem.iosPositive
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSegment
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSearchField
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosMenuItem
import com.marbledo.core.designsystem.IosLargeTitle
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosExpandChevron
import com.marbledo.core.designsystem.IosEmptyState
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosCircleButton
import com.marbledo.core.designsystem.IosChevron
import com.marbledo.core.designsystem.IosButton
import androidx.compose.ui.layout.Layout
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import android.content.Intent
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.Button
import com.marbledo.core.designsystem.IosMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import com.marble098.marbledo.ui.FocusOrbit
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marbledo.core.designsystem.LocalGlassNavInset
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleBox
import com.marbledo.core.designsystem.MarbleGlassSnackbar
import com.marbledo.core.designsystem.MarbleMotion
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.CountdownTheme
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.enabledOccasionCultures
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.OccasionCatalog
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.OccasionPlanRequest
import com.marbledo.feature.calendar.OccasionPlanner
import com.marbledo.feature.calendar.OccasionTemplates
import com.marbledo.feature.calendar.OccasionPlanSheet
import com.marbledo.feature.calendar.OccasionRadarCard
import com.marbledo.feature.calendar.OccasionRecommendation
import com.marbledo.feature.calendar.UpcomingOccasion
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.countdown.CountdownCreateSheet
import com.marbledo.feature.countdown.CountdownFace
import com.marbledo.feature.countdown.CountdownRow
import com.marbledo.feature.countdown.ThemeSwatchRow
import com.marbledo.feature.countdown.countdownThemeLabel as themeLabelOf
import com.marbledo.feature.tasks.TaskEditorSheet
import com.marbledo.feature.tasks.TaskFilter
import com.marbledo.feature.tasks.TaskQuickAddSheet
import com.marbledo.feature.tasks.TaskRowCard
import com.marbledo.feature.tasks.TaskSort
import com.marbledo.feature.tasks.TasksViewModel
import com.marbledo.feature.tasks.localizedTaskDate
import com.marbledo.feature.tasks.localizedTaskDateTime
import com.marbledo.feature.tasks.priorityColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

private enum class TaskGroup(val labelRes: Int) {
    OVERDUE(R.string.dash_group_overdue),
    TODAY(R.string.dash_group_today),
    TOMORROW(R.string.dash_group_tomorrow),
    WEEK(R.string.dash_group_week),
    LATER(R.string.dash_group_later),
    NO_DATE(R.string.dash_group_no_date),
}

private data class GroupedTasks(val group: TaskGroup, val tasks: List<Task>)

/**
 * The four stops of the home page. The screen used to be one endless stack of eleven cards;
 * now each stop is short and has one job, so the list the user came for starts immediately.
 */
private enum class DashboardTab(val labelRes: Int) {
    TODAY(R.string.dash_tab_today),
    WEEK(R.string.dash_tab_week),
    OCCASIONS(R.string.dash_tab_occasions),
    FINANCE(R.string.finance_tab_title),
}

private data class DashboardOccasion(
    val title: String,
    val category: OccasionCategory,
    val isHoliday: Boolean,
)

private const val MAX_DASHBOARD_OCCASIONS = 3

/** Where the task header sits in the Today stop: after the day card, the stops and the occasions. */
private const val TASK_HEADER_INDEX = 3

/** Upcoming occasions listed on the dashboard when the user has starred or has occasions ahead. */
private const val MAX_DASHBOARD_UPCOMING = 4

/**
 * The home page is four short stops, not one endless stack of cards.
 *
 * A compact hero carries the greeting, the three dates and the day's counters, and it stays put
 * above the stops so the date and the progress ring are always one glance away. Under it, one
 * segmented row picks the stop:
 *
 *  * **Today** — the task toolbar and the task list, then the live countdown. Tasks are the reason
 *    the screen exists, so they start immediately and they keep the space.
 *  * **Week** — how the coming days are loaded, plus the day agenda.
 *  * **Occasions** — today's occasions, the ones ahead, and the occasion radar.
 *  * **Finance** — debts and cheques, so money stops living in a separate app.
 *
 * Nothing was removed. What changed is that the three occasion surfaces no longer sit on top of
 * each other on one screen, and the weekly load no longer pushes the task list below the fold.
 */
@Composable
fun DashboardScreen(
    viewModel: TasksViewModel,
    financeRepository: FinanceRepository,
    settings: AppSettings,
    occasionCatalog: OccasionCatalog,
    enabledOccasionCategories: Set<OccasionCategory>,
    onOpenFocus: (Task) -> Unit,
    onOpenCalendar: () -> Unit,
    onAddCategory: (String) -> Unit,
    initialShareText: String? = null,
    initialOpenAdd: Boolean = false,
    onInitialIntentConsumed: () -> Unit = {},
    initialAddDateIso: String? = null,
    onInitialAddDateConsumed: () -> Unit = {},
    pendingEditTaskId: Long? = null,
    onPendingEditTaskConsumed: () -> Unit = {},
    openFinance: Boolean = false,
    onFinanceOpened: () -> Unit = {},
    onCalendarDisplaySelected: (CalendarDisplayMode) -> Unit = {},
    onViewModeChange: (DashboardViewMode) -> Unit = {},
    favoriteOccasionIds: Set<String> = emptySet(),
    onToggleFavoriteOccasion: (String) -> Unit = {},
    initialPlanRequest: OccasionPlanRequest? = null,
    onInitialPlanConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val financeSnapshot by remember(financeRepository) {
        financeRepository.observe()
    }.collectAsStateWithLifecycle(initialValue = FinanceSnapshot())
    val numeralMode = LocalNumeralMode.current
    val zone = remember { ZoneId.systemDefault() }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var sharedText by rememberSaveable { mutableStateOf("") }
    var editingTask by rememberSaveable(stateSaver = Saver<Task?, String>(
        save = { it?.let { task -> Json.encodeToString(task) }.orEmpty() },
        restore = { if (it.isBlank()) null else runCatching { Json.decodeFromString<Task>(it) }.getOrNull() },
    )) { mutableStateOf<Task?>(null) }
    var showCreateCountdown by rememberSaveable { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var addDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var plannedCountdown by rememberSaveable { mutableStateOf(true) }
    val snackbarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var collapsedTaskGroups by rememberSaveable { mutableStateOf("LATER,NO_DATE") }
    // The search field and the category chips stay folded away until they are needed, so the task
    // list starts right under its title instead of under three rows of controls.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var categoriesOpen by rememberSaveable { mutableStateOf(false) }
    var showDayAgenda by rememberSaveable { mutableStateOf(false) }
    var showWeeklyReview by rememberSaveable { mutableStateOf(false) }
    var radarPlan by remember { mutableStateOf<OccasionRecommendation?>(null) }
    // Which stop of the home page is showing. Stored as a name so the value survives process
    // death without leaning on enum serialisation.
    var selectedTabName by rememberSaveable { mutableStateOf(DashboardTab.TODAY.name) }
    val selectedTab = DashboardTab.entries.firstOrNull { it.name == selectedTabName } ?: DashboardTab.TODAY

    LaunchedEffect(initialShareText, initialOpenAdd) {
        if (initialOpenAdd || !initialShareText.isNullOrBlank()) {
            sharedText = initialShareText.orEmpty()
            showQuickAdd = true
            onInitialIntentConsumed()
        }
    }

    LaunchedEffect(initialAddDateIso) {
        if (initialAddDateIso != null) {
            sharedText = ""
            addDateIso = initialAddDateIso
            showQuickAdd = true
            onInitialAddDateConsumed()
        }
    }
    LaunchedEffect(openFinance) {
        if (openFinance) {
            selectedTabName = DashboardTab.FINANCE.name
            onFinanceOpened()
        }
    }
    LaunchedEffect(initialPlanRequest) {
        if (initialPlanRequest != null) {
            if (initialPlanRequest.checklist.isNotEmpty() || initialPlanRequest.planningTag != null) {
                editingTask = OccasionTemplates.draft(initialPlanRequest, zone).copy(countdownTheme = settings.countdownTheme)
            } else {
                sharedText = initialPlanRequest.title
                addDateIso = initialPlanRequest.dateIso
                plannedCountdown = initialPlanRequest.asCountdown
                showQuickAdd = true
            }
            onInitialPlanConsumed()
        }
    }

    LaunchedEffect(pendingEditTaskId, state.allTasks) {
        if (pendingEditTaskId != null) {
            val target = state.allTasks.firstOrNull { it.id == pendingEditTaskId }
            if (target != null) {
                editingTask = target
                onPendingEditTaskConsumed()
            }
        }
    }

    // Every change is confirmed with a short snackbar. Its Undo action reverts the most recent change.
    val undoActionLabel by rememberUpdatedState(stringResource(R.string.dash_undo_action))
    val currentNumerals by rememberUpdatedState(numeralMode)
    LaunchedEffect(viewModel) {
        viewModel.changes.collect { change ->
            val result = snackbarHost.showSnackbar(
                message = TextNormalizer.formatDigits(taskChangeMessage(context, change), currentNumerals),
                actionLabel = if (change.kind == TaskChangeKind.ADD_FAILED) null else undoActionLabel,
                withDismissAction = false,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoLastChange()
        }
    }

    var now by remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(zone, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = ZonedDateTime.now(zone)
                delay(60_000L)
            }
        }
    }
    val todayDateForOccasions = remember(now) { now.toLocalDate() }
    val todayEpoch = remember(zone, todayDateForOccasions) { todayDateForOccasions.atStartOfDay(zone).toInstant().toEpochMilli() }
    val todayPersian = remember(zone, todayEpoch) { PersianDateUtils.today(zone, todayEpoch) }
    val occasionIndex = remember(occasionCatalog, enabledOccasionCategories, settings.lunarOffsetDays, settings.occasionCultureIds, todayPersian.year) {
        OccasionIndex.build(
            catalog = occasionCatalog,
            jalaliYears = listOf(todayPersian.year, todayPersian.year + 1),
            lunarOffsetDays = settings.lunarOffsetDays,
            enabledCategories = enabledOccasionCategories,
            enabledCultures = settings.enabledOccasionCultures(),
            zone = zone,
        )
    }
    val todayOccasions = remember(occasionIndex, todayPersian) {
        occasionIndex.on(todayPersian.year, todayPersian.month, todayPersian.day)
    }
    val activeTasks = remember(state.allTasks) { state.allTasks.filter { !it.isCompleted && !it.isArchived } }
    val nowEpoch = remember(now) { now.toInstant().toEpochMilli() }
    val countdowns = remember(state.allTasks, nowEpoch) {
        state.allTasks
            .filter { !it.isCompleted && !it.isArchived && it.countdownEnabled && (it.dueAtEpochMillis ?: Long.MIN_VALUE) >= nowEpoch }
            .sortedBy { it.dueAtEpochMillis }
    }
    val heroCountdown = countdowns.firstOrNull()
    val favoriteIds = remember(occasionCatalog, settings.favoriteOccasionIds) { occasionCatalog.canonicalFavoriteIds(settings.favoriteOccasionIds) }
    val upcomingOccasions = remember(occasionIndex, todayDateForOccasions, favoriteIds, settings.languageTag) {
        OccasionPlanner.upcoming(
            index = occasionIndex,
            jalaliYears = listOf(todayPersian.year, todayPersian.year + 1),
            nowEpochMillis = todayEpoch,
            favoriteIds = favoriteIds,
            favoritesOnly = favoriteIds.isNotEmpty(),
            limit = MAX_DASHBOARD_UPCOMING,
            zone = zone,
        )
    }
    val groups = remember(state.visibleTasks, zone, todayDateForOccasions) { groupTasks(state.visibleTasks, zone, todayDateForOccasions) }
    val todayOpen = remember(activeTasks, zone, todayDateForOccasions) {
        activeTasks.count { task ->
            task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == todayDateForOccasions } == true
        }
    }
    // The ring is about today: what was due today and is done, and what was ticked off today. The
    // all-time total it used before made a new day start at 90%.
    val todayDone = remember(state.allTasks, zone, todayDateForOccasions) {
        fun isToday(millis: Long?) = millis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == todayDateForOccasions } == true
        state.allTasks.count { it.isCompleted && !it.isArchived && (isToday(it.dueAtEpochMillis) || isToday(it.updatedAtEpochMillis)) }
    }
    val todayTasks = remember(activeTasks, zone, todayDateForOccasions) {
        activeTasks.filter { task ->
            task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == todayDateForOccasions } == true
        }
    }
    // Finishing the last open task of the day deserves a little celebration of its own.
    var previousTodayOpen by remember { mutableIntStateOf(todayOpen) }
    val allDoneMessage = stringResource(R.string.dash_all_done_today)
    LaunchedEffect(todayOpen) {
        if (todayOpen == 0 && previousTodayOpen > 0) {
            snackbarHost.showSnackbar(
                message = allDoneMessage.toString(),
                withDismissAction = true,
            )
        }
        previousTodayOpen = todayOpen
    }
    // stringResource needs composable scope, so the pieces are read here and only the
    // plain-text assembly happens inside the remember block below.
    val shareTitle = stringResource(R.string.dash_share_title)
    val shareSummary = TextNormalizer.formatDigits(stringResource(R.string.dash_summary, todayOpen, todayDone), numeralMode)
    val shareTodayLine = PersianDateUtils.fullDateWithWeekday(todayEpoch, settings.languageTag, numeralMode)
    val shareText = remember(todayTasks, shareTitle, shareSummary, shareTodayLine) {
        buildString {
            append(shareTitle).append("\n")
            append(shareTodayLine).append("\n")
            append(shareSummary)
            todayTasks.forEach { task -> append("\n· ").append(task.title) }
        }
    }
    val categoryChoices = remember(settings.taskCategories) {
        settings.taskCategories.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val homeList = rememberLazyListState()
    val taskHeaderGone by remember { derivedStateOf { homeList.firstVisibleItemIndex > TASK_HEADER_INDEX } }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = homeList,
            modifier = Modifier.fillMaxSize(),
            // The list ends above the floating glass bar (and, on the task stops, above the
            // compact FAB) with room to spare, so the last card can be read in full instead of
            // sitting underneath a wide pill (docs/UI_REFRESH.md, V-4).
            contentPadding = PaddingValues(
                start = MarbleSpacing.lg,
                end = MarbleSpacing.lg,
                top = MarbleSpacing.md,
                bottom = LocalGlassNavInset.current +
                    if (selectedTab == DashboardTab.FINANCE) MarbleSpacing.lg else 72.dp,
            ),
        ) {
            block {
                DailyHeaderCard(
                    todayOpen = todayOpen,
                    completedCount = todayDone,
                    openCount = activeTasks.size,
                    todayEpoch = todayEpoch,
                    currentHour = now.hour,
                    lunarAnchors = occasionCatalog.lunarAnchors,
                    settings = settings,
                    numeralMode = numeralMode,
                    onOpenCalendar = onOpenCalendar,
                    onOpenAgenda = { showDayAgenda = true },
                    onShare = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    },
                                    null,
                                ),
                            )
                        }
                    },
                )
            }

            // Short stops instead of one endless stack: the tasks the user came for start
            // right under this row, and the calmer context lives one tap away on its own stop.
            block {
                DashboardTabRow(
                    selected = selectedTab,
                    onSelect = { tab -> selectedTabName = tab.name },
                )
            }

            when (selectedTab) {
                DashboardTab.TODAY -> {
                    block(key = "near-occasions") {
                        ComingEventsCard(occasionIndex, todayPersian.year, todayEpoch, favoriteIds, settings, zone, onOpenCalendar)
                    }
                    // Tasks are the reason the screen exists, so they come first and they keep the space.
                    block {
                        MarbleBox(padding = MarbleSpacing.lg, gap = MarbleSpacing.sm) {
                            TaskListHeader(
                                title = stringResource(R.string.dash_tasks),
                                count = state.visibleTasks.size,
                                doneCount = state.completedCount,
                                totalCount = state.allTasks.count { !it.isArchived },
                                mode = settings.dashboardViewMode,
                                onSelectMode = onViewModeChange,
                                onAdd = {
                                    sharedText = ""
                                    showQuickAdd = true
                                },
                            )
                        }
                    }
                    block {
                        AnimatedVisibility(visible = searchOpen, enter = IosMotion.unfold(), exit = IosMotion.fold()) {
                            IosSearchField(
                                value = state.query,
                                onValueChange = viewModel::setQuery,
                                placeholder = stringResource(R.string.dash_search_hint),
                                clearLabel = stringResource(R.string.dash_clear_search),
                            )
                        }
                    }
                    block {
                        AnimatedVisibility(
                            visible = categoriesOpen && categoryChoices.isNotEmpty(),
                            enter = IosMotion.unfold(),
                            exit = IosMotion.fold(),
                            modifier = Modifier.iosBleed(),
                        ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                                    contentPadding = PaddingValues(horizontal = MarbleSpacing.lg),
                                ) {
                                    item {
                                        IosChip(
                                            selected = state.selectedCategory == null,
                                            onClick = { viewModel.setCategory(null) },
                                            label = { Text(stringResource(R.string.dash_category_all)) },
                                        )
                                    }
                                    items(categoryChoices) { name ->
                                        IosChip(
                                            selected = state.selectedCategory == name,
                                            onClick = { viewModel.setCategory(name) },
                                            label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        )
                                    }
                                }
                        }
                    }
                    // A labelled tool row. The four glyphs of the old pill row each needed the
                    // user to guess; the chips say what they do, and the current scope is spelled
                    // out on the filter chip instead of a floating label somewhere else.
                    block {
                        Row(
                            modifier = Modifier.iosBleed().horizontalScroll(rememberScrollState()).padding(horizontal = MarbleSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                        ) {
                            ToolChip(
                                icon = Icons.Outlined.Search,
                                label = stringResource(R.string.dash_search),
                                active = searchOpen,
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) viewModel.setQuery("")
                                },
                            )
                            Box {
                                ToolChip(
                                    icon = Icons.Outlined.Tune,
                                    label = filterLabel(state.filter),
                                    active = state.filter != TaskFilter.TODAY,
                                    onClick = { filterMenuExpanded = true },
                                )
                                IosMenu(expanded = filterMenuExpanded, onDismissRequest = { filterMenuExpanded = false }) {
                                    TaskFilter.entries.forEach { filter ->
                                        IosMenuItem(
                                            text = filterLabel(filter),
                                            selected = state.filter == filter,
                                            onClick = { viewModel.setFilter(filter); filterMenuExpanded = false },
                                        )
                                    }
                                }
                            }
                            ToolChip(
                                icon = Icons.Outlined.FilterAlt,
                                label = stringResource(R.string.dash_categories),
                                active = categoriesOpen || state.selectedCategory != null,
                                onClick = { categoriesOpen = !categoriesOpen },
                            )
                            Box {
                                ToolChip(
                                    icon = Icons.Outlined.Sort,
                                    label = stringResource(R.string.dash_sort_menu),
                                    active = false,
                                    onClick = { sortMenuExpanded = true },
                                )
                                IosMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                    TaskSort.entries.forEach { sort ->
                                        IosMenuItem(
                                            text = sortLabel(sort),
                                            selected = state.sortBy == sort,
                                            onClick = { viewModel.setSort(sort); sortMenuExpanded = false },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    block {
                        AnimatedVisibility(
                            visible = state.selectedIds.isNotEmpty(),
                            enter = IosMotion.unfold(),
                            exit = IosMotion.fold(),
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        TextNormalizer.formatDigits(stringResource(R.string.dash_selected_count, state.selectedIds.size), numeralMode),
                                        style = MarbleTextStyles.metaLabel,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IosTextButton(onClick = { viewModel.completeSelected() }) { Text(stringResource(R.string.dash_complete_selected)) }
                                    IosTextButton(onClick = { viewModel.clearSelection() }) { Text(stringResource(R.string.dash_clear_selection)) }
                                }
                            }
                        }
                    }

                    if (groups.isEmpty()) {
                        block {
                            IosEmptyState(
                                icon = Icons.Outlined.CheckCircle,
                                iconColor = IosColors.Blue,
                                title = stringResource(R.string.dash_empty_title),
                                body = stringResource(R.string.dash_empty_body),
                            ) {
                                IosButton(
                                    text = stringResource(R.string.dash_add_first_task),
                                    icon = Icons.Outlined.Add,
                                    onClick = { sharedText = ""; showQuickAdd = true },
                                )
                            }
                        }
                    } else {
                        when (settings.dashboardViewMode) {
                            DashboardViewMode.GRID -> {
                                val gridRows = state.visibleTasks.chunked(2)
                                items(gridRows, key = { row -> row.joinToString("-") { it.id.toString() } }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        row.forEach { task ->
                                            TaskGridCard(
                                                task = task,
                                                overdue = taskIsOverdue(task.isCompleted, task.isArchived, task.dueAtEpochMillis, task.isAllDay, nowEpoch, zone),
                                                selected = task.id in state.selectedIds,
                                                onToggle = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                                    viewModel.toggleCompleted(task)
                                                },
                                                onEdit = { editingTask = task },
                                                onLongPress = { viewModel.toggleSelection(task.id) },
                                                // Two cards of one row end on the same line.
                                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                            )
                                        }
                                        if (row.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            else -> {
                                groups.forEach { grouped ->
                                    val isCollapsed = grouped.group.name in collapsedTaskGroups.split(',').filter(String::isNotBlank)
                                    item(key = "header-${grouped.group.name}") {
                                        TaskGroupHeader(
                                            group = grouped.group,
                                            count = grouped.tasks.size,
                                            expanded = !isCollapsed,
                                            onClick = {
                                                val next = collapsedTaskGroups.split(',').filter(String::isNotBlank).toMutableSet()
                                                if (!next.add(grouped.group.name)) next.remove(grouped.group.name)
                                                collapsedTaskGroups = next.joinToString(",")
                                            },
                                        )
                                    }
                                    if (!isCollapsed) {
                                        if (settings.dashboardViewMode == DashboardViewMode.LIST) {
                                            itemsIndexed(grouped.tasks, key = { _, task -> task.id }) { index, task ->
                                                TaskRowCard(
                                                    // Reordering a list (change of filter, sort or group) is a
                                                    // spatial change, so the rows move to their new place.
                                                    modifier = Modifier.animateItem(
                                                        fadeInSpec = MarbleMotion.effects(),
                                                        placementSpec = MarbleMotion.spatial(),
                                                        fadeOutSpec = MarbleMotion.effects(),
                                                    ),
                                                    task = task,
                                                    first = index == 0,
                                                    last = index == grouped.tasks.lastIndex,
                                                    selected = task.id in state.selectedIds,
                                                    onToggle = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                                        viewModel.toggleCompleted(task)
                                                    },
                                                    onOpenCountdown = { onOpenFocus(task) },
                                                    onEdit = { editingTask = task },
                                                    onArchive = { if (task.isArchived) viewModel.unarchive(task) else viewModel.archive(task) },
                                                    onDelete = { viewModel.delete(task) },
                                                    onPin = { viewModel.editTask(task.copy(isPinned = !task.isPinned)) },
                                                    onToggleCountdown = {
                                                        viewModel.editTask(task.copy(countdownEnabled = !task.countdownEnabled))
                                                    },
                                                    onLongPress = { viewModel.toggleSelection(task.id) },
                                                )
                                            }
                                        } else {
                                            grouped.tasks.forEachIndexed { index, task ->
                                                item(key = "timeline-${task.id}") {
                                                    TaskTimelineItem(
                                                        isFirst = index == 0,
                                                        task = task,
                                                        isLast = index == grouped.tasks.lastIndex,
                                                        selected = task.id in state.selectedIds,
                                                        onToggle = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                                            viewModel.toggleCompleted(task)
                                                        },
                                                        onOpenCountdown = { onOpenFocus(task) },
                                                        onEdit = { editingTask = task },
                                                        onArchive = { if (task.isArchived) viewModel.unarchive(task) else viewModel.archive(task) },
                                                        onDelete = { viewModel.delete(task) },
                                                        onPin = { viewModel.editTask(task.copy(isPinned = !task.isPinned)) },
                                                        onToggleCountdown = {
                                                            viewModel.editTask(task.copy(countdownEnabled = !task.countdownEnabled))
                                                        },
                                                        onLongPress = { viewModel.toggleSelection(task.id) },
                                                    )
                                                }
                                            }
                                        }
                                        item(key = "gap-${grouped.group.name}") { Spacer(Modifier.height(IosMetrics.groupGap)) }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "countdown-header") {
                        IosSectionHeader(
                            stringResource(R.string.dash_countdown_hero),
                            Modifier.padding(top = MarbleSpacing.md, bottom = MarbleSpacing.sm),
                        ) {
                            if (countdowns.isNotEmpty()) IosHeaderCount(TextNormalizer.formatDigits(countdowns.size.toString(), numeralMode))
                        }
                    }

                    // With nothing to count down to, the row that makes one (below) is the whole section.
                    if (heroCountdown != null) when (settings.dashboardViewMode) {
                        DashboardViewMode.GRID -> {
                            // Every countdown becomes a card; the first one is just the most urgent stop.
                            block {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    countdowns.chunked(2).forEach { pair ->
                                        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            pair.forEach { task ->
                                                CountdownCard(
                                                    title = task.title,
                                                    dueAtEpochMillis = task.dueAtEpochMillis ?: 0L,
                                                    themeId = task.countdownTheme,
                                                    onClick = { editingTask = task },
                                                    onLongPress = { onOpenFocus(task) },
                                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            block {
                                IosGroup {
                                    CountdownHero(
                                        task = heroCountdown,
                                        themeId = heroCountdown.countdownTheme.takeIf { CountdownTheme.isKnown(it) } ?: settings.countdownTheme,
                                        calendarLabel = { epoch -> localizedTaskDate(epoch) },
                                        onOpenFocus = { onOpenFocus(heroCountdown) },
                                        onDisableRequested = {
                                            viewModel.editTask(heroCountdown.copy(countdownEnabled = false))
                                        },
                                    )
                                }
                            }
                            if (settings.dashboardViewMode == DashboardViewMode.TIMELINE) {
                                block {
                                    CountdownRoad(
                                        countdowns = countdowns,
                                        nowEpochMillis = nowEpoch,
                                        onOpenFocus = onOpenFocus,
                                        onEdit = { editingTask = it },
                                    )
                                }
                            } else if (countdowns.size > 1) {
                                block {
                                    IosGroup(header = stringResource(R.string.dash_upcoming_countdowns)) {
                                        countdowns.drop(1).forEachIndexed { index, task ->
                                            if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                                            CountdownRow(
                                                title = task.title,
                                                dueAtEpochMillis = task.dueAtEpochMillis ?: 0L,
                                                themeId = task.countdownTheme,
                                                onClick = { editingTask = task },
                                                onLongPress = { onOpenFocus(task) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Adding comes after what is already there, as in every other list.
                    block {
                        IosGroup {
                            IosRow(
                                title = stringResource(R.string.dash_create_countdown),
                                subtitle = stringResource(R.string.dash_countdown_none_title).takeIf { heroCountdown == null },
                                icon = Icons.Outlined.Timer,
                                iconColor = IosColors.Orange,
                                chevron = true,
                                onClick = { showCreateCountdown = true },
                            )
                        }
                    }

                    // Keep planning suggestions available after the task list.
                    block {
                        DailyPlanCard(
                            tasks = state.allTasks,
                            now = now.toInstant(),
                            zone = zone,
                            numeralMode = numeralMode,
                            onStart = onOpenFocus,
                            onEdit = { editingTask = it },
                        )
                    }
                }

                DashboardTab.WEEK -> {
                    block(key = "schedule-timeline") {
                        ScheduleTimeline(activeTasks, nowEpoch, settings, zone, onEdit = { editingTask = it },
                            onEmoji = { task, emoji -> viewModel.editTask(task.copy(timelineEmoji = emoji)) })
                    }
                    // The week is the second stop: how the coming days are loaded, plus the two
                    // entry points that used to sit above the task list as loose pill buttons.
                    // The balance line answers the first question the workload card raises — "is one
                    // day carrying all of this?" — before the user has to count the bars.
                    block {
                        WeekBalanceRow(
                            tasks = state.allTasks,
                            now = now.toInstant(),
                            zone = zone,
                            languageTag = settings.languageTag,
                            numeralMode = numeralMode,
                        )
                    }
                    block {
                        WeeklyWorkloadCard(state.allTasks, now.toInstant(), zone, settings.languageTag,
                            onOpenTask = { editingTask = it },
                            // The week card owns the weekly-review entry point now; the dashboard
                            // header no longer stacks two extra action pills on top of the tasks.
                            onOpenReview = { showWeeklyReview = true },
                            onAdd = { date ->
                                sharedText = ""
                                addDateIso = date.toString()
                                plannedCountdown = false
                                showQuickAdd = true
                            })
                    }
                    // One labelled row instead of a second pill button: the agenda is a place you
                    // go, so the whole row is the target.
                    block {
                        IosGroup {
                            IosRow(
                                title = stringResource(R.string.agenda_title),
                                subtitle = PersianDateUtils.fullDateWithWeekday(todayEpoch, settings.languageTag, numeralMode),
                                icon = Icons.Outlined.CalendarMonth,
                                iconColor = IosColors.Red,
                                chevron = true,
                                onClick = { showDayAgenda = true },
                            )
                        }
                    }
                }

                DashboardTab.FINANCE -> {
                    block {
                        FinanceMonitoringCard(
                            debts = financeSnapshot.debts,
                            checks = financeSnapshot.checks,
                            settings = settings,
                            today = todayDateForOccasions,
                            onCalendarDisplaySelected = onCalendarDisplaySelected,
                            onSaveDebt = { financeRepository.saveDebt(it); Unit },
                            onSaveNewDebts = { financeRepository.saveNewDebts(it); Unit },
                            onSaveCheck = { financeRepository.saveCheck(it); Unit },
                            onDeleteDebt = financeRepository::deleteDebt,
                            onDeleteCheck = financeRepository::deleteCheck,
                            onToggleDebtPaid = { id ->
                                financeSnapshot.debts.firstOrNull { it.id == id }?.let { debt ->
                                    financeRepository.setDebtPaid(id, !debt.isPaid)
                                }
                            },
                            onToggleCheckCleared = { id ->
                                financeSnapshot.checks.firstOrNull { it.id == id }?.let { check ->
                                    financeRepository.setCheckCleared(id, !check.isCleared)
                                }
                            },
                            onRecordPayment = financeRepository::recordDebtPayment,
                            onAddTask = viewModel::addTask,
                        )
                    }
                }

                DashboardTab.OCCASIONS -> {
                    // Everything occasion-shaped lives here now. The header no longer repeats
                    // today's occasion above a card that lists today's occasions.
                    block {
                        OccasionsCard(
                            todayOccasions = todayOccasions.map {
                                DashboardOccasion(it.title(settings.languageTag), it.category, it.isHoliday)
                            },
                            upcoming = upcomingOccasions,
                            favoritesOnly = favoriteIds.isNotEmpty(),
                            languageTag = settings.languageTag,
                            numeralMode = numeralMode,
                            onOpenCalendar = onOpenCalendar,
                        )
                    }
                    block {
                        OccasionRadarCard(occasionIndex, listOf(todayPersian.year, todayPersian.year + 1), todayEpoch,
                            state.allTasks, favoriteIds, settings.languageTag, onOpen = { radarPlan = it })
                    }
                }
            }
        }

        IosTitleBar(greetingFor(now.hour), homeList)

        if (selectedTab != DashboardTab.FINANCE) {
            // The finance stop has its own two labelled creation actions; keep the task shortcut
            // out of the way there instead of asking the user to guess what the floating plus adds.
            // The task header has its own add button, so the floating one waits until that is gone.
            AnimatedVisibility(
                visible = selectedTab != DashboardTab.TODAY || taskHeaderGone,
                enter = fadeIn(MarbleMotion.fastEffects()) + scaleIn(MarbleMotion.spatial(), initialScale = 0.6f),
                exit = fadeOut(MarbleMotion.fastEffects()) + scaleOut(MarbleMotion.spatial(), targetScale = 0.6f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = MarbleSpacing.lg)
                    .padding(bottom = LocalGlassNavInset.current + MarbleSpacing.sm),
            ) {
                FloatingAddButton(
                    label = stringResource(R.string.dash_new_task),
                    onClick = { sharedText = ""; showQuickAdd = true },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHost,
            snackbar = { notice ->
                MarbleGlassSnackbar(notice, dismissLabel = stringResource(R.string.settings_close))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = LocalGlassNavInset.current + MarbleSpacing.md),
        )
    }

    if (showDayAgenda) DayAgendaSheet(state.allTasks, now.toInstant(), settings,
        onDraft = { editingTask = it }, onOpenTask = { editingTask = it }, onDismiss = { showDayAgenda = false })
    if (showWeeklyReview) WeeklyReviewSheet(state.allTasks, now.toInstant(), settings,
        onOpenTask = { editingTask = it }, onDismiss = { showWeeklyReview = false })
    radarPlan?.let { recommendation ->
        val upcoming = recommendation.upcoming
        OccasionPlanSheet(upcoming.occasion, upcoming.epochMillis, settings.languageTag, upcoming.isFavorite,
            recommendation.preparationDays,
            onPlan = { editingTask = OccasionTemplates.draft(it, zone).copy(countdownTheme = settings.countdownTheme); radarPlan = null },
            onToggleFavorite = { onToggleFavoriteOccasion(upcoming.occasion.id); radarPlan = null },
            onDismiss = { radarPlan = null },
            references = occasionCatalog.sources.filter { it.id in upcoming.occasion.sourceIds },
            educationModeEnabled = settings.educationModeEnabled, tasks = state.allTasks,
            holidays = remember(occasionCatalog, todayPersian.year, settings.lunarOffsetDays) {
                OccasionPlanner.holidayDates(occasionCatalog, listOf(todayPersian.year - 1, todayPersian.year, todayPersian.year + 1), settings.lunarOffsetDays, zone)
            }, thursdayClosed = settings.thursdayWeekendEnabled, onCreatePreparation = viewModel::addTasks)
    }

    if (showQuickAdd) {
        TaskQuickAddSheet(
            categories = settings.taskCategories,
            languageTag = settings.languageTag,
            countdownThemeId = settings.countdownTheme,
            initialText = sharedText,
            initialDateIso = addDateIso,
            initialCountdownEnabled = plannedCountdown,
            weekStartsSaturday = settings.weekStartsSaturday,
            pickerCalendar = settings.countdownCalendar,
            onPickerCalendarChange = onCalendarDisplaySelected,
            onAddCategory = onAddCategory,
            onSubmit = { task ->
                viewModel.addTask(task)
                showQuickAdd = false
                sharedText = ""
                addDateIso = null
                plannedCountdown = true
            },
            onDismiss = { showQuickAdd = false; sharedText = ""; addDateIso = null; plannedCountdown = true },
            countdownThemePicker = { selected, onSelect ->
                ThemeSwatchRow(selected = CountdownTheme.from(selected), onSelect = { theme -> onSelect(theme.id) })
            },
            countdownThemeLabel = { id -> themeLabelOf(CountdownTheme.from(id)) },
        )
    }

    editingTask?.let { task ->
        TaskEditorSheet(
            task = task,
            categories = settings.taskCategories,
            languageTag = settings.languageTag,
            weekStartsSaturday = settings.weekStartsSaturday,
            pickerCalendar = settings.countdownCalendar,
            onPickerCalendarChange = onCalendarDisplaySelected,
            onAddCategory = onAddCategory,
            onSave = { updated ->
                if (updated.id == 0L) viewModel.addTask(updated) else viewModel.editTask(updated)
                editingTask = null
            },
            onDelete = { viewModel.delete(task); editingTask = null },
            onArchive = { viewModel.archive(task); editingTask = null },
            onUnarchive = { viewModel.unarchive(task); editingTask = null },
            onDismiss = { editingTask = null },
            countdownThemePicker = { selected, onSelect ->
                ThemeSwatchRow(selected = CountdownTheme.from(selected), onSelect = { theme -> onSelect(theme.id) })
            },
            countdownThemeLabel = { id -> themeLabelOf(CountdownTheme.from(id)) },
        )
    }

    if (showCreateCountdown) {
        CountdownCreateSheet(
            calendarDisplay = settings.countdownCalendar,
            defaultThemeId = settings.countdownTheme,
            weekStartsSaturday = settings.weekStartsSaturday,
            onCalendarDisplaySelected = onCalendarDisplaySelected,
            onDismiss = { showCreateCountdown = false },
            onCreate = { task -> viewModel.addTask(task); showCreateCountdown = false },
        )
    }
}

/**
 * The four stops of the home page as one segmented row. The selected stop is a real tab for
 * accessibility services, and every stop keeps a full-size touch target (docs/UI_COUNCIL_REVIEW.md).
 */
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun DashboardTabRow(
    selected: DashboardTab,
    onSelect: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    IosSegmentTrack(count = DashboardTab.entries.size, selectedIndex = selected.ordinal, modifier = modifier) {
        DashboardTab.entries.forEach { tab ->
            val isSelected = tab == selected
            IosSegment(
                label = stringResource(tab.labelRes),
                selected = isSelected,
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(tab) },
            )
        }
    }
}

/** The round plus that stays at the thumb while the list scrolls. */
@Composable
private fun FloatingAddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(54.dp)
            .clickable(interactionSource = null, indication = IosSinkIndication(depth = 0.08f), role = Role.Button, onClick = onClick)
            .iosShadow(CircleShape, IosElevation.BAR)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = label, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
    }
}

/** The number at the end of a section header. */
@Composable
private fun IosHeaderCount(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * One block of the page with the gap that follows it. The gap belongs to the block instead of the
 * list, so the rows of a task group can touch and read as one iOS block, and a block that has
 * nothing to show leaves no hole.
 */
private fun LazyListScope.block(key: Any? = null, content: @Composable () -> Unit) = item(key = key) {
    Layout(content = content) { measurables, constraints ->
        val placed = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val height = placed.sumOf { it.height }
        // A block that is folding away takes its gap with it instead of dropping it at the end.
        val gap = minOf(height, IosMetrics.groupGap.roundToPx())
        layout(constraints.maxWidth, height + gap) {
            var y = 0
            placed.forEach { it.placeRelative(0, y); y += it.height }
        }
    }
}

/** A labelled tool button: icon plus its word, because four unlabelled glyphs were a guessing game. */
@Composable
private fun ToolChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    IosChip(
        selected = active,
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

/**
 * The task list headline: name, count, how much of the list is done and the view switcher, with the
 * primary "new task" action next to it. One labelled action replaced the floating guesswork.
 */
@Composable
private fun TaskListHeader(
    title: String,
    count: Int,
    doneCount: Int,
    totalCount: Int,
    mode: DashboardViewMode,
    onSelectMode: (DashboardViewMode) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val numeralMode = LocalNumeralMode.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                TextNormalizer.formatDigits(count.toString(), numeralMode),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            DashboardModeSwitcher(mode = mode, onSelect = onSelectMode)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.lg),
        ) {
            // The count sits on its own bar, so the bar keeps its full length next to the button.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    TextNormalizer.formatDigits(stringResource(R.string.dash_progress_done_total, doneCount, totalCount), numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                IosProgressBar(
                    progress = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f,
                    color = IosColors.Green,
                    height = 6.dp,
                )
            }
            IosFilledButton(
                onClick = onAdd,
                contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                minHeight = 40.dp,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp).size(20.dp))
                Text(stringResource(R.string.dash_new_task), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Today at a glance: greeting, the three dates, the day's counters and one progress bar. The three
 * counters are plain columns on one row instead of three separate filled cards, and the weekday is
 * part of the date line rather than a chip of its own.
 */
@Composable
private fun DailyHeaderCard(
    todayOpen: Int,
    completedCount: Int,
    openCount: Int,
    todayEpoch: Long,
    currentHour: Int,
    lunarAnchors: com.marbledo.feature.calendar.LunarAnchors?,
    settings: AppSettings,
    numeralMode: NumeralMode,
    onOpenCalendar: () -> Unit,
    onOpenAgenda: () -> Unit,
    onShare: () -> Unit,
) {
    val greeting = greetingFor(currentHour)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = MaterialTheme.colorScheme
    // One plain sentence answers "how is today going?" before the counters are read.
    val headline = if (todayOpen == 0 && completedCount == 0) {
        stringResource(R.string.dash_plan_budget_empty)
    } else if (todayOpen == 0) {
        stringResource(R.string.dash_hero_all_done)
    } else {
        TextNormalizer.formatDigits(stringResource(R.string.dash_hero_open_count, todayOpen), numeralMode)
    }
    Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
        IosLargeTitle(
            title = greeting,
            caption = PersianDateUtils.fullDateWithWeekday(todayEpoch, settings.languageTag, numeralMode),
        ) {
            IosCircleButton(
                icon = Icons.Outlined.IosShare,
                contentDescription = stringResource(R.string.dash_share_today),
                onClick = onShare,
            )
        }
        IosGroup {
            // How today is going: the ring, one sentence and three flat counters. The whole zone
            // opens the day agenda.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.agenda_title), role = Role.Button, onClick = onOpenAgenda)
                    .padding(IosMetrics.inset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.lg),
            ) {
                FocusOrbit(
                    completed = completedCount,
                    total = todayOpen + completedCount,
                    numeralMode = numeralMode,
                    isRtl = isRtl,
                    orbitSize = 84.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                    Text(
                        headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    // Three equal columns, so the counters line up whatever their words are; a label too
                    // long for its third gets smaller before it is cut.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_today),
                            value = todayOpen,
                            accent = colors.primary,
                            numeralMode = numeralMode,
                            modifier = Modifier.weight(1f),
                        )
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_done),
                            value = completedCount,
                            accent = iosPositive(),
                            numeralMode = numeralMode,
                            modifier = Modifier.weight(1f),
                        )
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_all),
                            value = openCount,
                            accent = colors.onSurface,
                            numeralMode = numeralMode,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                IosChevron()
            }
            IosSeparator()
            // The other two calendars, as a row that opens the calendar.
            IosRow(
                title = PersianDateUtils.tripleDate(todayEpoch, settings.languageTag, numeralMode, settings.lunarOffsetDays, lunarAnchors = lunarAnchors),
                titleColor = colors.onSurfaceVariant,
                titleStyle = MaterialTheme.typography.bodySmall,
                chevron = true,
                onClickLabel = stringResource(R.string.nav_calendar),
                onClick = onOpenCalendar,
            )
        }
    }
}

/** A 2 a.m. dashboard is not "good morning": the night has its own greeting. */
@Composable
private fun greetingFor(hour: Int): String = stringResource(
    when (hour) {
        in 5..11 -> R.string.dash_greeting_morning
        in 12..17 -> R.string.dash_greeting_afternoon
        in 18..22 -> R.string.dash_greeting_evening
        else -> R.string.dash_greeting_night
    },
)

/** One header counter: a number and a wrapping label, with no card of its own. */
@Composable
private fun HeaderMetric(
    label: String,
    value: Int,
    accent: Color,
    numeralMode: NumeralMode,
    modifier: Modifier = Modifier,
) {
    // A counter that changes when a task is ticked should move to its new value, not blink.
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = MarbleMotion.spatial(),
        label = "headerMetric",
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xxs)) {
        Text(
            TextNormalizer.formatDigits(animated.toString(), numeralMode),
            style = MarbleTextStyles.cardTitle,
            color = accent,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            label,
            style = MarbleTextStyles.metaLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MarbleTextStyles.metaLabel.fontSize, stepSize = 0.5.sp),
        )
    }
}

@Composable
private fun CountdownHero(
    task: Task,
    themeId: String,
    calendarLabel: @Composable (Long) -> String,
    onOpenFocus: () -> Unit,
    onDisableRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val due = task.dueAtEpochMillis ?: return
    val theme = CountdownTheme.from(themeId)
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(MarbleSpacing.lg), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xxs)) {
                Text(stringResource(R.string.dash_next_moment), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            CountdownFace(title = task.title, dueAtEpochMillis = due, theme = theme, modifier = Modifier.fillMaxWidth())
            // The day in three calendars has a line of its own; beside the buttons it broke in the middle.
            Text(
                calendarLabel(due),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IosSeparator()
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            IosTextButton(onClick = onOpenFocus, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.dash_focus_mode)) }
            VerticalDivider(Modifier.padding(vertical = MarbleSpacing.md), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            IosTextButton(onClick = onDisableRequested, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.dash_turn_off)) }
        }
    }
}

/**
 * Today's occasions and the occasions ahead in one card. The two lists used to be two stacked
 * cards with two identical headers; now they share one header and one switch.
 */
@Composable
private fun OccasionsCard(
    todayOccasions: List<DashboardOccasion>,
    upcoming: List<UpcomingOccasion>,
    favoritesOnly: Boolean,
    languageTag: String,
    numeralMode: NumeralMode,
    onOpenCalendar: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val upcomingLabel = stringResource(if (favoritesOnly) R.string.dash_occasions_mine_short else R.string.dash_occasions_upcoming_short)
    Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
        IosSegmentedControl(
            options = listOf(
                TextNormalizer.formatDigits("${stringResource(R.string.dash_stat_today)} ${todayOccasions.size}", numeralMode),
                TextNormalizer.formatDigits("$upcomingLabel ${upcoming.size}", numeralMode),
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
        )
        IosGroup {
            if (selectedTab == 0) {
                if (todayOccasions.isEmpty()) OccasionNote(stringResource(R.string.dash_no_occasion))
                todayOccasions.take(MAX_DASHBOARD_OCCASIONS).forEach { occasion ->
                    OccasionLine(
                        title = occasion.title,
                        category = occasion.category,
                        isHoliday = occasion.isHoliday,
                        value = null,
                        onClick = onOpenCalendar,
                    )
                }
            } else {
                if (upcoming.isEmpty()) OccasionNote(stringResource(R.string.dash_no_upcoming_occasion))
                upcoming.forEach { item ->
                    OccasionLine(
                        title = item.occasion.title(languageTag),
                        category = item.occasion.category,
                        isHoliday = item.occasion.isHoliday,
                        value = TextNormalizer.formatDigits(daysLeftLabel(item.daysUntil), numeralMode),
                        onClick = onOpenCalendar,
                    )
                }
            }
            val remaining = if (selectedTab == 0) todayOccasions.size - MAX_DASHBOARD_OCCASIONS else 0
            IosRow(
                title = if (remaining > 0) {
                    TextNormalizer.formatDigits(stringResource(R.string.dash_more_occasions, remaining), numeralMode)
                } else {
                    stringResource(R.string.near_calendar)
                },
                titleColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenCalendar,
            )
        }
    }
}

@Composable
private fun OccasionNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(IosMetrics.inset),
    )
    IosSeparator()
}

@Composable
private fun OccasionLine(title: String, category: OccasionCategory, isHoliday: Boolean, value: String?, onClick: () -> Unit) {
    IosRow(
        title = title,
        subtitle = stringResource(R.string.dash_holiday_badge).takeIf { isHoliday },
        icon = occasionIcon(category),
        iconColor = occasionTile(category, isHoliday),
        value = value,
        onClick = onClick,
        chevron = true,
    )
    IosSeparator(startInset = IosMetrics.tileSeparatorInset)
}

@Composable
private fun daysLeftLabel(days: Long): String = when (days) {
    0L -> stringResource(R.string.dash_days_today)
    1L -> stringResource(R.string.dash_days_tomorrow)
    else -> stringResource(R.string.dash_days_left, days.toInt())
}

/** One collapsible task group: a semantic pill row with accent dot, name, count badge and chevron. */
@Composable
private fun TaskGroupHeader(group: TaskGroup, count: Int, expanded: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val stateLabel = stringResource(if (expanded) R.string.dash_state_expanded else R.string.dash_state_collapsed)
    // The grey header above a block, as in Settings. Only the overdue group raises its voice.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = stateLabel }
            .heightIn(min = 48.dp)
            .padding(horizontal = IosMetrics.inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(group.labelRes),
            style = MaterialTheme.typography.titleSmall,
            color = if (group == TaskGroup.OVERDUE) colors.error else colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IosHeaderCount(TextNormalizer.formatDigits(count.toString(), LocalNumeralMode.current))
        IosExpandChevron(expanded)
    }
}

/**
 * Three-icon switcher for the dashboard view mode; the choice is persisted in settings.
 * Each segment fills its third of the capsule, so the whole control is one row of touch targets.
 */
@Composable
private fun DashboardModeSwitcher(mode: DashboardViewMode, onSelect: (DashboardViewMode) -> Unit) {
    val choices = listOf(
        DashboardViewMode.LIST to (Icons.Outlined.ViewList to stringResource(R.string.dash_view_list)),
        DashboardViewMode.TIMELINE to (Icons.Outlined.Timeline to stringResource(R.string.dash_view_timeline)),
        DashboardViewMode.GRID to (Icons.Outlined.GridView to stringResource(R.string.dash_view_grid)),
    )
    IosSegmentTrack(
        count = choices.size,
        selectedIndex = choices.indexOfFirst { it.first == mode },
        modifier = Modifier.width(156.dp),
    ) {
        choices.forEach { (value, iconAndLabel) ->
            val selected = value == mode
            IosSegment(
                label = iconAndLabel.second,
                icon = iconAndLabel.first,
                selected = selected,
                modifier = Modifier.weight(1f).selectable(selected = selected, role = Role.Tab) { onSelect(value) },
            )
        }
    }
}

/**
 * One task on the vertical timeline: a coloured node on a line that runs unbroken from the first task to
 * the last, then the full task card with all its interactions.
 */
@Composable
private fun TaskTimelineItem(
    task: Task,
    isFirst: Boolean,
    isLast: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenCountdown: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onToggleCountdown: () -> Unit,
    onLongPress: () -> Unit,
) {
    val railColor = priorityColor(task.priority)
    val road = MaterialTheme.colorScheme.outlineVariant
    val gap = if (isLast) 0.dp else MarbleSpacing.sm
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Canvas(Modifier.width(20.dp).fillMaxHeight()) {
            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - 6.dp.toPx() else 6.dp.toPx()
            // Half way down the card, where its tick stands.
            val node = Offset(x, (size.height - gap.toPx()) / 2f)
            drawLine(
                road,
                Offset(x, if (isFirst) node.y else 0f),
                Offset(x, if (isLast) node.y else size.height),
                2.dp.toPx(),
            )
            drawCircle(railColor, 5.dp.toPx(), node)
        }
        TaskRowCard(
            task = task,
            selected = selected,
            onToggle = onToggle,
            onOpenCountdown = onOpenCountdown,
            onEdit = onEdit,
            onArchive = onArchive,
            onDelete = onDelete,
            onPin = onPin,
            onToggleCountdown = onToggleCountdown,
            onLongPress = onLongPress,
            modifier = Modifier.weight(1f).padding(bottom = gap),
        )
    }
}

/** Compact card used by the box (grid) layout: title, due line and category dot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskGridCard(
    task: Task,
    overdue: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = if (task.colorArgb == com.marbledo.feature.tasks.DEFAULT_TASK_COLOR_ARGB) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(task.colorArgb.toInt())
    }
    Box(
        modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onEdit, onLongClick = onLongPress, role = Role.Button),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = MarbleSpacing.lg, end = MarbleSpacing.md, top = MarbleSpacing.sm, bottom = MarbleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
        ) {
            // The tap area of the tick reaches past the text below it, so the ring itself stands on its line.
            Row(Modifier.absorbStart(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // A real checkbox for accessibility services, not a 22dp bare clickable box
                // (docs/UI_COUNCIL_REVIEW.md, D-6).
                Box(
                    Modifier
                        // 48dp of touch target around a 20dp glyph: the old 32dp box was a
                        // checkbox only a stylus could hit reliably (docs/UI_COUNCIL_REVIEW.md, D-6).
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .toggleable(value = task.isCompleted, role = Role.Checkbox) { onToggle() }
                        .semantics(mergeDescendants = true) { contentDescription = task.title },
                    contentAlignment = Alignment.Center,
                ) {
                    IosTick(checked = task.isCompleted, size = 24.dp, fill = taskTickFill(task), ring = taskTickColor(task))
                }
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                task.dueAtEpochMillis?.let { localizedTaskDateTime(it, task.isAllDay) }
                    ?: stringResource(R.string.dash_group_no_date),
                style = MaterialTheme.typography.labelSmall,
                color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.category.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accentColor))
                    Text(
                        task.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Lets a row begin [reach] before its column does, without moving the end of the row. */
private fun Modifier.absorbStart(reach: Dp): Modifier = layout { measurable, constraints ->
    val extra = reach.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = extra))
    layout((placeable.width - extra).coerceAtLeast(0), placeable.height) { placeable.placeRelative(-extra, 0) }
}

/**
 * The timeline layout for the countdowns: today at the start, every countdown a stop on the road. The
 * road is part of the row, so it scrolls with its stops. Tapping a stop opens the focus view; holding it
 * opens the editor.
 */
@Composable
private fun CountdownRoad(
    countdowns: List<Task>,
    nowEpochMillis: Long,
    onOpenFocus: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numeralMode = LocalNumeralMode.current
    IosGroup(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Few stops share the whole width; many keep a readable one and scroll.
            val stopWidth = ((maxWidth - MarbleSpacing.sm * 2) / (countdowns.size + 1)).coerceAtLeast(96.dp)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = MarbleSpacing.sm, vertical = MarbleSpacing.lg),
                verticalAlignment = Alignment.Top,
            ) {
                RoadStop(title = stringResource(R.string.dash_filter_today), width = stopWidth, days = null, first = true, last = countdowns.isEmpty())
                countdowns.forEachIndexed { index, task ->
                    // "Now" comes from the screen's ticking state, not a fresh clock read mid-composition (D-8).
                    val due = task.dueAtEpochMillis ?: nowEpochMillis
                    val calendarDays = calendarDaysUntil(due, nowEpochMillis)
                    // Full days, as on the countdown above: 23 days and 18 hours are not 24 days here and 23 there.
                    val days = ((due - nowEpochMillis) / 86_400_000L).coerceAtLeast(1L)
                    RoadStop(
                        title = task.title,
                        width = stopWidth,
                        // Today and tomorrow have a name.
                        days = if (calendarDays > 1L) TextNormalizer.formatDigits(days.toString(), numeralMode) else null,
                        near = daysLeftLabel(calendarDays).takeIf { calendarDays <= 1L },
                        unit = stringResource(if (days == 1L) R.string.dash_road_one_day else R.string.dash_road_day),
                        first = false,
                        last = index == countdowns.lastIndex,
                        onClick = { onOpenFocus(task) },
                        onLongPress = { onEdit(task) },
                    )
                }
            }
        }
    }
}

/** Midnights between now and [due]: 23:00 to 01:00 is "tomorrow", although it is two hours away. */
internal fun calendarDaysUntil(due: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    return ChronoUnit.DAYS.between(day(now), day(due)).coerceAtLeast(0L)
}

/** One stop on the countdown road: its piece of the road with the node, the days left and the title. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoadStop(
    title: String,
    width: Dp,
    days: String?,
    first: Boolean,
    last: Boolean,
    near: String? = null,
    unit: String = "",
    onClick: (() -> Unit)? = null,
    onLongPress: () -> Unit = {},
) {
    val road = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val ground = MaterialTheme.colorScheme.surface
    Column(
        Modifier
            .width(width)
            .clip(MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongPress, role = Role.Button) else Modifier)
            .padding(vertical = MarbleSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val centre = size.width / 2f
            val start = if (first) centre else if (rtl) size.width else 0f
            val end = if (last) centre else if (rtl) 0f else size.width
            drawLine(road, Offset(start, size.height / 2f), Offset(end, size.height / 2f), 2.dp.toPx())
            // The ring of today is open; the stops ahead are full.
            drawCircle(accent, 7.dp.toPx())
            if (first) drawCircle(ground, 4.5.dp.toPx())
        }
        if (days != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                CounterDigits(days, 22.dp, Modifier.alignByBaseline(), color = MaterialTheme.colorScheme.onSurface)
                Text(
                    unit,
                    style = MarbleTextStyles.metaLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        if (near != null) Text(near, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            title,
            style = MarbleTextStyles.metaLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = MarbleSpacing.xs),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun filterLabel(filter: TaskFilter): String = when (filter) {
    TaskFilter.TODAY -> stringResource(R.string.dash_filter_today)
    TaskFilter.TOMORROW -> stringResource(R.string.dash_filter_tomorrow)
    TaskFilter.UPCOMING -> stringResource(R.string.dash_filter_upcoming)
    TaskFilter.ALL -> stringResource(R.string.dash_filter_all)
    TaskFilter.COMPLETED -> stringResource(R.string.dash_filter_completed)
    TaskFilter.ARCHIVED -> stringResource(R.string.dash_filter_archived)
}

@Composable
private fun sortLabel(sort: TaskSort): String = when (sort) {
    TaskSort.DUE_DATE -> stringResource(R.string.dash_sort_due)
    TaskSort.PRIORITY -> stringResource(R.string.dash_sort_priority)
    TaskSort.TITLE -> stringResource(R.string.dash_sort_title)
    TaskSort.RECENT -> stringResource(R.string.dash_sort_recent)
}

private fun taskChangeMessage(context: Context, change: TaskChange): String = when (change.kind) {
    TaskChangeKind.ADDED -> if (change.count > 1) context.getString(R.string.planning_added_count, change.count) else context.getString(R.string.dash_change_added)
    TaskChangeKind.EDITED -> context.getString(R.string.dash_change_saved)
    TaskChangeKind.COMPLETED -> context.getString(R.string.dash_change_completed)
    TaskChangeKind.REOPENED -> context.getString(R.string.dash_change_reopened)
    TaskChangeKind.BULK_COMPLETED -> context.getString(R.string.dash_change_bulk, change.count)
    TaskChangeKind.ARCHIVED -> context.getString(R.string.dash_change_archived)
    TaskChangeKind.UNARCHIVED -> context.getString(R.string.dash_change_unarchived)
    TaskChangeKind.DELETED -> context.getString(R.string.dash_change_deleted)
    TaskChangeKind.ADD_FAILED -> context.getString(R.string.planning_save_failed)
}

private fun groupTasks(tasks: List<Task>, zone: ZoneId, today: LocalDate): List<GroupedTasks> {
    // "Today" is the screen's single source of truth; re-reading the clock here could disagree
    // with the header around midnight (docs/UI_COUNCIL_REVIEW.md, D-8).
    val buckets = linkedMapOf<TaskGroup, MutableList<Task>>()
    tasks.forEach { task ->
        val date = task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        val group = when {
            date == null -> TaskGroup.NO_DATE
            date.isBefore(today) -> TaskGroup.OVERDUE
            date == today -> TaskGroup.TODAY
            date == today.plusDays(1) -> TaskGroup.TOMORROW
            date.isBefore(today.plusDays(8)) -> TaskGroup.WEEK
            else -> TaskGroup.LATER
        }
        buckets.getOrPut(group) { mutableListOf() }.add(task)
    }
    return TaskGroup.entries.mapNotNull { group -> buckets[group]?.let { GroupedTasks(group, it) } }
}
