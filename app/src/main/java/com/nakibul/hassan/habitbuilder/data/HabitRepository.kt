package com.nakibul.hassan.habitbuilder.data

import androidx.room.withTransaction
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(private val db: HabitDatabase) {
    private val dao = db.habitDao()

    val habits: Flow<List<HabitHistory>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun all(): List<HabitHistory> = dao.all().map { it.toDomain() }

    suspend fun find(id: Long): HabitHistory? = dao.byId(id)?.toDomain()

    suspend fun findByReminder(reminderId: Long): HabitHistory? = dao.habitOfReminder(reminderId)?.let { find(it) }

    /** Adds or updates a habit with its reminders. Returns its id. */
    suspend fun save(habit: Habit, today: LocalDate): Long = db.withTransaction {
        val id = if (habit.id == 0L) dao.insert(habit.toEntity()) else {
            dao.update(habit.toEntity())
            dao.setLogTarget(habit.id, today, habit.target)
            habit.id
        }
        dao.deleteReminders(id)
        dao.insertReminders(habit.reminders.map { it.time }.distinct().map { ReminderEntity(habitId = id, time = it) })
        id
    }

    /** Stores [log], or removes the day when it is null. */
    suspend fun setDay(habitId: Long, date: LocalDate, log: HabitLog?) {
        if (log == null) dao.deleteLog(habitId, date) else dao.putLog(log.toEntity())
    }

    suspend fun setRemindersOn(id: Long, on: Boolean) = dao.setRemindersOn(id, on)

    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)

    suspend fun pause(id: Long, today: LocalDate) = db.withTransaction {
        if (find(id)?.paused == false) dao.insertPauses(listOf(PauseEntity(habitId = id, startDate = today, endDate = null)))
    }

    /** The habit is due again from [today]. */
    suspend fun resume(id: Long, today: LocalDate) = db.withTransaction {
        val yesterday = today.minusDays(1)
        dao.dropUnusedPause(id, yesterday)
        dao.endPause(id, yesterday)
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun records(): List<HabitRecord> = dao.all()

    /** Replaces everything. If anything fails, the old data stays. */
    suspend fun replaceAll(records: List<HabitRecord>) = db.withTransaction {
        dao.deleteAll()
        records.forEach { r ->
            dao.insert(r.habit)
            dao.insertLogs(r.logs)
            dao.insertReminders(r.reminders)
            dao.insertPauses(r.pauses)
        }
    }
}
