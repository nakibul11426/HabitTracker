package com.nakibul.hassan.habitbuilder.domain

import java.time.LocalDate
import java.time.YearMonth

enum class DayState {
    DONE,

    /** Was due and not done. The only state that ends a streak. */
    MISSED,
    SKIPPED,

    /** Not scheduled, paused, or before the habit existed. */
    OFF,

    /** Due today, still time to do it. */
    PENDING,
    FUTURE,
}

data class Streak(val current: Int, val best: Int)

data class MonthSummary(val done: Int, val due: Int) {
    val percent: Int get() = if (due == 0) 0 else Math.round(done * 100f / due)
}

fun HabitHistory.stateOn(date: LocalDate, today: LocalDate): DayState {
    val log = logs[date]
    return when {
        date > today -> DayState.FUTURE
        log?.done == true -> DayState.DONE
        log?.skipped == true -> DayState.SKIPPED
        date < habit.createdOn || pausedOn(date) || date.dayOfWeek !in habit.days -> DayState.OFF
        date == today -> DayState.PENDING
        else -> DayState.MISSED
    }
}

private fun HabitHistory.firstDay(): LocalDate =
    logs.values.filter { it.done }.minOfOrNull { it.date }?.let { minOf(it, habit.createdOn) } ?: habit.createdOn

/** A missed day ends the streak, except [open]: yesterday, while it can still be marked. */
fun HabitHistory.streak(today: LocalDate, open: LocalDate? = null): Streak {
    var run = 0
    var best = 0
    var date = firstDay()
    while (date <= today) {
        when (stateOn(date, today)) {
            DayState.DONE -> { run++; best = maxOf(best, run) }
            DayState.MISSED -> if (date != open) run = 0
            else -> Unit
        }
        date = date.plusDays(1)
    }
    return Streak(run, best)
}

/** Days done against days that counted so far. Today counts only once it is done. */
fun HabitHistory.month(month: YearMonth, today: LocalDate): MonthSummary {
    val states = (1..month.lengthOfMonth()).map { stateOn(month.atDay(it), today) }
    val done = states.count { it == DayState.DONE }
    return MonthSummary(done, done + states.count { it == DayState.MISSED })
}
