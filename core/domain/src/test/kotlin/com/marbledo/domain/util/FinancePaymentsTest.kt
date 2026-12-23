package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FinancePaymentsTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val today = LocalDate.of(2026, 12, 23)

    private fun due(days: Long) = today.plusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `part payments leave the rest open and the last one settles the debt`() {
        val debt = Debt(id = 1, title = "Loan", amount = 1_000.0)
        val once = FinancePayments.add(debt, 400.0)
        assertEquals(600.0, once.remainingAmount)
        assertTrue(once.isPartlyPaid)
        assertFalse(once.isPaid)

        val done = FinancePayments.add(once, 600.0)
        assertTrue(done.isPaid)
        assertEquals(0.0, done.remainingAmount)
        assertFalse(done.isPartlyPaid)
    }

    @Test
    fun `payments add up in decimal and never exceed the total`() {
        var debt = Debt(title = "Coffee", amount = 0.3, currency = "EUR")
        repeat(3) { debt = FinancePayments.add(debt, 0.1) }
        assertTrue(debt.isPaid, "0.1 three times is 0.3, not 0.30000000000000004")
        assertEquals(0.3, debt.paidAmount)

        val over = FinancePayments.add(Debt(title = "Rent", amount = 50.0), 80.0)
        assertEquals(50.0, over.paidAmount)
        assertThrows(IllegalArgumentException::class.java) { FinancePayments.add(over, 0.0) }
    }

    @Test
    fun `instalments add up to the total and the last one carries the remainder`() {
        assertEquals(listOf(333.0, 333.0, 334.0), FinancePayments.split(1_000.0, 3, decimals = 0))
        assertEquals(listOf(3.33, 3.33, 3.34), FinancePayments.split(10.0, 3, decimals = 2))
        assertEquals(listOf(75.0), FinancePayments.split(75.0, 1, decimals = 0))
    }

    @Test
    fun `a monthly plan that starts on the 31st returns to the 31st`() {
        assertEquals(
            listOf(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31)),
            FinancePayments.monthlyDates(LocalDate.of(2027, 1, 31), 3),
        )
    }

    @Test
    fun `money owed to the user is kept apart from money the user owes`() {
        val insights = FinanceInsights.build(
            debts = listOf(
                Debt(title = "Loan", amount = 900.0, paidAmount = 300.0),
                Debt(title = "Lent to Ali", amount = 200.0, isReceivable = true),
            ),
            checks = listOf(
                Check(title = "Written", amount = 100.0),
                Check(title = "To cash", amount = 50.0, isReceivable = true),
            ),
            today = today,
            zone = zone,
        )
        assertEquals(0, BigDecimal("700").compareTo(insights.payable.getValue("IRT")))
        assertEquals(0, BigDecimal("250").compareTo(insights.receivable.getValue("IRT")))
        assertEquals(0, BigDecimal("-450").compareTo(insights.net.getValue("IRT")))
        assertEquals(0, BigDecimal("600").compareTo(insights.outstandingDebts.getValue("IRT")))
        assertEquals(2, insights.openReceivableCount)
    }

    @Test
    fun `the month of settled this month follows the bounds it is given`() {
        // The 1st of Dey 1405 is 22 December 2026: the 21st still belongs to Azar.
        val azar = LocalDate.of(2026, 12, 21).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val dey = LocalDate.of(2026, 12, 22).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val insights = FinanceInsights.build(
            debts = listOf(
                Debt(title = "Azar", amount = 1.0, isPaid = true, updatedAtEpochMillis = azar),
                Debt(title = "Dey", amount = 2.0, isPaid = true, updatedAtEpochMillis = dey),
            ),
            checks = emptyList(),
            today = today,
            zone = zone,
            monthStart = LocalDate.of(2026, 12, 22),
            nextMonthStart = LocalDate.of(2027, 1, 21),
        )
        assertEquals(1, insights.settledThisMonthCount)
        assertEquals(mapOf("IRT" to BigDecimal("2.0")), insights.settledThisMonthAmounts)
    }

    @Test
    fun `the outlook groups what is ahead by month and leaves overdue and settled records out`() {
        val months = FinanceOutlook.build(
            debts = listOf(
                Debt(title = "Late", amount = 5.0, dueAtEpochMillis = due(-2)),
                Debt(title = "Today", amount = 10.0, dueAtEpochMillis = due(0)),
                Debt(title = "January", amount = 20.0, paidAmount = 5.0, dueAtEpochMillis = due(20)),
                Debt(title = "Paid", amount = 40.0, isPaid = true, dueAtEpochMillis = due(21)),
                Debt(title = "No date", amount = 80.0),
            ),
            checks = listOf(Check(title = "To cash", amount = 7.0, isReceivable = true, dueAtEpochMillis = due(22))),
            today = today,
            zone = zone,
        )
        assertEquals(listOf(2026 to 12, 2027 to 1), months.map { it.year to it.month })
        assertEquals(0, BigDecimal("10").compareTo(months[0].payable.getValue("IRT")))
        assertEquals(0, BigDecimal("15").compareTo(months[1].payable.getValue("IRT")))
        assertEquals(0, BigDecimal("7").compareTo(months[1].receivable.getValue("IRT")))
        assertEquals(2, months[1].count)
    }

    @Test
    fun `both directions with one person add up to one balance`() {
        val people = FinancePeople.build(
            listOf(
                Debt(1, "Lunch", 100.0, creditor = "علي ", updatedAtEpochMillis = 1),
                Debt(2, "Loan", 500.0, creditor = "علی", isReceivable = true, paidAmount = 150.0, updatedAtEpochMillis = 2),
                Debt(3, "Old", 900.0, creditor = "علی", isPaid = true),
                Debt(4, "Rent", 10.0, "USD", creditor = "Sara"),
                Debt(5, "No name", 10.0),
            ),
        )
        assertEquals(listOf("علی", "Sara"), people.map { it.name })
        assertEquals(0, people[0].balance.getValue("IRT").compareTo(java.math.BigDecimal("250")))
        assertEquals(0, people[1].balance.getValue("USD").compareTo(java.math.BigDecimal("-10")))
        assertEquals(2, people[0].openCount)
    }

    @Test
    fun `editing the amount keeps the part payments and settles a covered debt`() {
        val debt = Debt(title = "Loan", amount = 100.0, paidAmount = 40.0)

        assertEquals(40.0, FinancePayments.reconcile(debt.copy(amount = 200.0)).paidAmount)
        assertEquals(false, FinancePayments.reconcile(debt.copy(amount = 200.0)).isPaid)
        val covered = FinancePayments.reconcile(debt.copy(amount = 30.0))
        assertEquals(30.0, covered.paidAmount)
        assertEquals(true, covered.isPaid)
        // Nothing was paid yet, so a zero amount does not settle itself.
        assertEquals(false, FinancePayments.reconcile(Debt(title = "Free", amount = 0.0)).isPaid)
    }
}
