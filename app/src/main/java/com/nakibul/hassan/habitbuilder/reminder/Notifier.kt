package com.nakibul.hassan.habitbuilder.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nakibul.hassan.habitbuilder.MainActivity
import com.nakibul.hassan.habitbuilder.R
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.domain.streak
import com.nakibul.hassan.habitbuilder.ui.component.minutesText
import com.nakibul.hassan.habitbuilder.ui.component.pipBitmap
import com.nakibul.hassan.habitbuilder.ui.component.progressText
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

const val REMINDER_CHANNEL = "reminders"

fun defaultMessage(name: String) = if (name.isBlank()) "It’s time for your habit" else "It’s time: ${name.trim()}"

private fun body(h: HabitHistory, date: LocalDate, guide: Boolean): String {
    val streak = h.streak(date).current
    val log = h.logs[date]
    return when {
        h.habit.goalType == GoalType.COUNT && log != null && log.value > 0 -> "${progressText(h.habit, log)} so far."
        guide && h.habit.repeatMinutes > 0 -> "I’ll wait here until it’s done."
        streak > 1 -> "Keep your $streak-day streak going."
        h.habit.reason.isNotBlank() -> h.habit.reason
        else -> "A small step today is enough."
    }
}

@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannel(REMINDER_CHANNEL, "Habit reminders", NotificationManager.IMPORTANCE_HIGH),
        )
    }

    /** [pip] is how far the guide has grown, or null when it is hidden. */
    @SuppressLint("MissingPermission") // Checked by areNotificationsEnabled.
    fun show(h: HabitHistory, date: LocalDate, snoozeMinutes: Int, pip: Growth?) {
        if (!manager.areNotificationsEnabled()) return
        val habit = h.habit
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val finish = if (habit.goalType == GoalType.COUNT) "Add 1" else "Done"
        manager.notify(
            habit.id.toInt(),
            NotificationCompat.Builder(context, REMINDER_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.brand_orange))
                .setContentTitle(habit.reminderMessage.ifBlank { defaultMessage(habit.name) })
                .setContentText(body(h, date, pip != null))
                .setLargeIcon(pip?.let { pipBitmap(Mood.HELLO, it) })
                .setSubText(if (habit.repeatMinutes > 0) "Important" else null)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                // The day is over at midnight, and so is its reminder.
                .setTimeoutAfter((date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(1_000))
                .addAction(0, finish, action(ReminderReceiver.DONE, habit, date))
                .addAction(0, "Snooze ${minutesText(snoozeMinutes)}", action(ReminderReceiver.SNOOZE, habit, date))
                .addAction(0, "Skip", action(ReminderReceiver.SKIP, habit, date))
                .build(),
        )
    }

    fun cancel(habitId: Long) = manager.cancel(habitId.toInt())

    /** Removes reminders for habits that no longer need one. */
    fun keepOnly(habitIds: Set<Long>) {
        manager.activeNotifications.filter { it.id.toLong() !in habitIds && it.notification.channelId == REMINDER_CHANNEL }
            .forEach { manager.cancel(it.id) }
    }

    fun action(name: String, habit: Habit, date: LocalDate): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        // The address makes each habit's buttons separate from the others.
        Intent(name, Uri.parse("habit://${habit.id}/$date"), context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
