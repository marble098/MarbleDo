package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.HabitKind
import com.marbledo.domain.model.HabitTracking
import java.time.LocalDate
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NotificationDigestTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val today = LocalDate.of(2026, 12, 23)
    private fun at(days: Long) = today.plusDays(days).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `days are counted by the calendar and not by 24 hour blocks`() {
        val lateLastNight = today.minusDays(1).atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        assertEquals(-1, NotificationDigest.daysUntil(lateLastNight, today, zone))
        assertEquals(1, NotificationDigest.daysUntil(today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), today, zone))
    }

    @Test
    fun `the most overdue obligation leads and the rest are counted`() {
        val payment = NotificationDigest.nextPayment(
            debts = listOf(
                Debt(1, "Rent", 900.0, dueAtEpochMillis = at(1)),
                Debt(2, "Ali", 300.0, dueAtEpochMillis = at(-3), paidAmount = 100.0),
                Debt(3, "Settled", 50.0, dueAtEpochMillis = at(0), isPaid = true),
                Debt(4, "Undated", 50.0),
            ),
            checks = listOf(Check(1, "Far away", 700.0, dueAtEpochMillis = at(4))),
            today = today, zone = zone,
        )!!
        assertEquals("Ali", payment.title)
        assertEquals(200.0, payment.amount)
        assertEquals(-3, payment.daysUntil)
        assertEquals(1, payment.more)
    }

    @Test
    fun `money to receive never hides money to pay`() {
        val payment = NotificationDigest.nextPayment(
            debts = listOf(Debt(1, "Lent", 10.0, dueAtEpochMillis = at(-9), isReceivable = true)),
            checks = listOf(Check(1, "Shop", 5.0, dueAtEpochMillis = at(2))),
            today = today, zone = zone,
        )!!
        assertEquals("Shop", payment.title)
        assertNull(NotificationDigest.nextPayment(emptyList(), emptyList(), today, zone))
    }

    @Test
    fun `a picked day names only its own payments`() {
        val debts = listOf(
            Debt(1, "Rent", 900.0, dueAtEpochMillis = at(5)),
            Debt(2, "Small", 100.0, dueAtEpochMillis = at(5)),
            Debt(3, "Late", 5000.0, dueAtEpochMillis = at(-2)),
        )
        val payment = NotificationDigest.paymentOn(debts, emptyList(), today.plusDays(5), today, zone)!!
        assertEquals("Rent", payment.title)
        assertEquals(1, payment.more)
        assertEquals(5, payment.daysUntil)
        assertNull(NotificationDigest.paymentOn(debts, emptyList(), today.plusDays(4), today, zone))
    }

    @Test
    fun `only habits to do today are counted`() {
        val water = Habit(1, "Water", tracking = HabitTracking.COUNT, dailyTarget = 8, startDate = "2026-12-01")
        val read = Habit(2, "Read", startDate = "2026-12-01")
        val habits = listOf(
            water, read,
            Habit(3, "Smoking", kind = HabitKind.QUIT, startDate = "2026-12-01"),
            Habit(4, "Old", isArchived = true, startDate = "2026-12-01"),
            Habit(5, "Next week", startDate = "2026-12-30"),
        )
        val entries = listOf(HabitEntry(1, today.toString(), 3), HabitEntry(2, today.toString(), 1), HabitEntry(1, "2026-12-22", 8))
        assertEquals(NotificationHabits(done = 1, planned = 2), NotificationDigest.habits(habits, entries, today))
        assertNull(NotificationDigest.habits(habits.drop(2), entries, today))
    }
}
