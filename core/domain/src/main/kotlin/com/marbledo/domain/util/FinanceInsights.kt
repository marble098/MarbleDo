package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Semantic timing of an unsettled financial item, relative to the user's local day. */
enum class FinanceDueState {
    SETTLED,
    OVERDUE,
    DUE_TODAY,
    DUE_SOON,
    SCHEDULED,
    UNDATED,
}

data class FinanceInsights(
    /** What is left to pay on the user's own debts, by currency. Different currencies are never added together. */
    val outstandingDebts: Map<String, BigDecimal>,
    /** Uncleared cheques the user has written, by currency. Different currencies are never added together. */
    val pendingChecks: Map<String, BigDecimal>,
    val overdueCount: Int,
    val dueTodayCount: Int,
    val dueSoonCount: Int,
    val undatedCount: Int,
    val openDebtCount: Int,
    val openCheckCount: Int,
    /** Money already past its due date, grouped by currency. */
    val overdueAmounts: Map<String, BigDecimal>,
    /** Items settled since the first day of the current local month. */
    val settledThisMonthCount: Int,
    /** What was settled this month, grouped by currency, counted at the moment of settling. */
    val settledThisMonthAmounts: Map<String, BigDecimal>,
    /** Everything open that the user has to pay: debts and written cheques together. */
    val payable: Map<String, BigDecimal> = emptyMap(),
    /** Everything open that the user will receive: money lent and cheques to cash. */
    val receivable: Map<String, BigDecimal> = emptyMap(),
    val openReceivableCount: Int = 0,
) {
    /** What would be left in each currency if every open record were settled today; negative means owing. */
    val net: Map<String, BigDecimal>
        get() = (payable.keys + receivable.keys).toSortedSet().associateWith { currency ->
            (receivable[currency] ?: BigDecimal.ZERO) - (payable[currency] ?: BigDecimal.ZERO)
        }

    companion object {
        /**
         * [monthStart] and [nextMonthStart] bound "this month". They default to the Gregorian month;
         * a Persian ledger passes the Jalali one, so that "settled this month" starts on the 1st of دی.
         */
        fun build(
            debts: List<Debt>,
            checks: List<Check>,
            today: LocalDate = LocalDate.now(),
            zone: ZoneId = ZoneId.systemDefault(),
            monthStart: LocalDate = today.withDayOfMonth(1),
            nextMonthStart: LocalDate = monthStart.plusMonths(1),
        ): FinanceInsights {
            val openDebts = debts.filterNot { it.isPaid }
            val openChecks = checks.filterNot { it.isCleared }
            val allOpen = openDebts.map { it.dueAtEpochMillis } + openChecks.map { it.dueAtEpochMillis }
            val states = allOpen.map { dueAt -> dueState(dueAt, settled = false, today, zone) }

            val overduePairs = openDebts.filter { dueState(it.dueAtEpochMillis, false, today, zone) == FinanceDueState.OVERDUE }
                .map { it.currency to it.remainingAmount } +
                openChecks.filter { dueState(it.dueAtEpochMillis, false, today, zone) == FinanceDueState.OVERDUE }
                    .map { it.currency to it.amount }

            // "This month" is the local calendar month of the user's today; an item counts where
            // it was settled (its last update), which is what the ledger's timestamp records.
            val monthFrom = monthStart.atStartOfDay(zone).toInstant().toEpochMilli()
            val monthUntil = nextMonthStart.atStartOfDay(zone).toInstant().toEpochMilli()
            val settledDebtPairs = debts.filter { it.isPaid && it.updatedAtEpochMillis in monthFrom until monthUntil }
                .map { it.currency to it.amount }
            val settledCheckPairs = checks.filter { it.isCleared && it.updatedAtEpochMillis in monthFrom until monthUntil }
                .map { it.currency to it.amount }
            val settledPairs = settledDebtPairs + settledCheckPairs

            val payableDebts = openDebts.filterNot { it.isReceivable }.map { it.currency to it.remainingAmount }
            val payableChecks = openChecks.filterNot { it.isReceivable }.map { it.currency to it.amount }
            val receivable = openDebts.filter { it.isReceivable }.map { it.currency to it.remainingAmount } +
                openChecks.filter { it.isReceivable }.map { it.currency to it.amount }

            return FinanceInsights(
                outstandingDebts = totalsByCurrency(payableDebts),
                pendingChecks = totalsByCurrency(payableChecks),
                overdueCount = states.count { it == FinanceDueState.OVERDUE },
                dueTodayCount = states.count { it == FinanceDueState.DUE_TODAY },
                dueSoonCount = states.count { it == FinanceDueState.DUE_SOON },
                undatedCount = states.count { it == FinanceDueState.UNDATED },
                openDebtCount = openDebts.size,
                openCheckCount = openChecks.size,
                overdueAmounts = totalsByCurrency(overduePairs),
                settledThisMonthCount = settledPairs.size,
                settledThisMonthAmounts = totalsByCurrency(settledPairs),
                payable = totalsByCurrency(payableDebts + payableChecks),
                receivable = totalsByCurrency(receivable),
                openReceivableCount = receivable.size,
            )
        }

        fun dueState(
            dueAtEpochMillis: Long?,
            settled: Boolean,
            today: LocalDate = LocalDate.now(),
            zone: ZoneId = ZoneId.systemDefault(),
        ): FinanceDueState {
            if (settled) return FinanceDueState.SETTLED
            val due = dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                ?: return FinanceDueState.UNDATED
            return when {
                due.isBefore(today) -> FinanceDueState.OVERDUE
                due == today -> FinanceDueState.DUE_TODAY
                !due.isAfter(today.plusDays(7)) -> FinanceDueState.DUE_SOON
                else -> FinanceDueState.SCHEDULED
            }
        }

        internal fun totalsByCurrency(amounts: List<Pair<String, Double>>): Map<String, BigDecimal> =
            amounts
                .groupBy({ it.first.ifBlank { "—" } }, { it.second })
                .toSortedMap()
                .mapValues { (_, values) -> values.fold(BigDecimal.ZERO) { total, amount -> total + BigDecimal.valueOf(amount) } }
    }
}
