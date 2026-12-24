package com.nakibul.hassan.habitbuilder.ui.welcome

import androidx.lifecycle.ViewModel
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.ui.habitform.Preset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource,
    private val scope: CoroutineScope,
) : ViewModel() {
    private var finished = false

    /** Saves in the app's own scope, because this screen is already closing. */
    fun finish(first: Preset?) {
        if (finished) return
        finished = true
        scope.launch {
            val today = time.today()
            if (first != null) repository.save(first.toHabit(today), today)
            settings.finishWelcome()
        }
    }
}
