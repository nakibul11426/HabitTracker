package com.nakibul.hassan.habitbuilder.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.GRACE_HOUR
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.reminder.SystemChangeReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Redraws the home screen widget when habits or settings change, and when a new day starts. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource,
) {
    fun start(scope: CoroutineScope) {
        scope.launch { combine(repository.habits, settings.settings) { _, _ -> }.conflate().collect { refresh() } }
    }

    suspend fun refresh() {
        if (GlanceAppWidgetManager(context).getGlanceIds(HabitWidget::class.java).isEmpty()) return
        HabitWidget().updateAll(context)
        scheduleNext()
    }

    /** At midnight the day changes, and at noon yesterday closes. This never wakes a sleeping phone. */
    fun scheduleNext() {
        val now = time.now()
        val next = if (now.hour < GRACE_HOUR) now.toLocalDate().atTime(GRACE_HOUR, 0) else now.toLocalDate().plusDays(1).atStartOfDay()
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(NEW_DAY, null, context, SystemChangeReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.getSystemService<AlarmManager>()!!
            .set(AlarmManager.RTC, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), intent)
    }

    private companion object {
        const val NEW_DAY = "habit.NEW_DAY"
    }
}
