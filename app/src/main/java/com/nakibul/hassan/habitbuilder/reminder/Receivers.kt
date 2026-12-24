package com.nakibul.hassan.habitbuilder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nakibul.hassan.habitbuilder.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Keeps the app awake until [work] is finished. */
private fun BroadcastReceiver.runAsync(scope: CoroutineScope, work: suspend () -> Unit) {
    val pending = goAsync()
    scope.launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}

/** Alarms and notification buttons. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == DUE || action == SNOOZED || action == AGAIN) return runAsync(scope) { scheduler.sync() }
        val id = intent.data?.host?.toLongOrNull() ?: return
        val date = intent.data?.lastPathSegment?.let(LocalDate::parse) ?: return
        runAsync(scope) {
            when (action) {
                DONE -> scheduler.done(id, date)
                SKIP -> scheduler.skip(id, date)
                SNOOZE -> scheduler.snooze(id, date)
            }
        }
    }

    companion object {
        const val DUE = "habit.DUE"
        const val DONE = "habit.DONE"
        const val SKIP = "habit.SKIP"
        const val SNOOZE = "habit.SNOOZE"
        const val SNOOZED = "habit.SNOOZED"
        const val AGAIN = "habit.AGAIN"
    }
}

/** Android forgets alarms after a restart, and they go wrong when the clock changes. Also a new day for the widget. */
@AndroidEntryPoint
class SystemChangeReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var widgets: WidgetUpdater
    @Inject lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) {
        scheduler.sync()
        widgets.refresh()
    }
}
