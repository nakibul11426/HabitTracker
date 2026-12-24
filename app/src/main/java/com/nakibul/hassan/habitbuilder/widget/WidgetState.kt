package com.nakibul.hassan.habitbuilder.widget

import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import com.nakibul.hassan.habitbuilder.domain.allDoneOn
import com.nakibul.hassan.habitbuilder.domain.goodDays
import com.nakibul.hassan.habitbuilder.domain.streak
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WidgetRow(val habit: Habit, val log: HabitLog?, val streak: Int) {
    val done get() = log?.done == true
}

data class WidgetDay(val date: LocalDate, val allDone: Boolean)

/** Everything the widget draws. [week] holds Sunday to Saturday. */
data class WidgetState(
    val today: LocalDate,
    val rows: List<WidgetRow>,
    val week: List<WidgetDay>,
    val noHabits: Boolean,
    val theme: ThemeChoice,
    val guide: Boolean,
    val growth: Growth,
) {
    val done get() = rows.count { it.done }
    val part get() = if (rows.isEmpty()) 0f else done.toFloat() / rows.size

    /** The habit to do next. A skipped habit isn't waiting. */
    val next get() = rows.firstOrNull { !it.done && it.log?.skipped != true }

    /** What to say when no habit is waiting. */
    val rest get() = when {
        noHabits -> "Add your first habit"
        rows.isEmpty() -> "Nothing due today"
        done == rows.size -> "All done today"
        else -> "That’s all for today"
    }
}

fun widgetState(all: List<HabitHistory>, today: LocalDate, open: LocalDate?, theme: ThemeChoice, guide: Boolean): WidgetState {
    val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    return WidgetState(
        today = today,
        rows = all.filter { it.isListed(today) }.map { WidgetRow(it.habit, it.logs[today], it.streak(today, open).current) },
        week = (0L..6L).map { sunday.plusDays(it) }.map { WidgetDay(it, it <= today && all.allDoneOn(it)) },
        noHabits = all.none { !it.habit.archived },
        theme = theme,
        guide = guide,
        growth = Growth.after(all.goodDays()),
    )
}
