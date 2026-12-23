package com.marbledo.domain.util

import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How many things wait on one day of the notification's strip. */
data class NotificationDayLoad(val date: LocalDate, val tasks: Int, val payments: Int) {
    val isBusy: Boolean get() = tasks > 0 || payments > 0
}

/**
 * The seven days the daily card can show, and which of them it shows now.
 *
 * The strip starts with today and not with Saturday: on a Friday a calendar week is six days that are
 * over. Pure rules, so the shade, the Settings preview and the tests agree.
 */
object NotificationDays {
    const val COUNT = 7

    /** The day that was picked in the strip, or today when there is none or it has left the strip. */
    fun shown(picked: LocalDate?, today: LocalDate): LocalDate =
        picked?.takeIf { !it.isBefore(today) && it.isBefore(today.plusDays(COUNT.toLong())) } ?: today

    fun load(tasks: List<Task>, debts: List<Debt>, checks: List<Check>, today: LocalDate, zone: ZoneId): List<NotificationDayLoad> {
        fun day(epochMillis: Long) = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val tasksByDay = tasks.filter { !it.isArchived && !it.isCompleted }
            .mapNotNull { it.dueAtEpochMillis }.groupingBy(::day).eachCount()
        val paymentsByDay = (debts.filterNot { it.isPaid }.mapNotNull { it.dueAtEpochMillis } +
            checks.filterNot { it.isCleared }.mapNotNull { it.dueAtEpochMillis }).groupingBy(::day).eachCount()
        return List(COUNT) { offset ->
            val date = today.plusDays(offset.toLong())
            NotificationDayLoad(date, tasksByDay[date] ?: 0, paymentsByDay[date] ?: 0)
        }
    }

    /** The open tasks of [date], by the clock; a task without an hour comes first. */
    fun tasksOn(tasks: List<Task>, date: LocalDate, zone: ZoneId): List<Task> = tasks
        .filter { task ->
            !task.isArchived && !task.isCompleted &&
                task.dueAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == date } == true
        }
        .sortedWith(compareBy<Task> { if (it.isAllDay) 0 else 1 }.thenBy { it.dueAtEpochMillis }.thenBy { it.id })
}
