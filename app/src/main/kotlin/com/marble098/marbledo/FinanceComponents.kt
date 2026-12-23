package com.marble098.marbledo

import com.marbledo.core.designsystem.IosIconButton
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marbledo.core.designsystem.IosButton
import com.marbledo.core.designsystem.IosButtonStyle
import com.marbledo.core.designsystem.IosChip
import com.marbledo.core.designsystem.IosCircleButton
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosEmptyState
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosIconTile
import com.marbledo.core.designsystem.IosLargeTitle
import com.marbledo.core.designsystem.IosMenu
import com.marbledo.core.designsystem.IosMenuItem
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosProgressBar
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosSearchField
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.iosPositive
import com.marbledo.core.designsystem.iosWarning
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.FinanceDueState
import com.marbledo.domain.util.FinanceInsights
import com.marbledo.domain.util.FinanceMonth
import com.marbledo.domain.util.FinanceOutlook
import com.marbledo.domain.util.FinancePeople
import com.marbledo.domain.util.FinancePerson
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.calendarMonthNames
import com.marbledo.feature.calendar.calendarMonthOf
import com.marbledo.feature.calendar.calendarMonthStart
import com.marbledo.feature.calendar.formatCalendarDate
import com.marbledo.feature.calendar.plusCalendarMonths
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private enum class FinanceListKind { ALL, DEBTS, CHECKS }
private enum class FinanceStatusFilter { ALL, OPEN, OVERDUE, SETTLED }
private enum class FinanceDirection { ALL, PAY, RECEIVE }
private enum class FinanceSort { DUE, AMOUNT, RECENT }

/** One line of the ledger: a debt and a cheque read the same way, so they share a row. */
internal data class FinanceRecord(
    val id: Long,
    val isDebt: Boolean,
    val isReceivable: Boolean,
    val title: String,
    /** The full amount as it was written down. */
    val amount: Double,
    val paidAmount: Double,
    /** What is still open; the full amount for a settled record, which is what it was about. */
    val shownAmount: Double,
    val currency: String,
    val dueAtEpochMillis: Long?,
    val settled: Boolean,
    val detail: String,
    val accountNumber: String,
    val description: String,
) {
    val key: String get() = if (isDebt) "debt:$id" else "check:$id"
    val isPartlyPaid: Boolean get() = !settled && paidAmount > 0.0

    fun dueDate(zone: ZoneId): LocalDate? = dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
}

private fun Debt.toRecord() = FinanceRecord(
    id = id, isDebt = true, isReceivable = isReceivable, title = title, amount = amount, paidAmount = paidAmount,
    shownAmount = if (isPaid) amount else remainingAmount, currency = currency, dueAtEpochMillis = dueAtEpochMillis,
    settled = isPaid, detail = creditor, accountNumber = "", description = description,
)

private fun Check.toRecord() = FinanceRecord(
    id = id, isDebt = false, isReceivable = isReceivable, title = title, amount = amount, paidAmount = 0.0,
    shownAmount = amount, currency = currency, dueAtEpochMillis = dueAtEpochMillis,
    settled = isCleared, detail = bankName, accountNumber = accountNumber, description = description,
)

/**
 * The finance page: a local ledger of what the user owes and is owed. It opens with one sentence
 * about where things stand, then what needs attention, the coming months, the people involved and
 * the records themselves. Currencies are never added together.
 */
@Composable
fun FinanceMonitoringCard(
    debts: List<Debt>,
    checks: List<Check>,
    settings: AppSettings,
    today: LocalDate,
    onCalendarDisplaySelected: (CalendarDisplayMode) -> Unit,
    onSaveDebt: suspend (Debt) -> Unit,
    onSaveNewDebts: suspend (List<Debt>) -> Unit,
    onSaveCheck: suspend (Check) -> Unit,
    onDeleteDebt: suspend (Long) -> Unit,
    onDeleteCheck: suspend (Long) -> Unit,
    onToggleDebtPaid: suspend (Long) -> Unit,
    onToggleCheckCleared: suspend (Long) -> Unit,
    onRecordPayment: suspend (Long, Double) -> Unit,
    onAddTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val calendarMode = settings.countdownCalendar
    val insights = remember(debts, checks, today, zone, calendarMode) {
        // "This month" is the month of the calendar the dates are shown in.
        val monthStart = calendarMonthStart(today, calendarMode, zone)
        FinanceInsights.build(debts, checks, today, zone, monthStart, plusCalendarMonths(monthStart, 1, calendarMode, zone))
    }
    val outlook = remember(debts, checks, today, zone, calendarMode) {
        FinanceOutlook.build(debts, checks, today, zone) { calendarMonthOf(it, calendarMode, zone) }
    }
    val people = remember(debts) { FinancePeople.build(debts) }
    val records = remember(debts, checks) {
        (debts.map(Debt::toRecord) + checks.map(Check::toRecord)).sortedWith(
            compareBy<FinanceRecord> { it.settled }
                .thenBy { it.dueAtEpochMillis == null }
                .thenBy { it.dueAtEpochMillis ?: Long.MAX_VALUE }
                .thenByDescending { it.id },
        )
    }

    var listKind by rememberSaveable { mutableStateOf(FinanceListKind.ALL) }
    var statusFilter by rememberSaveable { mutableStateOf(FinanceStatusFilter.ALL) }
    var direction by rememberSaveable { mutableStateOf(FinanceDirection.ALL) }
    var sort by rememberSaveable { mutableStateOf(FinanceSort.DUE) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAllRecords by rememberSaveable { mutableStateOf(false) }
    var openedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    // A failed change used to vanish silently; the ledger says so until the next try.
    var changeFailed by rememberSaveable { mutableStateOf(false) }

    fun change(action: suspend () -> Unit) {
        changeFailed = false
        scope.launch { runCatching { action() }.onFailure { changeFailed = true } }
    }
    fun toggle(record: FinanceRecord) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        change { if (record.isDebt) onToggleDebtPaid(record.id) else onToggleCheckCleared(record.id) }
    }
    fun resetFilters(status: FinanceStatusFilter = FinanceStatusFilter.ALL, query: String = "") {
        // Every filter goes back, so a shortcut never lands on a list that another filter emptied.
        listKind = FinanceListKind.ALL
        direction = FinanceDirection.ALL
        statusFilter = status
        searchQuery = query
        showAllRecords = false
    }

    val query = remember(searchQuery) { TextNormalizer.searchKey(searchQuery) }
    val matching = remember(records, listKind, statusFilter, direction, sort, query, today, zone) {
        val filtered = records.filter { record ->
            val kindMatches = listKind == FinanceListKind.ALL || record.isDebt == (listKind == FinanceListKind.DEBTS)
            val directionMatches = direction == FinanceDirection.ALL || record.isReceivable == (direction == FinanceDirection.RECEIVE)
            val statusMatches = when (statusFilter) {
                FinanceStatusFilter.ALL -> true
                FinanceStatusFilter.OPEN -> !record.settled
                FinanceStatusFilter.OVERDUE ->
                    FinanceInsights.dueState(record.dueAtEpochMillis, record.settled, today, zone) == FinanceDueState.OVERDUE
                FinanceStatusFilter.SETTLED -> record.settled
            }
            val text = TextNormalizer.searchKey(
                listOf(record.title, record.detail, record.description, record.accountNumber).joinToString(" "),
            )
            kindMatches && directionMatches && statusMatches && (query.isBlank() || query in text)
        }
        when (sort) {
            FinanceSort.DUE -> filtered
            // Settled records sink below open ones, so the list still reads top-down.
            FinanceSort.AMOUNT -> filtered.sortedWith(compareBy<FinanceRecord> { it.settled }.thenByDescending { it.shownAmount })
            FinanceSort.RECENT -> filtered.sortedByDescending { it.id }
        }
    }
    val nextDue = remember(records, today, zone) {
        records.firstOrNull { record -> !record.settled && record.dueDate(zone)?.isBefore(today) == false }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap)) {
        IosLargeTitle(title = stringResource(R.string.finance_monitoring_title)) {
            if (records.isNotEmpty()) {
                IosCircleButton(
                    icon = Icons.Outlined.IosShare,
                    contentDescription = stringResource(R.string.finance_share),
                    onClick = { shareFinanceSummary(context, insights, records, settings, numeralMode, today, zone) },
                )
            }
            FinanceAddButton { kind -> editor = kind.name }
        }

        if (records.isEmpty()) {
            IosEmptyState(
                icon = Icons.Outlined.AccountBalanceWallet,
                iconColor = IosColors.Green,
                title = stringResource(R.string.finance_empty_title),
                body = stringResource(R.string.finance_empty_body),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                    IosButton(
                        text = stringResource(R.string.finance_new_debt_owed),
                        onClick = { editor = FinanceNew.DEBT_OWED.name },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IosButton(
                        text = stringResource(R.string.finance_new_debt_lent),
                        onClick = { editor = FinanceNew.DEBT_LENT.name },
                        style = IosButtonStyle.GRAY,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            FinanceSummary(insights, records, settings.languageTag, numeralMode)

            if (insights.overdueCount > 0 || nextDue != null || insights.settledThisMonthCount > 0) {
                FinanceAttention(
                    insights = insights,
                    nextDue = nextDue,
                    today = today,
                    zone = zone,
                    settings = settings,
                    numeralMode = numeralMode,
                    onShowOverdue = { resetFilters(FinanceStatusFilter.OVERDUE) },
                    onOpen = { openedKey = it.key },
                )
            }
            if (outlook.isNotEmpty()) FinanceOutlookGroup(outlook, calendarMode, settings.languageTag, numeralMode)
            if (people.isNotEmpty()) {
                FinancePeopleGroup(people, settings.languageTag, numeralMode) { resetFilters(query = it.name) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
                IosSectionHeader(stringResource(R.string.finance_activity_title)) {
                    Text(
                        TextNormalizer.formatDigits(matching.size.toString(), numeralMode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.xs)) {
                    IosSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(80) },
                        placeholder = stringResource(R.string.finance_search_hint),
                        clearLabel = stringResource(R.string.finance_search_clear),
                        modifier = Modifier.weight(1f),
                    )
                    FinanceFilterMenu(
                        kind = listKind,
                        sort = sort,
                        onKind = { listKind = it; showAllRecords = false },
                        onSort = { sort = it; showAllRecords = false },
                    )
                }
                IosSegmentedControl(
                    options = listOf(
                        stringResource(R.string.finance_filter_all),
                        stringResource(R.string.finance_dir_pay),
                        stringResource(R.string.finance_dir_receive),
                    ),
                    selectedIndex = direction.ordinal,
                    onSelect = { direction = FinanceDirection.entries[it]; showAllRecords = false },
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                ) {
                    FinanceStatusFilter.entries.forEach { option ->
                        IosChip(
                            selected = statusFilter == option,
                            onClick = { statusFilter = option; showAllRecords = false },
                            label = { Text(stringResource(statusFilterLabel(option))) },
                        )
                    }
                }
                if (changeFailed) {
                    Text(
                        stringResource(R.string.finance_save_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = IosMetrics.inset),
                    )
                }
                FinanceLedger(
                    records = matching,
                    grouped = sort == FinanceSort.DUE,
                    expanded = showAllRecords,
                    onExpandedChange = { showAllRecords = it },
                    today = today,
                    zone = zone,
                    settings = settings,
                    numeralMode = numeralMode,
                    onOpen = { openedKey = it.key },
                    onToggle = ::toggle,
                )
            }
        }
        IosSectionFooter(stringResource(R.string.finance_local_only))
    }

    records.firstOrNull { it.key == openedKey }?.let { record ->
        FinanceDetailSheet(
            record = record,
            today = today,
            zone = zone,
            settings = settings,
            onEdit = { openedKey = null; editor = record.key },
            onToggle = { toggle(record) },
            onRecordPayment = { amount -> onRecordPayment(record.id, amount) },
            onAddTask = onAddTask,
            onDelete = { if (record.isDebt) onDeleteDebt(record.id) else onDeleteCheck(record.id) },
            onDismiss = { openedKey = null },
        )
    }

    editor?.let { target ->
        val new = FinanceNew.entries.firstOrNull { it.name == target }
        val debt = debts.firstOrNull { "debt:${it.id}" == target }
        val check = checks.firstOrNull { "check:${it.id}" == target }
        if (new != null || debt != null || check != null) {
            FinanceEditorSheet(
                new = new,
                debt = debt,
                check = check,
                settings = settings,
                knownPeople = people.map { it.name },
                onCalendarDisplaySelected = onCalendarDisplaySelected,
                onSaveDebts = { if (it.size == 1) onSaveDebt(it.single()) else onSaveNewDebts(it) },
                onSaveCheck = onSaveCheck,
                onDismiss = { editor = null },
            )
        }
    }
}

/** What the plus button can start. The direction is part of the choice, because it is the first thing the user knows. */
internal enum class FinanceNew(val label: Int, val icon: ImageVector, val isDebt: Boolean, val isReceivable: Boolean) {
    DEBT_OWED(R.string.finance_new_debt_owed, Icons.Outlined.AccountBalanceWallet, isDebt = true, isReceivable = false),
    DEBT_LENT(R.string.finance_new_debt_lent, Icons.Outlined.Savings, isDebt = true, isReceivable = true),
    CHECK_WRITTEN(R.string.finance_new_check_written, Icons.Outlined.ReceiptLong, isDebt = false, isReceivable = false),
    CHECK_RECEIVED(R.string.finance_new_check_received, Icons.Outlined.ReceiptLong, isDebt = false, isReceivable = true),
}

@Composable
private fun FinanceAddButton(onAdd: (FinanceNew) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IosCircleButton(
            icon = Icons.Outlined.Add,
            contentDescription = stringResource(R.string.finance_add),
            onClick = { open = true },
            filled = true,
        )
        IosMenu(expanded = open, onDismissRequest = { open = false }) {
            FinanceNew.entries.forEach { option ->
                IosMenuItem(text = stringResource(option.label), icon = option.icon, onClick = { open = false; onAdd(option) })
            }
        }
    }
}

@Composable
private fun FinanceFilterMenu(
    kind: FinanceListKind,
    sort: FinanceSort,
    onKind: (FinanceListKind) -> Unit,
    onSort: (FinanceSort) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IosCircleButton(
            icon = Icons.Outlined.Tune,
            contentDescription = stringResource(R.string.finance_filter_menu),
            onClick = { open = true },
            // Filled while the list is narrowed from here, so a short list explains itself.
            filled = kind != FinanceListKind.ALL,
        )
        IosMenu(expanded = open, onDismissRequest = { open = false }) {
            FinanceListKind.entries.forEach { option ->
                IosMenuItem(stringResource(listKindLabel(option)), onClick = { open = false; onKind(option) }, selected = kind == option)
            }
            IosSeparator(startInset = 0.dp)
            FinanceSort.entries.forEach { option ->
                IosMenuItem(stringResource(sortLabel(option)), onClick = { open = false; onSort(option) }, selected = sort == option)
            }
        }
    }
}

/** Where things stand, in one sentence and one number per currency, and what the number is made of. */
@Composable
private fun FinanceSummary(
    insights: FinanceInsights,
    records: List<FinanceRecord>,
    languageTag: String,
    numeralMode: NumeralMode,
) {
    val colors = MaterialTheme.colorScheme
    val settled = records.count { it.settled }
    IosGroup {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
        ) {
            val open = insights.net.filterValues { it.signum() != 0 }
            if (open.isEmpty()) {
                Text(
                    stringResource(if (insights.net.isEmpty()) R.string.finance_net_none else R.string.finance_net_even),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            // A direction in words instead of a minus sign, which is easy to miss and moves in RTL.
            open.entries.groupBy { it.value.signum() > 0 }.toSortedMap().forEach { (receiving, amounts) ->
                Text(
                    stringResource(if (receiving) R.string.finance_net_receive else R.string.finance_net_pay),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                amounts.forEach { (currency, amount) ->
                    BasicText(
                        financeMoney(amount.abs(), currency, languageTag, numeralMode),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = if (receiving) iosPositive() else colors.onSurface,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 32.sp),
                    )
                }
            }
        }
        IosSeparator()
        if (insights.receivable.isEmpty()) {
            FinanceAmountRow(R.string.finance_debts_title, Icons.Outlined.AccountBalanceWallet, IosColors.Indigo, insights.outstandingDebts, languageTag, numeralMode)
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            FinanceAmountRow(R.string.finance_checks_title, Icons.Outlined.ReceiptLong, IosColors.Blue, insights.pendingChecks, languageTag, numeralMode)
        } else {
            FinanceAmountRow(R.string.finance_to_pay, Icons.Outlined.ArrowUpward, IosColors.Orange, insights.payable, languageTag, numeralMode)
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            FinanceAmountRow(R.string.finance_to_receive, Icons.Outlined.ArrowDownward, IosColors.Green, insights.receivable, languageTag, numeralMode, iosPositive())
        }
        IosSeparator()
        Column(
            Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.finance_progress_title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    TextNormalizer.formatDigits(stringResource(R.string.finance_progress_value, settled, records.size), numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            // A share of the records, not of the amounts: a mix of currencies has no sum.
            IosProgressBar(progress = settled.toFloat() / records.size, color = IosColors.Green)
        }
    }
}

@Composable
private fun FinanceAmountRow(
    title: Int,
    icon: ImageVector,
    tile: Color,
    totals: Map<String, BigDecimal>,
    languageTag: String,
    numeralMode: NumeralMode,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    IosRow(title = stringResource(title), icon = icon, iconColor = tile, trailing = { FinanceTotals(totals, languageTag, numeralMode, color) })
}

/** One line per currency at the end of a row. */
@Composable
private fun FinanceTotals(
    totals: Map<String, BigDecimal>,
    languageTag: String,
    numeralMode: NumeralMode,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    Column(Modifier.widthIn(max = 210.dp), horizontalAlignment = Alignment.End) {
        if (totals.isEmpty()) Text("—", style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
        totals.forEach { (currency, amount) ->
            Text(
                financeMoney(amount, currency, languageTag, numeralMode),
                style = style,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** What to look at now: the late records, the next date, and what this month already closed. */
@Composable
private fun FinanceAttention(
    insights: FinanceInsights,
    nextDue: FinanceRecord?,
    today: LocalDate,
    zone: ZoneId,
    settings: AppSettings,
    numeralMode: NumeralMode,
    onShowOverdue: () -> Unit,
    onOpen: (FinanceRecord) -> Unit,
) {
    IosGroup {
        var first = true
        @Composable
        fun Divider() {
            if (!first) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            first = false
        }
        if (insights.overdueCount > 0) {
            Divider()
            IosRow(
                title = stringResource(R.string.finance_metric_overdue),
                subtitle = TextNormalizer.formatDigits(stringResource(R.string.finance_open_count, insights.overdueCount.toString()), numeralMode),
                icon = Icons.Outlined.WarningAmber,
                iconColor = IosColors.Red,
                onClick = onShowOverdue,
                chevron = true,
                trailing = { FinanceTotals(insights.overdueAmounts, settings.languageTag, numeralMode, MaterialTheme.colorScheme.error) },
            )
        }
        if (nextDue != null) {
            Divider()
            IosRow(
                title = nextDue.title,
                titleMaxLines = 1,
                subtitle = stringResource(R.string.finance_next_due) + " · " + financeDueLabel(nextDue, today, zone, settings, numeralMode),
                icon = Icons.Outlined.Event,
                iconColor = IosColors.Orange,
                onClick = { onOpen(nextDue) },
                chevron = true,
                trailing = {
                    FinanceTotals(mapOf(nextDue.currency to BigDecimal.valueOf(nextDue.shownAmount)), settings.languageTag, numeralMode)
                },
            )
        }
        if (insights.settledThisMonthCount > 0) {
            Divider()
            IosRow(
                title = stringResource(R.string.finance_settled_this_month_title),
                subtitle = TextNormalizer.formatDigits(stringResource(R.string.finance_item_count, insights.settledThisMonthCount.toString()), numeralMode),
                icon = Icons.Outlined.DoneAll,
                iconColor = IosColors.Green,
                trailing = { FinanceTotals(insights.settledThisMonthAmounts, settings.languageTag, numeralMode) },
            )
        }
    }
}

/**
 * The next months as rows with a bar. The bar compares months, so it is drawn only when they are all
 * in one currency.
 */
@Composable
private fun FinanceOutlookGroup(months: List<FinanceMonth>, calendarMode: CalendarDisplayMode, languageTag: String, numeralMode: NumeralMode) {
    val currencies = months.flatMap { it.payable.keys + it.receivable.keys }.toSet()
    val largest = months.maxOf { month -> (month.payable.values + month.receivable.values).maxOfOrNull { it.toDouble() } ?: 0.0 }
    val showYear = months.map { it.year }.toSet().size > 1
    IosGroup(header = stringResource(R.string.finance_outlook_title), footer = stringResource(R.string.finance_outlook_note)) {
        months.forEachIndexed { index, month ->
            if (index > 0) IosSeparator()
            Column(
                Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                    Column(Modifier.weight(1f)) {
                        val name = calendarMonthNames(calendarMode, languageTag).getOrElse(month.month) { "" }
                        Text(
                            if (showYear) TextNormalizer.formatDigits("$name ${month.year}", numeralMode) else name,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            TextNormalizer.formatDigits(stringResource(R.string.finance_item_count, month.count.toString()), numeralMode),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (month.payable.isNotEmpty()) FinanceTotals(month.payable, languageTag, numeralMode)
                        if (month.receivable.isNotEmpty()) FinanceTotals(month.receivable, languageTag, numeralMode, iosPositive())
                    }
                }
                if (currencies.size == 1 && largest > 0.0) {
                    month.payable.values.firstOrNull()?.let { IosProgressBar((it.toDouble() / largest).toFloat(), color = IosColors.Orange) }
                    month.receivable.values.firstOrNull()?.let { IosProgressBar((it.toDouble() / largest).toFloat(), color = IosColors.Green) }
                }
            }
        }
    }
}

@Composable
private fun FinancePeopleGroup(people: List<FinancePerson>, languageTag: String, numeralMode: NumeralMode, onOpen: (FinancePerson) -> Unit) {
    IosGroup(header = stringResource(R.string.finance_people_title)) {
        people.forEachIndexed { index, person ->
            if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = person.name,
                titleMaxLines = 1,
                subtitle = TextNormalizer.formatDigits(stringResource(R.string.finance_open_count, person.openCount.toString()), numeralMode),
                leading = {
                    Box(Modifier.size(IosMetrics.tile).clip(CircleShape).background(IosColors.Gray), contentAlignment = Alignment.Center) {
                        Text(
                            person.name.first().uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                },
                onClick = { onOpen(person) },
                chevron = true,
                trailing = {
                    Column(Modifier.widthIn(max = 200.dp), horizontalAlignment = Alignment.End) {
                        person.balance.filterValues { it.signum() != 0 }.forEach { (currency, amount) ->
                            val receiving = amount.signum() > 0
                            Text(
                                financeMoney(amount.abs(), currency, languageTag, numeralMode),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (receiving) iosPositive() else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(if (receiving) R.string.finance_person_owes_you else R.string.finance_person_you_owe),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        }
    }
}

/** The records. In date order they are split under the same headings a reader would use. */
@Composable
private fun FinanceLedger(
    records: List<FinanceRecord>,
    grouped: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    today: LocalDate,
    zone: ZoneId,
    settings: AppSettings,
    numeralMode: NumeralMode,
    onOpen: (FinanceRecord) -> Unit,
    onToggle: (FinanceRecord) -> Unit,
) {
    if (records.isEmpty()) {
        IosGroup {
            Text(
                stringResource(R.string.finance_no_results),
                modifier = Modifier.fillMaxWidth().padding(MarbleSpacing.xl),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val visible = if (expanded) records else records.take(COLLAPSED_RECORDS)
    val sections: List<Pair<Int?, List<FinanceRecord>>> = if (!grouped) {
        listOf(null to visible)
    } else {
        visible.groupBy { record ->
            when (FinanceInsights.dueState(record.dueAtEpochMillis, record.settled, today, zone)) {
                FinanceDueState.OVERDUE -> R.string.finance_filter_overdue
                FinanceDueState.DUE_TODAY, FinanceDueState.DUE_SOON -> R.string.finance_metric_due_soon
                FinanceDueState.SCHEDULED -> R.string.finance_section_later
                FinanceDueState.UNDATED -> R.string.finance_no_date
                FinanceDueState.SETTLED -> R.string.finance_filter_settled
            }
        }.toList()
    }
    sections.forEach { (heading, rows) ->
        IosGroup(header = heading?.let { TextNormalizer.formatDigits(stringResource(it), numeralMode) }) {
            rows.forEachIndexed { index, record ->
                if (index > 0) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                FinanceRecordRow(record, today, zone, settings, numeralMode, onOpen = { onOpen(record) }, onToggle = { onToggle(record) })
            }
        }
    }
    if (records.size > COLLAPSED_RECORDS) {
        IosGroup {
            IosRow(
                title = stringResource(if (expanded) R.string.finance_show_less else R.string.finance_show_all),
                titleColor = MaterialTheme.colorScheme.primary,
                value = TextNormalizer.formatDigits(records.size.toString(), numeralMode),
                onClick = { onExpandedChange(!expanded) },
            )
        }
    }
}

@Composable
private fun FinanceRecordRow(
    record: FinanceRecord,
    today: LocalDate,
    zone: ZoneId,
    settings: AppSettings,
    numeralMode: NumeralMode,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val state = FinanceInsights.dueState(record.dueAtEpochMillis, record.settled, today, zone)
    val toggleLabel = stringResource(if (record.settled) R.string.finance_mark_open else R.string.finance_mark_settled)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 64.dp)
            .padding(start = IosMetrics.inset, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
    ) {
        IosIconTile(record.kindIcon(), record.kindColor())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                Text(
                    record.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (record.settled) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    financeMoney(record.shownAmount, record.currency, settings.languageTag, numeralMode),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        record.settled -> colors.onSurfaceVariant
                        record.isReceivable -> iosPositive()
                        else -> colors.onSurface
                    },
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                Text(
                    listOf(stringResource(record.kindLabel()), record.detail).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    financeDueLabel(record, today, zone, settings, numeralMode),
                    style = MaterialTheme.typography.bodySmall,
                    color = financeStateColor(state),
                    maxLines = 1,
                )
            }
            if (record.isPartlyPaid) {
                IosProgressBar(
                    progress = (record.paidAmount / record.amount).toFloat(),
                    color = IosColors.Green,
                    height = 4.dp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        IosIconButton(onClick = onToggle, modifier = Modifier.semantics { contentDescription = toggleLabel }) {
            Icon(
                if (record.settled) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (record.settled) IosColors.Green else colors.outline,
                modifier = Modifier.size(25.dp),
            )
        }
    }
}

@Composable
internal fun financeStateColor(state: FinanceDueState): Color = when (state) {
    FinanceDueState.OVERDUE -> MaterialTheme.colorScheme.error
    FinanceDueState.DUE_TODAY, FinanceDueState.DUE_SOON -> iosWarning()
    FinanceDueState.SETTLED -> iosPositive()
    FinanceDueState.SCHEDULED, FinanceDueState.UNDATED -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** The date as a reader says it: a distance within a week, a full date further away. */
@Composable
internal fun financeDueLabel(record: FinanceRecord, today: LocalDate, zone: ZoneId, settings: AppSettings, numeralMode: NumeralMode): String {
    if (record.settled) return stringResource(R.string.finance_status_settled)
    val due = record.dueDate(zone) ?: return stringResource(R.string.finance_no_date)
    val days = ChronoUnit.DAYS.between(today, due).toInt()
    val text = when {
        days == 0 -> stringResource(R.string.notification_when_today)
        days == 1 -> stringResource(R.string.notification_when_tomorrow)
        days == -1 -> stringResource(R.string.notification_when_yesterday)
        days in 2..7 -> stringResource(R.string.notification_when_in_days, days.toString())
        days in -30..-2 -> stringResource(R.string.notification_when_days_ago, (-days).toString())
        else -> return formatCalendarDate(due, settings.countdownCalendar, settings.languageTag, numeralMode, zone)
    }
    return TextNormalizer.formatDigits(text, numeralMode)
}

internal fun FinanceRecord.kindIcon(): ImageVector = when {
    !isDebt -> Icons.Outlined.ReceiptLong
    isReceivable -> Icons.Outlined.Savings
    else -> Icons.Outlined.AccountBalanceWallet
}

internal fun FinanceRecord.kindColor(): Color = when {
    settled -> IosColors.Gray
    isReceivable -> IosColors.Green
    isDebt -> IosColors.Indigo
    else -> IosColors.Blue
}

internal fun FinanceRecord.kindLabel(): Int = when {
    isDebt && isReceivable -> R.string.finance_new_debt_lent
    isDebt -> R.string.finance_new_debt_owed
    isReceivable -> R.string.finance_new_check_received
    else -> R.string.finance_new_check_written
}

private fun listKindLabel(kind: FinanceListKind): Int = when (kind) {
    FinanceListKind.ALL -> R.string.finance_filter_all
    FinanceListKind.DEBTS -> R.string.finance_filter_debts
    FinanceListKind.CHECKS -> R.string.finance_filter_checks
}

private fun sortLabel(sort: FinanceSort): Int = when (sort) {
    FinanceSort.DUE -> R.string.finance_sort_due
    FinanceSort.AMOUNT -> R.string.finance_sort_amount
    FinanceSort.RECENT -> R.string.finance_sort_recent
}

private fun statusFilterLabel(filter: FinanceStatusFilter): Int = when (filter) {
    FinanceStatusFilter.ALL -> R.string.finance_filter_all_status
    FinanceStatusFilter.OPEN -> R.string.finance_filter_open
    FinanceStatusFilter.OVERDUE -> R.string.finance_filter_overdue
    FinanceStatusFilter.SETTLED -> R.string.finance_filter_settled
}

/** An amount with the name of its currency: "۱٬۲۰۰٬۰۰۰ تومان". */
@Composable
internal fun financeMoney(amount: BigDecimal, currency: String, languageTag: String, numeralMode: NumeralMode): String =
    "${formatFinanceAmount(amount, currency, languageTag, numeralMode)} ${currencyName(currency)}"

@Composable
internal fun financeMoney(amount: Double, currency: String, languageTag: String, numeralMode: NumeralMode): String =
    financeMoney(BigDecimal.valueOf(amount), currency, languageTag, numeralMode)

/**
 * The currency's localized name — codes like "IRT" read as English in a Persian ledger.
 *
 * A name is the whole label: Toman is the app's only Iranian currency (legacy Rial records are
 * folded into Toman by the repository), so a code beside it would say the same thing twice.
 */
@Composable
private fun currencyName(currency: String): String =
    financeCurrencyRes(currency)?.let { stringResource(it) } ?: currency

/** A plain text summary for a message or a note: the totals, then the open records in date order. */
private fun shareFinanceSummary(
    context: Context,
    insights: FinanceInsights,
    records: List<FinanceRecord>,
    settings: AppSettings,
    numeralMode: NumeralMode,
    today: LocalDate,
    zone: ZoneId,
) {
    fun money(amount: BigDecimal, currency: String) =
        "${formatFinanceAmount(amount, currency, settings.languageTag, numeralMode)} ${financeCurrencyRes(currency)?.let(context::getString) ?: currency}"
    fun totals(label: Int, values: Map<String, BigDecimal>) = values.takeIf { it.isNotEmpty() }
        ?.let { "${context.getString(label)}: ${it.map { (currency, amount) -> money(amount, currency) }.joinToString("، ".takeIf { settings.languageTag == "fa" } ?: ", ")}" }
    val title = context.getString(R.string.finance_share_title)
    val text = buildList {
        add("$title · ${formatCalendarDate(today, settings.countdownCalendar, settings.languageTag, numeralMode, zone)}")
        add("")
        totals(R.string.finance_to_pay, insights.payable)?.let(::add)
        totals(R.string.finance_to_receive, insights.receivable)?.let(::add)
        totals(R.string.finance_overdue_amount_title, insights.overdueAmounts)?.let(::add)
        add("")
        records.filterNot { it.settled }.take(SHARED_RECORDS).forEach { record ->
            val due = record.dueDate(zone)?.let { formatCalendarDate(it, settings.countdownCalendar, settings.languageTag, numeralMode, zone) }
            add("• " + listOfNotNull(record.title, money(BigDecimal.valueOf(record.shownAmount), record.currency), due).joinToString(" · "))
        }
    }.joinToString("\n").trim()
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, title)) }
}

private const val COLLAPSED_RECORDS = 6
private const val SHARED_RECORDS = 30
