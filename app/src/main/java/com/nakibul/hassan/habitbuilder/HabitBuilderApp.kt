package com.nakibul.hassan.habitbuilder

import android.app.Application
import com.nakibul.hassan.habitbuilder.reminder.ReminderScheduler
import com.nakibul.hassan.habitbuilder.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import javax.inject.Inject

@HiltAndroidApp
class HabitBuilderApp : Application() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var widgets: WidgetUpdater
    @Inject lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        scheduler.start(scope)
        widgets.start(scope)
    }
}
