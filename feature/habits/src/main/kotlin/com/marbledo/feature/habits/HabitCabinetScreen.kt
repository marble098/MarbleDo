package com.marbledo.feature.habits

import com.marbledo.core.designsystem.IosTitleBar
import androidx.compose.foundation.lazy.rememberLazyListState
import com.marbledo.core.designsystem.IosMenuItem
import com.marbledo.core.designsystem.IosMenu
import com.marbledo.core.designsystem.IosCircleButton
import com.marbledo.core.designsystem.IosLargeTitle
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marbledo.core.designsystem.LocalGlassNavInset
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitKind
import com.marbledo.domain.model.HabitTheme
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.HabitAnalytics
import com.marbledo.domain.util.HabitDay
import com.marbledo.domain.util.HabitDayState
import com.marbledo.domain.util.HabitStats

/**
 * The habit cabinet, in five zones that each do one job:
 *
 *  1. **Today** — the ring, how far today has come, and the two headline numbers. Nothing else:
 *     the appearance controls used to sit in here, which turned a status card into a settings card.
 *  2. **This week** — one cell per day for the whole cabinet, so the week's rhythm is visible
 *     without opening a single habit.
 *  3. **Two drawers** — *Building* and *Letting go*. Inside a drawer the habits that still need
 *     the user come first, then the ones already done, each a row of one grouped block.
 *  4. **Archive** — the same drawer component, so a retired habit is not a different animal.
 *  5. **Look and widget** — the progress look and the home-screen shortcut, together and labelled.
 */
@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    settings: AppSettings,
    onThemeChange: (HabitTheme) -> Unit,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val numeralMode = LocalNumeralMode.current
    val dark = habitDarkMode()
    val cabinet = habitPagePalette(HabitTheme.from(settings.habitTheme), dark)
    val languageTag = if (settings.languageTag == "fa") "fa" else "en"
    var buildOpen by rememberSaveable { mutableStateOf(true) }
    var quitOpen by rememberSaveable { mutableStateOf(true) }
    var archivedOpen by rememberSaveable { mutableStateOf(false) }
    var creatingKind by rememberSaveable { mutableStateOf<HabitKind?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Coming back to the tab is the moment a day change must be picked up.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshToday()
                viewModel.refreshSideEffects()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val active = state.habits.filter { !it.isArchived }
    val buildHabits = active.filter { it.kind == HabitKind.BUILD }
    val quitHabits = active.filter { it.kind == HabitKind.QUIT }
    val archived = state.habits.filter { it.isArchived }
    // Inside a drawer, what still needs the user comes first and what is already done sinks to the
    // bottom: the list answers "what is left today" before it answers "what did I do".
    val orderedBuild = remember(buildHabits, state) { byAttention(buildHabits, state) }
    val orderedQuit = remember(quitHabits, state) { byAttention(quitHabits, state) }
    val weekOverview = remember(state.habits, state.entries, state.today) {
        HabitAnalytics.weekOverview(state.habits.filter { !it.isArchived }, state.entries, state.today)
    }
    val weekPlanned = remember(weekOverview) { weekOverview.count { it.state != HabitDayState.OFF } }
    val weekDone = remember(weekOverview) {
        weekOverview.count { it.state == HabitDayState.DONE || it.state == HabitDayState.PARTIAL }
    }

    val list = rememberLazyListState()
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 12.dp + LocalGlassNavInset.current,
            ),
            verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
        ) {
            item {
                var kindMenu by rememberSaveable { mutableStateOf(false) }
                IosLargeTitle(title = stringResource(R.string.habit_cabinet_title)) {
                    Box {
                        IosCircleButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.habit_new),
                            onClick = { kindMenu = true },
                        )
                        IosMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                            IosMenuItem(
                                text = stringResource(R.string.habit_kind_build),
                                icon = Icons.Outlined.Inventory2,
                                onClick = { kindMenu = false; creatingKind = HabitKind.BUILD },
                            )
                            IosMenuItem(
                                text = stringResource(R.string.habit_kind_quit),
                                icon = Icons.Outlined.Block,
                                onClick = { kindMenu = false; creatingKind = HabitKind.QUIT },
                            )
                        }
                    }
                }
            }

            item {
                HabitTodayHeader(
                    done = state.summary.doneToday,
                    scheduled = state.summary.scheduledToday,
                    score = state.summary.score,
                    bestStreak = state.summary.bestStreak,
                    palette = cabinet,
                    numeralMode = numeralMode,
                )
            }

            // The week before the drawers: one glance at seven days beats opening every habit to see
            // the same seven days again.
            item {
                HabitWeekOverview(
                    week = weekOverview,
                    done = weekDone,
                    planned = weekPlanned,
                    palette = cabinet,
                    numeralMode = numeralMode,
                    languageTag = languageTag,
                )
            }

            item {
                HabitDrawer(
                    title = stringResource(R.string.habit_drawer_build),
                    hint = stringResource(R.string.habit_drawer_build_hint),
                    badge = drawerBadge(buildHabits.size, buildHabits.count { isDoneToday(it, state) }, numeralMode),
                    icon = Icons.Outlined.Inventory2,
                    expanded = buildOpen,
                    reduceMotion = settings.reduceMotion,
                    palette = cabinet,
                    onToggle = { buildOpen = !buildOpen },
                    caption = stringResource(R.string.habit_order_hint),
                ) {
                    if (buildHabits.isEmpty()) {
                        EmptyDrawerText(stringResource(R.string.habit_empty_build), cabinet)
                    } else {
                        orderedBuild.forEachIndexed { index, habit ->
                            if (index > 0) IosSeparator(startInset = HABIT_SEPARATOR)
                            HabitFolder(habit, state, viewModel, numeralMode) { detailId = it }
                        }
                    }
                    AddRow(text = stringResource(R.string.habit_new)) {
                        creatingKind = HabitKind.BUILD
                    }
                }
            }
            item {
                HabitDrawer(
                    title = stringResource(R.string.habit_drawer_quit),
                    hint = stringResource(R.string.habit_quit_hint),
                    badge = drawerBadge(quitHabits.size, quitHabits.count { isDoneToday(it, state) }, numeralMode),
                    icon = Icons.Outlined.Block,
                    expanded = quitOpen,
                    reduceMotion = settings.reduceMotion,
                    palette = cabinet,
                    onToggle = { quitOpen = !quitOpen },
                    caption = stringResource(R.string.habit_order_hint),
                ) {
                    if (quitHabits.isEmpty()) {
                        EmptyDrawerText(stringResource(R.string.habit_empty_quit), cabinet)
                    } else {
                        orderedQuit.forEachIndexed { index, habit ->
                            if (index > 0) IosSeparator(startInset = HABIT_SEPARATOR)
                            HabitFolder(habit, state, viewModel, numeralMode) { detailId = it }
                        }
                    }
                    AddRow(text = stringResource(R.string.habit_new)) {
                        creatingKind = HabitKind.QUIT
                    }
                }
            }
            if (archived.isNotEmpty()) {
                // The archive is a drawer like any other, so a retired habit looks and behaves the same.
                item {
                    HabitDrawer(
                        title = stringResource(R.string.habit_archived_section),
                        hint = stringResource(R.string.habit_archived_hint),
                        badge = habitNumber(archived.size, numeralMode),
                        icon = Icons.Outlined.Inventory2,
                        expanded = archivedOpen,
                        reduceMotion = settings.reduceMotion,
                        palette = cabinet,
                        onToggle = { archivedOpen = !archivedOpen },
                    ) {
                        if (archived.isEmpty()) {
                            EmptyDrawerText(stringResource(R.string.habit_empty_archived), cabinet)
                        } else {
                            archived.forEachIndexed { index, habit ->
                                if (index > 0) IosSeparator(startInset = HABIT_SEPARATOR)
                                IosRow(
                                    title = habit.name,
                                    leading = { HabitTile(habit.icon, cabinet) },
                                    onClick = { detailId = habit.id },
                                    trailing = {
                                        IosTextButton(onClick = { viewModel.setArchived(habit, false) }) {
                                            Text(stringResource(R.string.habit_unarchive))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Appearance and the widget shortcut, together and labelled, instead of hiding the theme
            // picker inside the "today" card.
            item {
                val look = HabitTheme.from(settings.habitTheme)
                IosGroup(
                    header = stringResource(R.string.habit_look_title),
                    footer = stringResource(R.string.habit_look_hint),
                ) {
                    IosRow(
                        title = stringResource(R.string.habit_field_theme),
                        icon = Icons.Outlined.Palette,
                        iconColor = IosColors.Orange,
                        value = habitThemeLabel(look),
                    )
                    HabitThemeDotRow(
                        selected = look,
                        onSelect = onThemeChange,
                        dark = dark,
                        modifier = Modifier.padding(start = IosMetrics.tileSeparatorInset - 9.dp, end = IosMetrics.inset, bottom = 10.dp),
                    )
                    IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                    IosRow(
                        title = stringResource(R.string.habit_add_widget),
                        icon = Icons.Outlined.Widgets,
                        iconColor = IosColors.Blue,
                        chevron = true,
                        onClick = onAddWidget,
                    )
                }
            }

            item { Spacer(Modifier.height(4.dp)) }
        }
        IosTitleBar(stringResource(R.string.habit_cabinet_title), list)
    }

    val editingHabit = editingId?.let { id -> state.habits.firstOrNull { it.id == id } }
    if (creatingKind != null || editingHabit != null) {
        HabitEditorSheet(
            habit = editingHabit,
            kind = creatingKind ?: HabitKind.BUILD,
            palette = editingHabit?.let { habitPaletteFor(it) } ?: cabinet,
            dark = dark,
            onSave = { habit ->
                viewModel.save(habit)
                creatingKind = null
                editingId = null
            },
            onDelete = { habit ->
                viewModel.delete(habit)
                creatingKind = null
                editingId = null
            },
            onDismiss = {
                creatingKind = null
                editingId = null
            },
        )
    }

    detailId?.let { id ->
        val habit = state.habits.firstOrNull { it.id == id }
        if (habit != null) {
            HabitDetailSheet(
                habit = habit,
                entries = state.entries.filter { it.habitId == id },
                stats = state.stats[id] ?: HabitStats(),
                today = state.today,
                weekStartsSaturday = settings.weekStartsSaturday,
                languageTag = languageTag,
                onEdit = {
                    editingId = id
                    detailId = null
                },
                onArchive = { archivedValue -> viewModel.setArchived(habit, archivedValue) },
                onDelete = {
                    viewModel.delete(habit)
                    detailId = null
                },
                onDismiss = { detailId = null },
            )
        }
    }
}

@Composable
private fun HabitFolder(
    habit: Habit,
    state: HabitsUiState,
    viewModel: HabitsViewModel,
    numeralMode: NumeralMode,
    onOpen: (Long) -> Unit,
) {
    val stats = state.stats[habit.id] ?: HabitStats()
    HabitFolderRow(
        habit = habit,
        stats = stats,
        palette = habitPaletteFor(habit),
        numeralMode = numeralMode,
        onOpen = { onOpen(habit.id) },
        onToggleDone = {
            if (habit.kind == HabitKind.QUIT) viewModel.setSlippedToday(habit, stats.todayValue == 0)
            else viewModel.setDoneToday(habit, !stats.todayDone)
        },
        onAdjust = { delta -> viewModel.adjustToday(habit, delta) },
    )
}

/**
 * What still needs the user first: open days at the top, finished ones at the bottom, and a longer
 * run above a shorter one inside each of those two groups so the habit worth protecting is the one
 * that is easiest to reach.
 */
private fun byAttention(habits: List<Habit>, state: HabitsUiState): List<Habit> =
    habits.sortedWith(
        compareBy<Habit> { isDoneToday(it, state) }
            .thenByDescending { (state.stats[it.id] ?: HabitStats()).currentStreak }
            .thenBy { it.name },
    )

/**
 * The week above the drawers: one cell per day for the whole cabinet, with the run of kept days
 * spelled out underneath. The cells reuse [HabitWeekStrip], so a day looks the same here and in a
 * habit's own history.
 */
@Composable
private fun HabitWeekOverview(
    week: List<HabitDay>,
    done: Int,
    planned: Int,
    palette: HabitPalette,
    numeralMode: NumeralMode,
    languageTag: String,
) {
    val none = planned == 0 || week.isEmpty()
    IosGroup(
        header = stringResource(R.string.habit_week_title),
        headerTrailing = {
            if (!none) {
                Text(
                    stringResource(R.string.habit_week_done, habitNumber(done, numeralMode), habitNumber(planned, numeralMode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
            }
        },
        contentPadding = PaddingValues(IosMetrics.inset),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (week.isNotEmpty()) HabitWeekStrip(week, palette, languageTag)
        if (none) {
            Text(stringResource(R.string.habit_week_none), style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
    }
}

@Composable
private fun EmptyDrawerText(text: String, palette: HabitPalette) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(IosMetrics.inset),
        style = MaterialTheme.typography.bodyMedium,
        color = palette.muted,
    )
}

/** The blue line that closes a block of habits and starts a new one. */
@Composable
private fun AddRow(text: String, onClick: () -> Unit) {
    IosSeparator(startInset = HABIT_SEPARATOR)
    IosRow(
        title = text,
        titleColor = MaterialTheme.colorScheme.primary,
        leading = {
            Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
        },
        onClick = onClick,
    )
}

/** A separator starts level with the habit's name, past its 36dp tile. */
private val HABIT_SEPARATOR = IosMetrics.inset + 36.dp + 12.dp

@Composable
private fun drawerBadge(
    count: Int,
    done: Int,
    numeralMode: NumeralMode,
): String = if (count == 0) {
    habitNumber(0, numeralMode)
} else {
    stringResource(R.string.habit_target_progress, habitNumber(done, numeralMode), habitNumber(count, numeralMode))
}

private fun isDoneToday(habit: Habit, state: HabitsUiState): Boolean =
    (state.stats[habit.id] ?: HabitStats()).todayDone
