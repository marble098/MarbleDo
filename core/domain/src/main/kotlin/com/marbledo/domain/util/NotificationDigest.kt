package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.HabitKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The one payment the shade names, and how many more are waiting behind it. */
data class NotificationPayment(
    val title: String,
    val amount: Double,
    val currency: String,
    val isReceivable: Boolean,
    /** Days from today: negative when the date has passed. */
    val daysUntil: Int,
    /** Other records inside the same window. */
    val more: Int,
)

/** How much of today's habit plan is done. */
data class NotificationHabits(val done: Int, val planned: Int)

/**
 * What the daily card says besides the tasks: the nearest payment and today's habits. Pure rules, so
 * the shade, the Settings preview and the tests read the same day the same way.
 */
object NotificationDigest {
    /** A payment is worth a line from three days before its date, and stays until it is settled. */
    const val PAYMENT_WINDOW_DAYS = 3

    fun daysUntil(epochMillis: Long, today: LocalDate, zone: ZoneId): Int =
        ChronoUnit.DAYS.between(today, Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()).toInt()

    fun nextPayment(debts: List<Debt>, checks: List<Check>, today: LocalDate, zone: ZoneId): NotificationPayment? {
        val near = open(debts, checks, today, zone).filter { it.daysUntil <= PAYMENT_WINDOW_DAYS }
            // The user's own obligations come first; on the same day the larger one leads.
            .sortedWith(compareBy<NotificationPayment> { it.isReceivable }.thenBy { it.daysUntil }.thenByDescending { it.amount })
        return near.firstOrNull()?.copy(more = near.size - 1)
    }

    /** The largest payment due on [date] itself, for a day that was picked in the strip. */
    fun paymentOn(debts: List<Debt>, checks: List<Check>, date: LocalDate, today: LocalDate, zone: ZoneId): NotificationPayment? {
        val due = open(debts, checks, today, zone)
            .filter { it.daysUntil == ChronoUnit.DAYS.between(today, date).toInt() }
            .sortedWith(compareBy<NotificationPayment> { it.isReceivable }.thenByDescending { it.amount })
        return due.firstOrNull()?.copy(more = due.size - 1)
    }

    private fun open(debts: List<Debt>, checks: List<Check>, today: LocalDate, zone: ZoneId): List<NotificationPayment> =
        debts.filterNot { it.isPaid }.mapNotNull { debt ->
            debt.dueAtEpochMillis?.let {
                NotificationPayment(debt.title, debt.remainingAmount, debt.currency, debt.isReceivable, daysUntil(it, today, zone), 0)
            }
        } + checks.filterNot { it.isCleared }.mapNotNull { check ->
            check.dueAtEpochMillis?.let {
                NotificationPayment(check.title, check.amount, check.currency, check.isReceivable, daysUntil(it, today, zone), 0)
            }
        }

    /** Only habits to *do* are counted: a habit to quit has nothing to tick off. */
    fun habits(habits: List<Habit>, entries: List<HabitEntry>, today: LocalDate): NotificationHabits? {
        val planned = habits.filter { habit ->
            !habit.isArchived && habit.kind == HabitKind.BUILD && habit.schedule.isScheduled(today) &&
                habit.startDateOrNull()?.isAfter(today) != true
        }
        if (planned.isEmpty()) return null
        val values = entries.filter { it.date == today.toString() }.associate { it.habitId to it.value }
        return NotificationHabits(
            done = planned.count { HabitAnalytics.isDone(it, values[it.id] ?: 0) },
            planned = planned.size,
        )
    }
}
