package com.nakibul.hassan.habitbuilder.ui.component

import android.content.Context
import android.text.format.DateFormat
import com.nakibul.hassan.habitbuilder.domain.EveryDay
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val WeekOrder = listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)

fun DayOfWeek.short(): String = getDisplayName(TextStyle.SHORT, Locale.getDefault())
fun DayOfWeek.letter(): String = getDisplayName(TextStyle.NARROW, Locale.getDefault())
fun DayOfWeek.full(): String = getDisplayName(TextStyle.FULL, Locale.getDefault())

fun daysText(days: Set<DayOfWeek>): String = when {
    days == EveryDay -> "Every day"
    days == EveryDay - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY -> "Weekdays"
    days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekends"
    days.isEmpty() -> "Choose a day"
    else -> WeekOrder.filter { it in days }.joinToString(", ") { it.short() }
}

fun minutesText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return listOfNotNull(if (hours > 0) "$hours hr" else null, if (rest > 0 || hours == 0) "$rest min" else null).joinToString(" ")
}

private fun String.withSpace() = if (isBlank()) "" else " $this"

fun goalText(habit: Habit): String = when (habit.goalType) {
    GoalType.CHECK -> "Once a day"
    GoalType.COUNT -> "${habit.target}${habit.goalUnit.ifBlank { "times" }.withSpace()}"
    GoalType.TIME -> minutesText(habit.target)
}

fun progressText(habit: Habit, log: HabitLog?): String = when {
    log?.skipped == true -> "Skipped"
    habit.goalType == GoalType.COUNT -> "${log?.value ?: 0} of ${log?.target ?: habit.target}${habit.goalUnit.withSpace()}"
    else -> goalText(habit)
}

fun daysCount(n: Int) = if (n == 1) "1 day" else "$n days"

fun dateText(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))

/** Follows the phone's 12 or 24 hour setting. */
fun timeText(context: Context, time: LocalTime): String =
    time.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"))
