package com.nakibul.hassan.habitbuilder.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

enum class GoalType { CHECK, COUNT, TIME }

val EveryDay: Set<DayOfWeek> = DayOfWeek.entries.toSet()

data class Reminder(val id: Long = 0, val time: LocalTime)

data class Habit(
    val id: Long = 0,
    val name: String,
    val icon: String = "book",
    val goalType: GoalType = GoalType.CHECK,
    val goalTarget: Int = 1,
    val goalUnit: String = "",
    val days: Set<DayOfWeek> = EveryDay,
    val reason: String = "",
    val remindersOn: Boolean = false,
    val reminders: List<Reminder> = emptyList(),
    val reminderMessage: String = "",
    val remindAgain: Boolean = false,
    /** Important habits: minutes between reminders until the habit is done. 0 means not important. */
    val repeatMinutes: Int = 0,
    val archived: Boolean = false,
    val createdOn: LocalDate,
) {
    /** Never below 1, so a habit can always be finished. */
    val target: Int get() = if (goalType == GoalType.CHECK) 1 else goalTarget.coerceAtLeast(1)
}

/**
 * One day of one habit. [target] is the goal on that day, so changing the goal later does not
 * rewrite history.
 */
data class HabitLog(
    val habitId: Long,
    val date: LocalDate,
    val value: Int,
    val target: Int,
    val skipped: Boolean = false,
) {
    val done: Boolean get() = value >= target
}

/** A break. [end] is the last paused day, or null while the habit is still paused. */
data class HabitPause(val habitId: Long, val start: LocalDate, val end: LocalDate?) {
    fun covers(date: LocalDate) = date >= start && (end == null || date <= end)
}

data class HabitHistory(
    val habit: Habit,
    val logs: Map<LocalDate, HabitLog> = emptyMap(),
    val pauses: List<HabitPause> = emptyList(),
) {
    val paused: Boolean get() = pauses.any { it.end == null }

    fun pausedOn(date: LocalDate) = pauses.any { it.covers(date) }

    /** True when the user is expected to do this habit on [date]. */
    fun dueOn(date: LocalDate) = !habit.archived && date.dayOfWeek in habit.days && !pausedOn(date)

    /** True when [date] shows this habit: it was due then, or done anyway. */
    fun isListed(date: LocalDate) = !habit.archived && (logs[date]?.done == true || (date >= habit.createdOn && dueOn(date)))
}

/** True when something was listed on [date] and all of it is done. */
fun List<HabitHistory>.allDoneOn(date: LocalDate): Boolean =
    filter { it.isListed(date) }.let { listed -> listed.isNotEmpty() && listed.all { it.logs[date]?.done == true } }
