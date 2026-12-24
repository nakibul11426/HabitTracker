package com.nakibul.hassan.habitbuilder.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The next moment after [now] when a reminder at [time] is due, or null if there is none. */
fun HabitHistory.nextReminder(time: LocalTime, now: LocalDateTime): LocalDateTime? {
    if (habit.archived || !habit.remindersOn || paused) return null
    return (0L..7L).asSequence()
        .map { now.toLocalDate().plusDays(it) }
        .filter { dueOn(it) }
        .map { it.atTime(time) }
        .firstOrNull { it > now }
}

data class QuietHours(val on: Boolean, val start: LocalTime, val end: LocalTime) {
    /** Start is included and end is not. Handles hours that pass midnight. */
    fun contains(time: LocalTime): Boolean = when {
        !on || start == end -> false
        start < end -> time >= start && time < end
        else -> time >= start || time < end
    }
}

/** Whether a reminder that fires on [date] should be shown. */
fun HabitHistory.shouldRemind(date: LocalDate, skipFinished: Boolean): Boolean {
    val log = logs[date]
    return dueOn(date) && habit.remindersOn && log?.skipped != true && !(skipFinished && log?.done == true)
}

/** How long an important habit keeps reminding after each reminder time. */
const val REPEAT_HOURS = 2L

/**
 * The next extra reminder today for an important habit that isn't done yet. Nothing comes before
 * [mutedUntil], which is set by Snooze.
 */
fun HabitHistory.nextRepeat(now: LocalDateTime, mutedUntil: LocalDateTime? = null): LocalDateTime? {
    val today = now.toLocalDate()
    val log = logs[today]
    if (habit.repeatMinutes <= 0 || !habit.remindersOn || !dueOn(today) || log?.done == true || log?.skipped == true) return null
    val after = if (mutedUntil != null && mutedUntil > now) mutedUntil else now
    val starts = habit.reminders.map { today.atTime(it.time) }.sorted()
    return starts.mapIndexedNotNull { i, start ->
        // A later reminder time takes over from an earlier one.
        val end = listOfNotNull(start.plusHours(REPEAT_HOURS), starts.getOrNull(i + 1)?.minusNanos(1)).min()
        generateSequence(start.plusMinutes(habit.repeatMinutes.toLong())) { it.plusMinutes(habit.repeatMinutes.toLong()) }
            .takeWhile { it <= end && it.toLocalDate() == today }
            .firstOrNull { it > after }
    }.minOrNull()
}

/** The next moment this habit should remind, counting repeats. */
fun HabitHistory.nextAlarm(now: LocalDateTime, mutedUntil: LocalDateTime? = null): LocalDateTime? =
    (habit.reminders.map { nextReminder(it.time, now) } + nextRepeat(now, mutedUntil)).filterNotNull().minOrNull()

/** True when a reminder of this habit was due from [from] to [to], both included. */
fun HabitHistory.hadReminder(from: LocalDateTime, to: LocalDateTime, mutedUntil: LocalDateTime? = null): Boolean =
    nextAlarm(from.minusNanos(1), mutedUntil)?.let { it <= to } == true
