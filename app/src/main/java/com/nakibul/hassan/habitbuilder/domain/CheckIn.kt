package com.nakibul.hassan.habitbuilder.domain

import java.time.LocalDate
import java.time.LocalDateTime

/** Until this hour, yesterday can still be marked. For habits that were done but not ticked before midnight. */
const val GRACE_HOUR = 12

fun openYesterday(now: LocalDateTime): LocalDate? = now.toLocalDate().minusDays(1).takeIf { now.hour < GRACE_HOUR }

/** Only today can be marked, and yesterday while it is still [open]. Older days are history. */
fun HabitHistory.canMark(date: LocalDate, today: LocalDate, open: LocalDate?) =
    (date == today || (date == open && date >= habit.createdOn)) && (dueOn(date) || date in logs)

/** The log after one tap on the check-in button. A null result means the log goes away. */
fun Habit.tapped(old: HabitLog?, date: LocalDate): HabitLog? {
    val value = if (old == null || old.skipped) 0 else old.value
    val next = when {
        goalType == GoalType.COUNT && value >= target -> target - 1
        goalType == GoalType.COUNT -> value + 1
        old?.done == true && !old.skipped -> 0
        else -> target
    }
    return if (next <= 0) null else HabitLog(id, date, next, target)
}

fun Habit.finished(date: LocalDate) = HabitLog(id, date, target, target)

fun Habit.skipped(date: LocalDate) = HabitLog(id, date, 0, target, skipped = true)
