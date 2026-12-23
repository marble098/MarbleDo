package com.marble098.marbledo

import com.marbledo.domain.model.Task
import java.time.Instant
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PlanningHorizonTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z").toEpochMilli()
    private val zone = ZoneOffset.UTC
    private fun task(id: Long, delta: Long?, allDay: Boolean = false) = Task(
        id = id, title = "Task $id", dueAtEpochMillis = delta?.let { now + it }, isAllDay = allDay,
    )

    @Test fun `scheduled tasks sorted independently of completion and archive`() {
        val rows = listOf(task(4, 60000), task(2, 0), task(1, null), task(3, -60000), task(5, 1).copy(isCompleted = true), task(6, 2).copy(isArchived = true))
        assertEquals(listOf(2L, 4L), timelineTasks(rows, now, false, false, zone).map { it.id })
        assertEquals(listOf(4L, 2L, 3L), timelineTasks(rows, now, true, true, zone).map { it.id })
    }

    @Test fun `all day tasks are not overdue during their own day`() {
        assertEquals(listOf(1L), timelineTasks(listOf(task(1, -3600000, true), task(2, -86400000, true)), now, false, false, zone).map { it.id })
    }

    @Test fun `a countdown counts midnights, not blocks of a day`() {
        val lateEvening = Instant.parse("2026-12-16T23:00:00Z").toEpochMilli()
        val twoHoursLater = lateEvening + 2 * 3_600_000L
        assertEquals(1L, calendarDaysUntil(twoHoursLater, lateEvening, zone))
        assertEquals(0L, calendarDaysUntil(now + 3_600_000L, now, zone))
        assertEquals(0L, calendarDaysUntil(now - 5 * 86_400_000L, now, zone))
    }
}
