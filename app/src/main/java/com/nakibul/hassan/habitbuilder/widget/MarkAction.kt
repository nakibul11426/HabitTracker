package com.nakibul.hassan.habitbuilder.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.nakibul.hassan.habitbuilder.domain.canMark
import com.nakibul.hassan.habitbuilder.domain.tapped

/** The button of a habit in the widget. A second tap takes the mark away again, as in the app. */
class MarkAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = widgetEntryPoint(context)
        val today = app.time().today()
        // A widget drawn before midnight must not mark the new day. It only gets redrawn.
        if (parameters[Date] == today.toString()) {
            val h = parameters[HabitId]?.let { app.repository().find(it) }
            if (h != null && h.canMark(today, today, null)) app.repository().setDay(h.habit.id, today, h.habit.tapped(h.logs[today], today))
        }
        HabitWidget().updateAll(context)
    }

    companion object {
        val HabitId = ActionParameters.Key<Long>("habit")
        val Date = ActionParameters.Key<String>("date")
    }
}
