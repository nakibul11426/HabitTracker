package com.nakibul.hassan.habitbuilder.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.Celebration
import com.nakibul.hassan.habitbuilder.domain.DayState
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import com.nakibul.hassan.habitbuilder.domain.Say
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.domain.canMark
import com.nakibul.hassan.habitbuilder.domain.celebration
import com.nakibul.hassan.habitbuilder.domain.goodDays
import com.nakibul.hassan.habitbuilder.domain.guideSay
import com.nakibul.hassan.habitbuilder.domain.stateOn
import com.nakibul.hassan.habitbuilder.domain.streak
import com.nakibul.hassan.habitbuilder.domain.tapped
import com.nakibul.hassan.habitbuilder.ui.component.progressText
import com.nakibul.hassan.habitbuilder.ui.habitform.Preset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** [week] holds Sunday to Saturday. [reminders] is empty while reminders are off. */
data class HabitRow(
    val habit: Habit, val log: HabitLog?, val streak: Int, val week: List<DayState>, val reminders: List<LocalTime>,
)

data class WeekDay(val date: LocalDate, val allDone: Boolean)

data class TodayState(
    val today: LocalDate,
    val selected: LocalDate,
    val week: List<WeekDay>,
    val rows: List<HabitRow>,
    val noHabits: Boolean,
    val pausedCount: Int,
    val beforeHabits: Boolean,
    /** Yesterday while it can still be marked, and how many habits are waiting there. */
    val open: LocalDate?,
    val forgotten: Int,
    /** What Pip says today. Null when Pip is hidden or another day is open. */
    val say: Say?,
    val guide: Boolean,
    val growth: Growth,
    /** A reminder that never came, until the user closes the warning. */
    val missed: LocalDateTime?,
) {
    val canMark get() = selected == today || selected == open
}

/** A message about the last change, with what is needed to undo it. */
data class Undo(val message: String, val action: suspend () -> Unit)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource,
) : ViewModel() {
    /** Null means "today", so the screen moves on by itself at midnight. */
    private val picked = MutableStateFlow<LocalDate?>(null)
    private val _undo = MutableStateFlow<Undo?>(null)
    val undo: StateFlow<Undo?> = _undo.asStateFlow()
    private val _party = MutableStateFlow<Celebration?>(null)
    val party: StateFlow<Celebration?> = _party.asStateFlow()

    val state: StateFlow<TodayState?> = combine(repository.habits, time.days, picked, settings.settings, settings.missed) { all, day, pick, config, missed ->
        val today = day.today
        val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val week = (0L..6L).map { sunday.plusDays(it) }
        // On Sunday the strip starts a day early while Saturday can still be marked.
        val strip = if (day.open == null || day.open in week) week else week.map { it.minusDays(1) }
        val selected = pick?.takeIf { it in strip && it < today } ?: today
        TodayState(
            today = today,
            selected = selected,
            week = strip.map { date ->
                val due = all.filter { it.isListed(date) }
                WeekDay(date, date <= today && due.isNotEmpty() && due.all { it.logs[date]?.done == true })
            },
            rows = all.filter { it.isListed(selected) }.map { h ->
                HabitRow(
                    h.habit, h.logs[selected], h.streak(today, day.open).current, week.map { h.stateOn(it, today) },
                    if (config.remindersOn && h.habit.remindersOn) h.habit.reminders.map { it.time }.sorted() else emptyList(),
                )
            },
            noHabits = all.none { !it.habit.archived },
            pausedCount = all.count { !it.habit.archived && it.paused },
            open = day.open,
            forgotten = day.open?.let { d -> all.count { it.canMark(d, today, d) && it.stateOn(d, today) == DayState.MISSED } } ?: 0,
            say = if (config.guide && selected == today) guideSay(all.filter { it.isListed(today) }, today, time.now().hour) else null,
            guide = config.guide,
            growth = Growth.after(all.goodDays()),
            missed = missed?.takeIf { selected == today },
            beforeHabits = all.filter { !it.habit.archived }.all { it.habit.createdOn > selected },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun HabitHistory.isListed(day: LocalDate) =
        !habit.archived && (logs[day]?.done == true || (day >= habit.createdOn && dueOn(day)))

    fun select(date: LocalDate) { picked.value = date }

    fun tap(row: HabitRow, date: LocalDate) = viewModelScope.launch {
        val day = time.day()
        if (date != day.today && date != day.open) return@launch
        val next = row.habit.tapped(row.log, date)
        repository.setDay(row.habit.id, date, next)
        val message = when {
            next == null -> "${row.habit.name} not done"
            next.done -> "${row.habit.name} done"
            else -> "${row.habit.name}: ${progressText(row.habit, next)}"
        }
        _undo.value = Undo(message) { repository.setDay(row.habit.id, date, row.log) }
        if (date == day.today && next?.done == true && settings.current().guide) {
            val party = celebration(repository.all(), day.today, day.open)
            if (party != null && settings.claimParty(day.today)) _party.value = party
        }
    }

    fun add(preset: Preset) = viewModelScope.launch {
        val today = time.today()
        val id = repository.save(preset.toHabit(today), today)
        _undo.value = Undo("${preset.name} added") { repository.delete(id) }
    }

    fun closeMissed() = viewModelScope.launch { settings.setMissed(null) }

    fun closeParty() { _party.value = null }

    fun hideGuide() = viewModelScope.launch {
        settings.update { copy(guide = false) }
        _undo.value = Undo("Pip is hidden. Settings brings it back") { settings.update { copy(guide = true) } }
    }

    fun undo() {
        val undo = _undo.value ?: return
        _undo.value = null
        viewModelScope.launch { undo.action() }
    }

    fun dismissUndo() { _undo.value = null }
}
