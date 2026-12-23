package com.marble098.marbledo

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
import com.marbledo.core.designsystem.iosFill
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.marbledo.core.designsystem.IosMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.marbledo.feature.countdown.CountdownMiniCard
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
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                    onSelect = { tab ->
                        if (tab != selectedTab) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedTabName = tab.name
                    },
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
                                onSelectMode = { mode ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onViewModeChange(mode)
                                },
                                onAdd = {
                                    sharedText = ""
                                    showQuickAdd = true
                                },
                            )
                        }
                    }
                    if (searchOpen) {
                        block {
                            IosSearchField(
                                value = state.query,
                                onValueChange = viewModel::setQuery,
                                placeholder = stringResource(R.string.dash_search_hint),
                                clearLabel = stringResource(R.string.dash_clear_search),
                            )
                        }
                    }
                    if (categoriesOpen && categoryChoices.isNotEmpty()) {
                        block {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
                                    contentPadding = PaddingValues(start = MarbleSpacing.xxs, end = MarbleSpacing.md),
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
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                            enter = fadeIn(animationSpec = MarbleMotion.effects()) +
                                expandVertically(animationSpec = MarbleMotion.spatial()),
                            exit = fadeOut(animationSpec = MarbleMotion.effects()) +
                                shrinkVertically(animationSpec = MarbleMotion.spatial()),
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
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        row.forEach { task ->
                                            TaskGridCard(
                                                task = task,
                                                selected = task.id in state.selectedIds,
                                                onToggle = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.toggleCompleted(task)
                                                },
                                                onEdit = { editingTask = task },
                                                onLongPress = { viewModel.toggleSelection(task.id) },
                                                modifier = Modifier.weight(1f),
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
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                                                        task = task,
                                                        isLast = index == grouped.tasks.lastIndex,
                                                        selected = task.id in state.selectedIds,
                                                        onToggle = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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

                    if (heroCountdown == null) {
                        // Nothing to count down to yet: the row above is the whole section.
                    } else when (settings.dashboardViewMode) {
                        DashboardViewMode.GRID -> {
                            // Every countdown becomes a card; the first one is just the most urgent stop.
                            block {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        countdowns.forEach { task ->
                                            CountdownMiniCard(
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
                                        modifier = Modifier.padding(MarbleSpacing.lg),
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
                                            CountdownMiniCard(
                                                title = task.title,
                                                dueAtEpochMillis = task.dueAtEpochMillis ?: 0L,
                                                themeId = task.countdownTheme,
                                                fillWidth = true,
                                                onClick = { editingTask = task },
                                                onLongPress = { onOpenFocus(task) },
                                            )
                                        }
                                    }
                                }
                            }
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

        if (selectedTab != DashboardTab.FINANCE) {
            // The finance stop has its own two labelled creation actions; keep the task shortcut
            // out of the way there instead of asking the user to guess what the floating plus adds.
            // The task header has its own add button, so the floating one waits until that is gone.
            AnimatedVisibility(
                visible = selectedTab != DashboardTab.TODAY || taskHeaderGone,
                enter = fadeIn() + scaleIn(initialScale = 0.7f),
                exit = fadeOut() + scaleOut(targetScale = 0.7f),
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(iosFill())
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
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
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 8.dp,
        modifier = modifier.size(54.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, contentDescription = label, modifier = Modifier.size(28.dp))
        }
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
        val gap = if (height == 0) 0 else IosMetrics.groupGap.roundToPx()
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
    val fraction = if (totalCount > 0) (doneCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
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
            horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
        ) {
            // A plain bar instead of a Material indicator: it keeps the row 6dp tall and reads at
            // a glance without a second line of text.
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(iosFill()),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(IosColors.Green),
                )
            }
            Text(
                TextNormalizer.formatDigits(stringResource(R.string.dash_progress_done_total, doneCount, totalCount), numeralMode),
                style = MarbleTextStyles.microLabel,
                color = colors.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Surface(
                onClick = onAdd,
                shape = CircleShape,
                color = colors.primary,
                contentColor = colors.onPrimary,
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 34.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.dash_new_task), style = MarbleTextStyles.metaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
    // A 2 a.m. dashboard is not "good morning": the night has its own greeting and sky.
    val greeting = when (currentHour) {
        in 5..11 -> stringResource(R.string.dash_greeting_morning)
        in 12..17 -> stringResource(R.string.dash_greeting_afternoon)
        in 18..22 -> stringResource(R.string.dash_greeting_evening)
        else -> stringResource(R.string.dash_greeting_night)
    }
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
                    // Each counter is as wide as its own label. Equal thirds broke "انجام‌شده" on a 320dp phone.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_today),
                            value = todayOpen,
                            accent = colors.primary,
                            numeralMode = numeralMode,
                        )
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_done),
                            value = completedCount,
                            accent = iosPositive(),
                            numeralMode = numeralMode,
                        )
                        HeaderMetric(
                            label = stringResource(R.string.dash_stat_all),
                            value = openCount,
                            accent = colors.onSurface,
                            numeralMode = numeralMode,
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
            maxLines = 2, overflow = TextOverflow.Ellipsis,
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
        Text(stringResource(R.string.dash_next_moment), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(task.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        CountdownFace(title = task.title, dueAtEpochMillis = due, theme = theme, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                calendarLabel(due),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IosTextButton(onClick = onOpenFocus) {
                Text(stringResource(R.string.dash_focus_mode))
            }
            IosTextButton(onClick = onDisableRequested) { Text(stringResource(R.string.dash_turn_off)) }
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
    Row(
        Modifier.width(156.dp).clip(CircleShape).background(iosFill()).padding(3.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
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
 * One task on the vertical timeline: a coloured node with a continuous connecting line, then the
 * full task card with all its interactions.
 */
@Composable
private fun TaskTimelineItem(
    task: Task,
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
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(
            Modifier.width(24.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).background(railColor))
            if (!isLast) {
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(2.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                )
            }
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
            modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else MarbleSpacing.sm),
        )
    }
}

/** Compact card used by the box (grid) layout: title, due line and category dot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskGridCard(
    task: Task,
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
    Card(
        modifier = modifier.clip(MaterialTheme.shapes.extraLarge).combinedClickable(onClick = onEdit, onLongClick = onLongPress, role = Role.Button),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(MarbleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Icon(
                        if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (task.isCompleted) accentColor else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.category.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accentColor))
                    Text(
                        task.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The timeline layout for the countdowns: "now" on the leading edge, every countdown a stop on the
 * road. Tapping a stop opens the focus view; holding it opens the editor.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CountdownRoad(
    countdowns: List<Task>,
    nowEpochMillis: Long,
    onOpenFocus: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numeralMode = LocalNumeralMode.current
    // "Now" comes from the screen's ticking state, not a fresh clock read mid-composition (D-8).
    val nowEpoch = nowEpochMillis
    IosGroup(modifier) {
        Box(Modifier.fillMaxWidth().padding(MarbleSpacing.lg)) {
            Box(
                Modifier
                    .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                RoadNode(
                    title = stringResource(R.string.dash_days_today),
                    detail = "",
                    accent = MaterialTheme.colorScheme.tertiary,
                    isNow = true,
                    onClick = {},
                    onLongPress = {},
                )
                countdowns.forEach { task ->
                    val days = calendarDaysUntil(task.dueAtEpochMillis ?: nowEpoch, nowEpoch)
                    RoadNode(
                        title = task.title,
                        detail = TextNormalizer.formatDigits(daysLeftLabel(days), numeralMode),
                        accent = MaterialTheme.colorScheme.primary,
                        isNow = false,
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

/** One stop on the countdown road: a node on the track with the title and the time left. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoadNode(
    title: String,
    detail: String,
    accent: Color,
    isNow: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress, role = Role.Button)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(if (isNow) 12.dp else 16.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Text(
            title,
            style = MarbleTextStyles.metaLabel,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 96.dp),
            textAlign = TextAlign.Center,
        )
        if (detail.isNotBlank()) {
            Text(
                detail,
                style = MarbleTextStyles.metaLabel,
                color = accent,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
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
