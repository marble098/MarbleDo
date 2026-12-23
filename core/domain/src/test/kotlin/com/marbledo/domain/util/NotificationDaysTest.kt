package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.Task
import java.time.LocalDate
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotificationDaysTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val today = LocalDate.of(2026, 12, 23)
    private fun at(days: Long, hour: Int = 9) = today.plusDays(days).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `a picked day is shown only while it is in the strip`() {
        assertEquals(today, NotificationDays.shown(null, today))
        assertEquals(today.plusDays(6), NotificationDays.shown(today.plusDays(6), today))
        // The card was left on yesterday's pick over midnight, or the clock was changed.
        assertEquals(today, NotificationDays.shown(today.minusDays(1), today))
        assertEquals(today, NotificationDays.shown(today.plusDays(7), today))
    }

    @Test
    fun `each day counts what is still open on it`() {
        val load = NotificationDays.load(
            tasks = listOf(
                Task(id = 1, title = "Late", dueAtEpochMillis = at(-2)),
                Task(id = 2, title = "Today", dueAtEpochMillis = at(0)),
                Task(id = 3, title = "Done", dueAtEpochMillis = at(1), isCompleted = true),
                Task(id = 4, title = "Archived", dueAtEpochMillis = at(1), isArchived = true),
                Task(id = 5, title = "Undated"),
            ),
            debts = listOf(Debt(1, "Rent", 900.0, dueAtEpochMillis = at(2)), Debt(2, "Paid", 9.0, dueAtEpochMillis = at(3), isPaid = true)),
            checks = listOf(Check(1, "Shop", 5.0, dueAtEpochMillis = at(2)), Check(2, "Cleared", 5.0, dueAtEpochMillis = at(3), isCleared = true)),
            today = today, zone = zone,
        )
        assertEquals(NotificationDays.COUNT, load.size)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 0), load.map { it.tasks })
        assertEquals(listOf(0, 0, 2, 0, 0, 0, 0), load.map { it.payments })
        assertTrue(load[2].isBusy)
        assertFalse(load[3].isBusy)
        assertEquals(today.plusDays(6), load.last().date)
    }

    @Test
    fun `a day lists its open tasks by the clock`() {
        val tasks = listOf(
            Task(id = 1, title = "Evening", dueAtEpochMillis = at(1, 19)),
            Task(id = 2, title = "Morning", dueAtEpochMillis = at(1, 8)),
            Task(id = 3, title = "All day", dueAtEpochMillis = at(1, 12), isAllDay = true),
            Task(id = 4, title = "Another day", dueAtEpochMillis = at(2)),
        )
        assertEquals(listOf("All day", "Morning", "Evening"), NotificationDays.tasksOn(tasks, today.plusDays(1), zone).map { it.title })
    }
}
