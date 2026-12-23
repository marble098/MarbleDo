package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What one month asks for and brings in, by currency. */
data class FinanceMonth(
    val year: Int,
    val month: Int,
    val payable: Map<String, BigDecimal>,
    val receivable: Map<String, BigDecimal>,
    val count: Int,
)

/**
 * The next months at a glance: open records with a due date from today on, grouped by the month they
 * fall in. What is already overdue is left out, because it belongs to now and has its own place.
 */
object FinanceOutlook {
    fun build(
        debts: List<Debt>,
        checks: List<Check>,
        today: LocalDate,
        zone: ZoneId,
        limit: Int = 4,
        /** Year and month of a day in the calendar the user reads. */
        monthOf: (LocalDate) -> Pair<Int, Int> = { it.year to it.monthValue },
    ): List<FinanceMonth> {
        data class Item(val month: Pair<Int, Int>, val receivable: Boolean, val money: Pair<String, Double>)
        fun month(due: Long?): Pair<Int, Int>? = due
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            ?.takeIf { !it.isBefore(today) }
            ?.let(monthOf)

        val items = debts.filterNot { it.isPaid }.mapNotNull { debt ->
            month(debt.dueAtEpochMillis)?.let { Item(it, debt.isReceivable, debt.currency to debt.remainingAmount) }
        } + checks.filterNot { it.isCleared }.mapNotNull { check ->
            month(check.dueAtEpochMillis)?.let { Item(it, check.isReceivable, check.currency to check.amount) }
        }
        return items.groupBy { it.month }
            .toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
            .map { (month, rows) ->
                FinanceMonth(
                    year = month.first,
                    month = month.second,
                    payable = FinanceInsights.totalsByCurrency(rows.filterNot { it.receivable }.map { it.money }),
                    receivable = FinanceInsights.totalsByCurrency(rows.filter { it.receivable }.map { it.money }),
                    count = rows.size,
                )
            }
            .take(limit)
    }
}
