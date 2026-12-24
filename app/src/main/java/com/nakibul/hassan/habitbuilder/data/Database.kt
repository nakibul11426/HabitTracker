package com.nakibul.hassan.habitbuilder.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import com.nakibul.hassan.habitbuilder.domain.HabitPause
import com.nakibul.hassan.habitbuilder.domain.Reminder
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val goalType: GoalType,
    val goalTarget: Int,
    val goalUnit: String,
    val days: Set<DayOfWeek>,
    val reason: String,
    val remindersOn: Boolean,
    val reminderMessage: String,
    val remindAgain: Boolean,
    @ColumnInfo(defaultValue = "0") val repeatMinutes: Int = 0,
    val archived: Boolean,
    val createdOn: LocalDate,
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
)
data class LogEntity(val habitId: Long, val date: LocalDate, val value: Int, val target: Int, val skipped: Boolean)

@Entity(
    tableName = "reminders",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
data class ReminderEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val habitId: Long, val time: LocalTime)

@Entity(
    tableName = "habit_pauses",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
data class PauseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, val habitId: Long, val startDate: LocalDate, val endDate: LocalDate?,
)

data class HabitRecord(
    @Embedded val habit: HabitEntity,
    @Relation(parentColumn = "id", entityColumn = "habitId") val logs: List<LogEntity>,
    @Relation(parentColumn = "id", entityColumn = "habitId") val reminders: List<ReminderEntity>,
    @Relation(parentColumn = "id", entityColumn = "habitId") val pauses: List<PauseEntity>,
)

class Converters {
    @TypeConverter fun dateToText(d: LocalDate?): String? = d?.toString()
    @TypeConverter fun textToDate(s: String?): LocalDate? = s?.let(LocalDate::parse)
    @TypeConverter fun timeToText(t: LocalTime): String = t.toString()
    @TypeConverter fun textToTime(s: String): LocalTime = LocalTime.parse(s)

    /** Weekdays as numbers, Monday = 1, for example "1,3,5". */
    @TypeConverter fun daysToText(d: Set<DayOfWeek>): String = d.map { it.value }.sorted().joinToString(",")
    @TypeConverter fun textToDays(s: String): Set<DayOfWeek> =
        s.split(",").filter { it.isNotBlank() }.map { DayOfWeek.of(it.toInt()) }.toSet()
}

@Dao
interface HabitDao {
    @Transaction @Query("SELECT * FROM habits ORDER BY id")
    fun observeAll(): Flow<List<HabitRecord>>

    @Transaction @Query("SELECT * FROM habits ORDER BY id")
    suspend fun all(): List<HabitRecord>

    @Transaction @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun byId(id: Long): HabitRecord?

    @Query("SELECT habitId FROM reminders WHERE id = :reminderId")
    suspend fun habitOfReminder(reminderId: Long): Long?

    @Insert suspend fun insert(habit: HabitEntity): Long
    @Update suspend fun update(habit: HabitEntity)
    @Query("DELETE FROM habits WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM habits") suspend fun deleteAll()
    @Query("UPDATE habits SET archived = :archived WHERE id = :id") suspend fun setArchived(id: Long, archived: Boolean)
    @Query("UPDATE habits SET remindersOn = :on WHERE id = :id") suspend fun setRemindersOn(id: Long, on: Boolean)

    @Upsert suspend fun putLog(log: LogEntity)
    @Insert suspend fun insertLogs(logs: List<LogEntity>)
    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteLog(habitId: Long, date: LocalDate)
    @Query("UPDATE habit_logs SET target = :target WHERE habitId = :habitId AND date = :date")
    suspend fun setLogTarget(habitId: Long, date: LocalDate, target: Int)

    @Insert suspend fun insertReminders(reminders: List<ReminderEntity>)
    @Query("DELETE FROM reminders WHERE habitId = :habitId") suspend fun deleteReminders(habitId: Long)

    @Insert suspend fun insertPauses(pauses: List<PauseEntity>)
    @Query("DELETE FROM habit_pauses WHERE habitId = :habitId AND endDate IS NULL AND startDate > :lastDay")
    suspend fun dropUnusedPause(habitId: Long, lastDay: LocalDate)
    @Query("UPDATE habit_pauses SET endDate = :lastDay WHERE habitId = :habitId AND endDate IS NULL")
    suspend fun endPause(habitId: Long, lastDay: LocalDate)
}

@Database(
    entities = [HabitEntity::class, LogEntity::class, ReminderEntity::class, PauseEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(1, 2)],
)
@TypeConverters(Converters::class)
abstract class HabitDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
}

fun HabitRecord.toDomain() = HabitHistory(
    habit = Habit(
        id = habit.id, name = habit.name, icon = habit.icon, goalType = habit.goalType, goalTarget = habit.goalTarget,
        goalUnit = habit.goalUnit, days = habit.days, reason = habit.reason, remindersOn = habit.remindersOn,
        reminders = reminders.map { Reminder(it.id, it.time) }.sortedBy { it.time },
        reminderMessage = habit.reminderMessage, remindAgain = habit.remindAgain, repeatMinutes = habit.repeatMinutes, archived = habit.archived,
        createdOn = habit.createdOn,
    ),
    logs = logs.associate { it.date to HabitLog(it.habitId, it.date, it.value, it.target, it.skipped) },
    pauses = pauses.map { HabitPause(it.habitId, it.startDate, it.endDate) },
)

fun Habit.toEntity() = HabitEntity(
    id, name, icon, goalType, target, goalUnit, days, reason, remindersOn, reminderMessage, remindAgain, repeatMinutes, archived, createdOn,
)

fun HabitLog.toEntity() = LogEntity(habitId, date, value, target, skipped)
