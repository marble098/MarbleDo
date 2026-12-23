package com.marble098.marbledo

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Checklist
import com.marbledo.core.designsystem.IosProgressBar
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosMotion
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosExpandChevron
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.AgingSummary
import com.marbledo.domain.util.BudgetVerdict
import com.marbledo.domain.util.DailyFocusPlanner
import com.marbledo.domain.util.FocusBudget
import com.marbledo.domain.util.FocusBudgetPlanner
import com.marbledo.domain.util.FocusPick
import com.marbledo.domain.util.FocusReason
import com.marbledo.domain.util.GapFinder
import com.marbledo.domain.util.TaskAging
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.domain.util.TimeGap
import com.marbledo.domain.util.WeekBalancePlanner
import com.marbledo.feature.calendar.PersianDateUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The day, made small enough to start.
 *
 * Five everyday planning tools live in this one block instead of five new screens: the day's
 * three picks (with the reason each one earned its place), a budget that compares the planned
 * effort with the minutes the day has left, the next free gap and the task that fits it, and a
 * gentle note about work that has been waiting too long. The week's balance lives on the Week
 * stop, where the rest of the week already is.
 *
 * Collapsed it is one line, so the task list — the reason the screen exists — is never pushed
 * down by advice the user did not ask for.
 */
@Composable
internal fun DailyPlanCard(
    tasks: List<Task>,
    now: Instant,
    zone: ZoneId,
    numeralMode: NumeralMode,
    onStart: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Minute resolution: the card is about the shape of the day, not about a ticking clock.
    val nowMinute = now.epochSecond / 60L
    val picks = remember(tasks, nowMinute, zone) { DailyFocusPlanner.top(tasks, now, zone, limit = 3) }
    val budget = remember(tasks, nowMinute, zone) { FocusBudgetPlanner.today(tasks, now, zone) }
    val gap = remember(tasks, nowMinute, zone) { GapFinder.nextGap(tasks, now, zone) }
    val fitting = remember(tasks, gap, nowMinute, zone) { gap?.let { GapFinder.fitting(tasks, it, now, zone) } }
    val aging = remember(tasks, nowMinute) { TaskAging.summary(tasks, now) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val stateLabel = stringResource(if (expanded) R.string.dash_state_expanded else R.string.dash_state_collapsed)
    IosGroup(modifier) {
        IosRow(
            title = stringResource(R.string.dash_plan_title),
            subtitle = stringResource(
                R.string.dash_plan_collapsed,
                digits(picks.size, numeralMode),
                durationLabel(budget.freeMinutes, numeralMode),
            ),
            icon = Icons.Outlined.Checklist,
            iconColor = IosColors.Green,
            modifier = Modifier.semantics { stateDescription = stateLabel },
            onClickLabel = stringResource(if (expanded) R.string.dash_plan_collapse else R.string.dash_plan_expand),
            onClick = { expanded = !expanded },
            trailing = { IosExpandChevron(expanded) },
        )
        AnimatedVisibility(visible = expanded, enter = IosMotion.unfold(), exit = IosMotion.fold()) { Column {
            IosSeparator()
            BudgetBlock(budget, numeralMode)
            if (picks.isNotEmpty()) {
                IosSeparator()
                PlanSectionLabel(stringResource(R.string.dash_plan_start_here))
                picks.forEachIndexed { index, pick ->
                    if (index > 0) IosSeparator()
                    FocusPickRow(
                        pick = pick,
                        now = now,
                        numeralMode = numeralMode,
                        onStart = { onStart(pick.task) },
                    )
                }
            }
            IosSeparator()
            GapBlock(gap, fitting, numeralMode, onStart)
            IosSeparator()
            AgingBlock(aging, numeralMode, onEdit)
        } }
    }
}

/** One pick: the task, the reason it is here, and the effort it costs. */
@Composable
private fun FocusPickRow(
    pick: FocusPick,
    now: Instant,
    numeralMode: NumeralMode,
    onStart: () -> Unit,
) {
    PlanRow(
        title = pick.task.title,
        detail = "${reasonLabel(pick, now, numeralMode)} · ${stringResource(R.string.dash_plan_minutes, digits(pick.minutes, numeralMode))}",
        detailColor = if (pick.reason == FocusReason.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        action = stringResource(R.string.dash_plan_start),
        onAction = onStart,
    )
}

/** A line of the plan: what it is about, one detail, and at most one action at the end. */
@Composable
private fun PlanRow(
    title: String,
    detail: String?,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = IosMetrics.rowHeight)
            .padding(start = IosMetrics.inset, end = if (action == null) IosMetrics.inset else MarbleSpacing.xs)
            .padding(vertical = MarbleSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = detailColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (action != null) {
            IosTextButton(onClick = onAction) { Text(action, maxLines = 1) }
        }
    }
}

@Composable
private fun PlanSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = IosMetrics.inset).padding(top = MarbleSpacing.md),
    )
}

/** Planned effort against the minutes the day has left, with an honest verdict. */
@Composable
private fun BudgetBlock(budget: FocusBudget, numeralMode: NumeralMode) {
    val colors = MaterialTheme.colorScheme
    val target = if (budget.freeMinutes <= 0) {
        if (budget.plannedMinutes > 0) 1f else 0f
    } else {
        (budget.plannedMinutes.toFloat() / budget.freeMinutes.toFloat()).coerceIn(0f, 1f)
    }
    val tone = when (budget.verdict) {
        BudgetVerdict.OVER -> IosColors.Red
        BudgetVerdict.TIGHT -> IosColors.Orange
        else -> IosColors.Green
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        Text(
            stringResource(
                R.string.dash_plan_budget,
                durationLabel(budget.plannedMinutes, numeralMode),
                durationLabel(budget.freeMinutes, numeralMode),
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        IosProgressBar(target, color = tone)
        val verdict = stringResource(
            when (budget.verdict) {
                BudgetVerdict.EMPTY -> R.string.dash_plan_budget_empty
                BudgetVerdict.FITS -> R.string.dash_plan_budget_fits
                BudgetVerdict.TIGHT -> R.string.dash_plan_budget_tight
                BudgetVerdict.OVER -> R.string.dash_plan_budget_over
            },
        )
        val unestimated = stringResource(R.string.dash_plan_budget_unestimated, digits(budget.unestimatedTasks, numeralMode))
        Text(
            if (budget.unestimatedTasks > 0) "$verdict $unestimated" else verdict,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/** The free stretch that starts now, and the task that actually fits it. */
@Composable
private fun GapBlock(
    gap: TimeGap?,
    fitting: Task?,
    numeralMode: NumeralMode,
    onStart: (Task) -> Unit,
) {
    val free = gap?.let { stringResource(R.string.dash_plan_gap, durationLabel(it.minutes, numeralMode)) }
    PlanRow(
        title = stringResource(R.string.dash_plan_gap_title),
        detail = when {
            free == null -> stringResource(R.string.dash_plan_gap_none)
            fitting == null -> "$free. ${stringResource(R.string.dash_plan_gap_none)}"
            else -> "$free. ${stringResource(R.string.dash_plan_gap_fits, fitting.title)}"
        },
        action = stringResource(R.string.dash_plan_start).takeIf { fitting != null },
        onAction = { fitting?.let(onStart) },
    )
}

/** Work that has been waiting too long, said once and quietly. */
@Composable
private fun AgingBlock(aging: AgingSummary, numeralMode: NumeralMode, onEdit: (Task) -> Unit) {
    val oldest = aging.oldest.takeIf { aging.nudging }
    PlanRow(
        title = stringResource(R.string.dash_plan_aging_title),
        detail = buildString {
            append(
                if (aging.nudging) {
                    stringResource(R.string.dash_plan_aging, digits(aging.overWeek, numeralMode))
                } else {
                    stringResource(R.string.dash_plan_aging_none)
                },
            )
            if (oldest != null) {
                append('\n')
                append(stringResource(R.string.dash_plan_aging_oldest, oldest.title, digits(aging.oldestDays.toInt(), numeralMode)))
            }
        },
        action = stringResource(R.string.dash_plan_open).takeIf { oldest != null },
        onAction = { oldest?.let(onEdit) },
    )
}

/**
 * Week balance: which day of the coming week carries the work, which one is calm, and the one
 * sentence that fixes it. Shown on the Week stop, next to the workload it describes.
 */
@Composable
internal fun WeekBalanceRow(
    tasks: List<Task>,
    now: Instant,
    zone: ZoneId,
    languageTag: String,
    numeralMode: NumeralMode,
    modifier: Modifier = Modifier,
) {
    val nowMinute = now.epochSecond / 60L
    val balance = remember(tasks, nowMinute, zone) { WeekBalancePlanner.balance(tasks, now, zone) }
    IosGroup(
        modifier,
        header = stringResource(R.string.dash_plan_week_title),
        footer = if (balance.imbalanced) {
            stringResource(
                R.string.dash_plan_week_move,
                dayLabel(balance.heaviestDay, zone, languageTag),
                dayLabel(balance.lightestDay, zone, languageTag),
            )
        } else {
            stringResource(R.string.dash_plan_week_even)
        },
    ) {
        IosRow(
            title = stringResource(R.string.dash_plan_week_heaviest),
            subtitle = dayLabel(balance.heaviestDay, zone, languageTag),
            icon = Icons.Outlined.TrendingUp,
            iconColor = IosColors.Orange,
            value = digits(balance.heaviestCount, numeralMode),
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosRow(
            title = stringResource(R.string.dash_plan_week_lightest),
            subtitle = dayLabel(balance.lightestDay, zone, languageTag),
            icon = Icons.Outlined.TrendingDown,
            iconColor = IosColors.Green,
            value = digits(balance.lightestCount, numeralMode),
        )
    }
}

@Composable
private fun reasonLabel(pick: FocusPick, now: Instant, numeralMode: NumeralMode): String = when (pick.reason) {
    FocusReason.OVERDUE -> stringResource(R.string.dash_plan_reason_overdue)
    FocusReason.DUE_TODAY -> stringResource(R.string.dash_plan_reason_today)
    FocusReason.URGENT -> stringResource(R.string.dash_plan_reason_urgent)
    FocusReason.PINNED -> stringResource(R.string.dash_plan_reason_pinned)
    FocusReason.AGING -> stringResource(
        R.string.dash_plan_reason_aging,
        digits(DailyFocusPlanner.waitingDays(pick.task, now).toInt(), numeralMode),
    )
    FocusReason.QUICK_WIN -> stringResource(R.string.dash_plan_reason_quick)
    FocusReason.NEXT_UP -> stringResource(R.string.dash_plan_reason_next)
}

/** `۴۵ دقیقه` or `۱ ساعت و ۳۰ دقیقه`, never `0 دقیقه` for a real amount of time. */
@Composable
private fun durationLabel(minutes: Int, numeralMode: NumeralMode): String {
    val safe = minutes.coerceAtLeast(0)
    return if (safe >= 60) {
        stringResource(
            R.string.dash_plan_hours_minutes,
            digits(safe / 60, numeralMode),
            digits(safe % 60, numeralMode),
        )
    } else {
        stringResource(R.string.dash_plan_minutes, digits(safe, numeralMode))
    }
}

private fun digits(value: Int, numeralMode: NumeralMode): String =
    TextNormalizer.formatDigits(value.toString(), numeralMode)

@Composable
private fun dayLabel(date: LocalDate?, zone: ZoneId, languageTag: String): String {
    if (date == null) return ""
    val epoch = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val persian = PersianDateUtils.of(epoch, zone)
    return PersianDateUtils.weekdayName(persian.weekdayIndex, languageTag)
}
