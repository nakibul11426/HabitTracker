package com.nakibul.hassan.habitbuilder.ui.habitform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import com.nakibul.hassan.habitbuilder.domain.Reminder
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.ui.component.Work
import com.nakibul.hassan.habitbuilder.ui.navigation.FormRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** What the user has typed so far. Kept as text while the app is in the background. */
@Serializable
data class Draft(
    val name: String = "",
    val icon: String = "star",
    val iconChosen: Boolean = false,
    val goalType: GoalType = GoalType.CHECK,
    val count: Int = 8,
    val minutes: Int = 20,
    val unit: String = "",
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val reason: String = "",
    val remindersOn: Boolean = false,
    /** Minutes after midnight. */
    val times: List<Int> = emptyList(),
    val message: String = "",
    val remindAgain: Boolean = false,
    val repeatMinutes: Int = 0,
) {
    val valid: Boolean get() = name.isNotBlank() && days.isNotEmpty()
}

const val MAX_NAME = 40

@HiltViewModel
class HabitFormViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val repository: HabitRepository,
    private val time: TimeSource,
    settings: SettingsRepository,
) : ViewModel() {
    private val route = saved.toRoute<FormRoute>()
    private val habitId = route.id
    val startAtReminder = route.reminder
    val isNew = habitId == 0L

    val quiet: StateFlow<QuietHours?> =
        settings.settings.map { it.quiet }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var original: Habit? = null
    private var start = Draft()
    private val _work = MutableStateFlow(Work.IDLE)

    /** DONE once the habit is saved. The screen then closes. */
    val work: StateFlow<Work> = _work.asStateFlow()

    private val _draft = MutableStateFlow<Draft?>(null)
    val draft: StateFlow<Draft?> = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            original = if (isNew) null else repository.find(habitId)?.habit
            original?.let { start = it.toDraft() }
            if (isNew && route.preset.isNotBlank()) {
                val preset = presetNamed(route.preset)
                // A name that isn't in the list was typed in the search.
                start = if (preset != null) start.with(preset)
                else route.preset.take(MAX_NAME).let { start.copy(name = it, icon = guessIcon(it) ?: "star") }
            }
            _draft.value = saved.get<String>(KEY)?.let { Json.decodeFromString<Draft>(it) } ?: start
        }
    }

    val changed: Boolean get() = _draft.value != null && _draft.value != start

    fun edit(change: Draft.() -> Draft) {
        val next = _draft.value?.change() ?: return
        _draft.value = next
        saved[KEY] = Json.encodeToString(next)
    }

    /** Follows the typed name with a fitting icon, until the user picks one. */
    fun rename(name: String) = edit {
        copy(name = name.take(MAX_NAME), icon = if (iconChosen) icon else guessIcon(name) ?: "star")
    }

    fun save() {
        val draft = _draft.value ?: return
        if (!draft.valid || _work.value != Work.IDLE) return
        _work.value = Work.BUSY
        viewModelScope.launch {
            val today = time.today()
            repository.save(draft.toHabit(original ?: Habit(name = "", createdOn = today)), today)
            _work.value = Work.DONE
        }
    }

    private companion object { const val KEY = "draft" }
}

fun Draft.with(preset: Preset) = copy(
    name = preset.name, icon = preset.icon, iconChosen = true, goalType = preset.goalType, unit = preset.unit, days = preset.days,
    count = if (preset.goalType == GoalType.COUNT) preset.target else count,
    minutes = if (preset.goalType == GoalType.TIME) preset.target else minutes,
)

fun Habit.toDraft() = Draft(
    name = name, icon = icon, iconChosen = true, goalType = goalType,
    count = if (goalType == GoalType.COUNT) target else 8,
    minutes = if (goalType == GoalType.TIME) target else 20,
    unit = goalUnit, days = days, reason = reason, remindersOn = remindersOn,
    times = reminders.map { it.time.hour * 60 + it.time.minute }.sorted(),
    message = reminderMessage, remindAgain = remindAgain, repeatMinutes = repeatMinutes,
)

fun Draft.toHabit(base: Habit) = base.copy(
    name = name.trim(), icon = icon, goalType = goalType,
    goalTarget = when (goalType) {
        GoalType.CHECK -> 1
        GoalType.COUNT -> count
        GoalType.TIME -> minutes
    },
    goalUnit = if (goalType == GoalType.COUNT) unit.trim() else "",
    days = days, reason = reason.trim(), remindersOn = remindersOn && times.isNotEmpty(),
    reminders = times.sorted().map { Reminder(time = LocalTime.of(it / 60, it % 60)) },
    reminderMessage = message.trim(), remindAgain = remindAgain, repeatMinutes = repeatMinutes,
)

/** Small steps for short times, bigger ones after an hour. */
fun stepMinutes(now: Int, up: Boolean): Int {
    val step = if (now > 60 || (now == 60 && up)) 15 else 5
    val next = if (up) (now / step + 1) * step else ((now - 1) / step) * step
    return next.coerceIn(1, 600)
}
