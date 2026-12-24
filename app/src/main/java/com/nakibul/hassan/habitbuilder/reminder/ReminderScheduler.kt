package com.nakibul.hassan.habitbuilder.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.getSystemService
import com.nakibul.hassan.habitbuilder.data.AppSettings
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.FollowUp
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.LATE_HOURS
import com.nakibul.hassan.habitbuilder.domain.REPEAT_HOURS
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.domain.finished
import com.nakibul.hassan.habitbuilder.domain.hadReminder
import com.nakibul.hassan.habitbuilder.domain.nextAlarm
import com.nakibul.hassan.habitbuilder.domain.shouldRemind
import com.nakibul.hassan.habitbuilder.domain.skipped
import com.nakibul.hassan.habitbuilder.domain.tapped
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Planned
import com.nakibul.hassan.habitbuilder.domain.neverCame
import com.nakibul.hassan.habitbuilder.domain.goodDays
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps one alarm set, for the next reminder of any habit. [sync] is safe to call at any time: it shows
 * whatever is due, then sets the next alarm.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: HabitRepository,
    private val settings: SettingsRepository,
    private val notifier: Notifier,
    private val time: TimeSource,
) {
    private val alarms = context.getSystemService<AlarmManager>()!!
    private val lock = Mutex()

    /** Updates the alarm whenever habits or settings change. */
    fun start(scope: CoroutineScope) {
        notifier.createChannel()
        scope.launch { combine(repository.habits, settings.settings) { _, _ -> }.conflate().collect { sync() } }
    }

    suspend fun sync() = lock.withLock {
        val now = time.now()
        val config = settings.current()
        val habits = repository.all()
        val pip = if (config.guide) Growth.after(habits.goodDays()) else null
        val mutes = settings.mutes()
        val shown = mutableSetOf<Long>()
        val saved = settings.followUps()
        val followUps = saved.toMutableList()

        val alarm = settings.plannedAlarm()
        val planned = alarm?.at
        if (alarm != null && config.remindersOn && alarm.neverCame(now, boot(), SystemClock.elapsedRealtime(), if (canBeExact()) GRACE_MINUTES else INEXACT_GRACE_MINUTES) &&
            !config.quiet.contains(alarm.at.toLocalTime()) &&
            habits.any { it.hadReminder(alarm.at, alarm.at, mutes[it.habit.id]) && it.shouldRemind(alarm.at.toLocalDate(), config.skipFinished) }
        ) settings.setMissed(alarm.at)
        if (config.remindersOn && planned != null && planned <= now && planned > now.minusHours(LATE_HOURS) &&
            planned.toLocalDate() == now.toLocalDate()
        ) {
            val date = planned.toLocalDate()
            habits.filter { it.hadReminder(planned, now, mutes[it.habit.id]) }.forEach { h ->
                if (config.quiet.contains(planned.toLocalTime())) return@forEach
                if (!h.shouldRemind(date, config.skipFinished)) return@forEach
                notifier.show(h, date, config.snoozeMinutes, pip)
                shown += h.habit.id
                if (h.habit.remindAgain && h.habit.repeatMinutes == 0 && h.logs[date]?.done != true) {
                    followUps.removeAll { it.habitId == h.habit.id && !it.snoozed }
                    followUps += FollowUp(h.habit.id, date, instantIn(AGAIN_MINUTES), snoozed = false)
                }
            }
        }

        // Snoozes and second reminders. The saved list decides; their alarms only wake the app up.
        val instant = now.atZone(ZoneId.systemDefault()).toInstant()
        val (due, waiting) = followUps.filter { f -> habits.any { it.habit.id == f.habitId } }.partition { it.isDue(instant) }
        due.filterNot { it.isStale(instant) }.forEach { f ->
            val h = habits.first { it.habit.id == f.habitId }
            if (config.remindersOn && f.habitId !in shown && h.wantsFollowUp(f, now, config)) {
                notifier.show(h, f.date, config.snoozeMinutes, pip)
                shown += f.habitId
            }
        }
        if (waiting.toSet() != saved.toSet()) settings.setFollowUps(waiting)
        waiting.forEach { f ->
            val action = if (f.snoozed) ReminderReceiver.SNOOZED else ReminderReceiver.AGAIN
            val h = habits.first { it.habit.id == f.habitId }
            setAlarm(f.at.atZone(ZoneId.systemDefault()).toLocalDateTime(), notifier.action(action, h.habit, f.date))
        }

        val next = if (config.remindersOn) habits.mapNotNull { it.nextAlarm(now, mutes[it.habit.id]) }.minOrNull() else null
        settings.setPlannedAlarm(next?.let { Planned(it, boot(), SystemClock.elapsedRealtime() + Duration.between(now, it).toMillis()) })
        if (next == null) alarms.cancel(mainAlarm()) else setAlarm(next, mainAlarm())

        val today = now.toLocalDate()
        notifier.keepOnly(
            habits.filter { h ->
                val log = h.logs[today]
                !h.habit.archived && !h.paused && log?.done != true && log?.skipped != true
            }.map { it.habit.id }.toSet() + shown,
        )
    }

    /** The Done button. Counting habits go up by one. */
    suspend fun done(habitId: Long, date: LocalDate) {
        notifier.cancel(habitId)
        if (date != time.today()) return
        val h = repository.find(habitId) ?: return
        val log = h.logs[date]
        if (log?.done != true) {
            val next = if (h.habit.goalType == GoalType.COUNT) h.habit.tapped(log, date) else h.habit.finished(date)
            repository.setDay(habitId, date, next)
            // One glass of eight is an answer too. Stay quiet until the next reminder time.
            if (next?.done == false) settings.mute(habitId, time.now().plusHours(REPEAT_HOURS), time.now())
        }
        sync()
    }

    suspend fun skip(habitId: Long, date: LocalDate) {
        notifier.cancel(habitId)
        if (date != time.today()) return
        val h = repository.find(habitId) ?: return
        if (h.logs[date]?.done != true) repository.setDay(habitId, date, h.habit.skipped(date))
        sync()
    }

    suspend fun snooze(habitId: Long, date: LocalDate) {
        notifier.cancel(habitId)
        if (date != time.today()) return
        val h = repository.find(habitId) ?: return
        alarms.cancel(notifier.action(ReminderReceiver.AGAIN, h.habit, date))
        val minutes = settings.current().snoozeMinutes.toLong()
        settings.mute(habitId, time.now().plusMinutes(minutes), time.now())
        lock.withLock {
            settings.setFollowUps(
                settings.followUps().filterNot { it.habitId == habitId } + FollowUp(habitId, date, instantIn(minutes), snoozed = true),
            )
        }
        sync()
    }

    /** Never shown once the habit is done. Quiet hours don't stop a snooze, because the user asked for it. */
    private fun HabitHistory.wantsFollowUp(f: FollowUp, now: LocalDateTime, config: AppSettings): Boolean {
        // A habit can only be marked on the day itself.
        if (now.toLocalDate() != f.date) return false
        return (f.snoozed || !config.quiet.contains(now.toLocalTime())) && shouldRemind(f.date, skipFinished = true)
    }

    /** Whole seconds, so an alarm never arrives a moment before the time that was saved. */
    private fun instantIn(minutes: Long): Instant =
        time.now().plusMinutes(minutes).truncatedTo(ChronoUnit.SECONDS).atZone(ZoneId.systemDefault()).toInstant()

    private fun mainAlarm(): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(ReminderReceiver.DUE, null, context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun setAlarm(at: LocalDateTime, intent: PendingIntent) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canBeExact()) try {
            return alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } catch (_: SecurityException) {
            // The user took the permission away a moment ago. Fall back to a normal alarm.
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
    }

    /** Goes up by one each time the phone starts. */
    private fun boot() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private fun canBeExact() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    private companion object {
        const val AGAIN_MINUTES = 30L

        /** How late an alarm may be before it counts as missed. Without permission for exact alarms, Android delays them. */
        const val GRACE_MINUTES = 15L
        const val INEXACT_GRACE_MINUTES = 75L
    }
}
