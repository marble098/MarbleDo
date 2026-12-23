package com.marbledo.domain.util

import com.marbledo.domain.model.Debt
import java.math.BigDecimal

/** Where the user stands with one person: what is open in both directions, by currency. */
data class FinancePerson(
    /** The name as it was typed most recently. */
    val name: String,
    /** Positive when the person owes the user, negative when the user owes the person. */
    val balance: Map<String, BigDecimal>,
    val openCount: Int,
)

/** Groups open debts by the person they are with, so "how much do I owe Ali?" has one answer. */
object FinancePeople {
    fun build(debts: List<Debt>, limit: Int = 5): List<FinancePerson> =
        debts.filter { !it.isPaid && it.creditor.isNotBlank() }
            // "علی" typed with an Arabic yeh, or with a trailing space, is still the same person.
            .groupBy { TextNormalizer.searchKey(it.creditor) }
            .values
            .map { rows ->
                val owedToUser = FinanceInsights.totalsByCurrency(rows.filter { it.isReceivable }.map { it.currency to it.remainingAmount })
                val owedByUser = FinanceInsights.totalsByCurrency(rows.filterNot { it.isReceivable }.map { it.currency to it.remainingAmount })
                FinancePerson(
                    name = rows.maxBy { it.updatedAtEpochMillis }.creditor.trim(),
                    balance = (owedToUser.keys + owedByUser.keys).toSortedSet().associateWith { currency ->
                        (owedToUser[currency] ?: BigDecimal.ZERO) - (owedByUser[currency] ?: BigDecimal.ZERO)
                    },
                    openCount = rows.size,
                )
            }
            .sortedWith(compareByDescending<FinancePerson> { it.openCount }.thenBy { it.name })
            .take(limit)
}
