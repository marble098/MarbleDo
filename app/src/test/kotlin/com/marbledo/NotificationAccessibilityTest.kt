package com.marbledo

import com.marble098.marbledo.notifications.NotificationCard
import com.marble098.marbledo.notifications.NotificationLine
import com.marble098.marbledo.notifications.NotificationLook
import com.marble098.marbledo.notifications.NotificationMood
import com.marble098.marbledo.notifications.NotificationState
import com.marble098.marbledo.notifications.NotificationTask
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Spoken content must follow the visible rows, without hidden tasks or a word said twice. */
class NotificationAccessibilityTest {
    private fun card() = NotificationCard(
        date = LocalDate.of(2026, 12, 23),
        isToday = true,
        title = "Wednesday 2 Dey 1405",
        dateTitle = "2 Dey 1405",
        monthTitle = "Wednesday · Dey 1405",
        weekday = "Wednesday",
        dayNumber = "2",
        otherDates = "Dec 23, 2026  ·  13 Rajab 1448",
        collapsedTitle = "Wednesday 2 Dey · Dec 23 · 13 Rajab",
        isHoliday = false,
        state = NotificationState.TODAY,
        stateLabel = "4 tasks",
        progress = 0.25f,
        progressLabel = "1 of 4 done today",
        tasks = listOf(NotificationTask(1L, "First task", "09:00", isLate = false), NotificationTask(2L, "Second task", null, isLate = false)),
        emptyText = "Nothing due",
        occasions = NotificationLine("Occasion name", "Holiday"),
        payment = NotificationLine("Rent · 900", "Tomorrow"),
        mood = NotificationMood.TASKS_DUE,
        statusDigits = "2",
    )

    @Test
    fun `speech follows the dates, the state, the tasks and the digest, each with its value`() {
        assertEquals(
            "Wednesday 2 Dey 1405. Dec 23, 2026  ·  13 Rajab 1448. 4 tasks. 1 of 4 done today. First task. 09:00. " +
                "Second task. Occasion name. Holiday. Rent · 900. Tomorrow",
            card().spoken(),
        )
    }

    @Test
    fun `an empty day says so and announces no invisible row`() {
        val empty = card().copy(tasks = emptyList(), progress = 0f, progressLabel = null, occasions = null, payment = null)
        assertEquals("Wednesday 2 Dey 1405. Dec 23, 2026  ·  13 Rajab 1448. 4 tasks. Nothing due", empty.spoken())
    }

    @Test
    fun `the headline never repeats what the look shows beside it`() {
        // The tile of the classic look says the weekday, the poster shows the day as a large number.
        assertEquals("2 Dey 1405", card().headline(NotificationLook.CLASSIC))
        assertEquals("Wednesday · Dey 1405", card().headline(NotificationLook.EDITORIAL))
        assertEquals("Wednesday 2 Dey 1405", card().headline(NotificationLook.MINIMAL))
        assertEquals("Wednesday 2 Dey 1405", card().headline(NotificationLook.BANNER))
    }
}
