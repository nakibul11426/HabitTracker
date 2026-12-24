package com.nakibul.hassan.habitbuilder.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.domain.canMark
import com.nakibul.hassan.habitbuilder.domain.finished
import com.nakibul.hassan.habitbuilder.domain.skipped
import com.nakibul.hassan.habitbuilder.ui.component.dateText
import com.nakibul.hassan.habitbuilder.ui.today.Undo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProgressState(val today: LocalDate, val open: LocalDate?, val habits: List<HabitHistory>)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val repository: HabitRepository,
    private val time: TimeSource,
) : ViewModel() {
    val state: StateFlow<ProgressState?> = combine(repository.habits, time.days) { all, day ->
        ProgressState(day.today, day.open, all.filter { !it.habit.archived })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _undo = MutableStateFlow<Undo?>(null)
    val undo: StateFlow<Undo?> = _undo.asStateFlow()

    /** Marks a day done, or clears it. Only today, and yesterday until noon. */
    fun toggle(h: HabitHistory, date: LocalDate) = viewModelScope.launch {
        val day = time.day()
        if (!h.canMark(date, day.today, day.open)) return@launch
        val old = h.logs[date]
        val next = if (old?.done == true) null else h.habit.finished(date)
        repository.setDay(h.habit.id, date, next)
        _undo.value = Undo("${dateText(date)} ${if (next == null) "not done" else "done"}") {
            repository.setDay(h.habit.id, date, old)
        }
    }

    fun skipToday(h: HabitHistory) = viewModelScope.launch {
        val today = time.today()
        val old = h.logs[today]
        repository.setDay(h.habit.id, today, h.habit.skipped(today))
        _undo.value = Undo("${h.habit.name} skipped today") { repository.setDay(h.habit.id, today, old) }
    }

    fun pause(id: Long) = viewModelScope.launch { repository.pause(id, time.today()) }

    fun resume(id: Long) = viewModelScope.launch { repository.resume(id, time.today()) }

    fun archive(h: HabitHistory) = viewModelScope.launch {
        repository.setArchived(h.habit.id, true)
        _undo.value = Undo("${h.habit.name} archived") { repository.setArchived(h.habit.id, false) }
    }

    fun delete(id: Long) = viewModelScope.launch {
        _undo.value = null
        repository.delete(id)
    }

    fun undo() {
        val undo = _undo.value ?: return
        _undo.value = null
        viewModelScope.launch { undo.action() }
    }

    fun dismissUndo() { _undo.value = null }
}
