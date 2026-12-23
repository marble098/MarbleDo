package com.marbledo.domain.util

import com.marbledo.domain.model.Debt
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** The arithmetic of paying in parts and of splitting one debt over several months. */
object FinancePayments {
    /** An instalment plan is at most three years of monthly payments. */
    const val MAX_INSTALLMENTS = 36

    /**
     * [debt] after [amount] more has been paid. The sum is taken in decimal, so three payments of
     * 0.1 make 0.3; anything over the total counts as the total, and reaching it settles the record.
     */
    fun add(debt: Debt, amount: Double): Debt {
        require(amount.isFinite() && amount > 0.0) { "A payment must be more than zero" }
        val total = BigDecimal.valueOf(debt.amount)
        val paid = BigDecimal.valueOf(debt.paidAmount).add(BigDecimal.valueOf(amount)).min(total)
        return debt.copy(paidAmount = paid.toDouble(), isPaid = paid >= total)
    }

    /**
     * [debt] after its amount was edited. The part payments stay, but they never exceed the new
     * amount, and a debt they now cover is settled instead of staying open with nothing left.
     */
    fun reconcile(debt: Debt): Debt {
        if (debt.paidAmount <= 0.0) return debt
        val paid = minOf(debt.paidAmount, debt.amount)
        return debt.copy(paidAmount = paid, isPaid = debt.isPaid || paid >= debt.amount)
    }

    /**
     * Splits [total] into [count] payments that add up to it exactly. Every part is rounded down to
     * [decimals] places and the last one carries what the rounding left over.
     */
    fun split(total: Double, count: Int, decimals: Int): List<Double> {
        require(count in 1..MAX_INSTALLMENTS) { "Between 1 and $MAX_INSTALLMENTS instalments" }
        val whole = BigDecimal.valueOf(total)
        val part = whole.divide(BigDecimal(count), decimals, RoundingMode.DOWN)
        val last = whole.subtract(part.multiply(BigDecimal(count - 1)))
        return List(count) { index -> (if (index == count - 1) last else part).toDouble() }
    }

    /**
     * The due dates of a monthly plan. [plusMonths] is the calendar's own step and always counts
     * from [first], so a plan that starts on the 31st returns to the 31st after a short month.
     */
    fun monthlyDates(first: LocalDate, count: Int, plusMonths: (LocalDate, Int) -> LocalDate = { date, months -> date.plusMonths(months.toLong()) }): List<LocalDate> =
        List(count.coerceIn(1, MAX_INSTALLMENTS)) { index -> if (index == 0) first else plusMonths(first, index) }
}
