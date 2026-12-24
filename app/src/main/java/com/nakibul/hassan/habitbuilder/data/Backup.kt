package com.nakibul.hassan.habitbuilder.data

import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The backup file. Keep old names readable: people may restore a file made years ago. */
@Serializable
data class BackupFile(
    val app: String,
    val version: Int,
    val date: String,
    val settings: BackupSettings? = null,
    val habits: List<BackupHabit>,
)

@Serializable
data class BackupSettings(
    val theme: String, val remindersOn: Boolean, val quietOn: Boolean, val quietStart: String, val quietEnd: String,
    val snoozeMinutes: Int, val skipFinished: Boolean,
    // Older backups don’t have this.
    val guide: Boolean = true,
)

@Serializable
data class BackupHabit(
    val id: Long,
    val name: String,
    val icon: String,
    val goalType: String,
    val goalTarget: Int,
    val goalUnit: String = "",
    /** Monday is 1, Sunday is 7. */
    val days: List<Int>,
    val reason: String = "",
    val remindersOn: Boolean = false,
    val reminders: List<String> = emptyList(),
    val reminderMessage: String = "",
    val remindAgain: Boolean = false,
    val repeatMinutes: Int = 0,
    val archived: Boolean = false,
    val createdOn: String,
    val logs: List<BackupLog> = emptyList(),
    val pauses: List<BackupPause> = emptyList(),
)

@Serializable
data class BackupLog(val date: String, val value: Int, val target: Int, val skipped: Boolean = false)

@Serializable
data class BackupPause(val start: String, val end: String? = null)

/** A checked backup, ready to restore. */
data class Backup(val date: LocalDate, val habits: List<HabitRecord>, val settings: AppSettings?)

class BackupException(message: String) : Exception(message)

object BackupCodec {
    private const val APP = "habitbuilder"
    private const val VERSION = 1
    const val MAX_BYTES = 20 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    fun write(habits: List<HabitRecord>, settings: AppSettings, today: LocalDate): String = json.encodeToString(
        BackupFile(
            APP, VERSION, today.toString(),
            with(settings) {
                BackupSettings(theme.name, remindersOn, quiet.on, quiet.start.toString(), quiet.end.toString(), snoozeMinutes, skipFinished, guide)
            },
            habits.map { r ->
                val h = r.habit
                BackupHabit(
                    h.id, h.name, h.icon, h.goalType.name, h.goalTarget, h.goalUnit, h.days.map { it.value }.sorted(), h.reason,
                    h.remindersOn, r.reminders.map { it.time.toString() }.sorted(), h.reminderMessage, h.remindAgain, h.repeatMinutes, h.archived,
                    h.createdOn.toString(),
                    r.logs.sortedBy { it.date }.map { BackupLog(it.date.toString(), it.value, it.target, it.skipped) },
                    r.pauses.map { BackupPause(it.startDate.toString(), it.endDate?.toString()) },
                )
            },
        ),
    )

    /** Checks everything first, so a bad file never touches the habits already in the app. */
    fun read(text: String): Backup {
        val file = try {
            json.decodeFromString<BackupFile>(text)
        } catch (e: IllegalArgumentException) {
            throw BackupException("This isn’t a Habit Builder backup.")
        }
        if (file.app != APP) throw BackupException("This isn’t a Habit Builder backup.")
        if (file.version > VERSION) throw BackupException("This backup is from a newer version. Update the app first.")
        return try {
            Backup(LocalDate.parse(file.date), file.habits.map(::toRecord), file.settings?.let(::toSettings)).also { b ->
                require(b.habits.distinctBy { it.habit.id }.size == b.habits.size)
            }
        } catch (e: RuntimeException) {
            throw BackupException("This backup file is damaged.")
        }
    }

    private fun toRecord(h: BackupHabit): HabitRecord {
        require(h.id > 0 && h.name.isNotBlank() && h.goalTarget > 0 && h.days.isNotEmpty() && h.repeatMinutes in 0..120)
        require(h.logs.distinctBy { it.date }.size == h.logs.size && h.logs.all { it.target > 0 && it.value >= 0 })
        return HabitRecord(
            HabitEntity(
                h.id, h.name, h.icon, GoalType.valueOf(h.goalType), h.goalTarget, h.goalUnit, h.days.map(DayOfWeek::of).toSet(),
                h.reason, h.remindersOn, h.reminderMessage, h.remindAgain, h.repeatMinutes, h.archived, LocalDate.parse(h.createdOn),
            ),
            h.logs.map { LogEntity(h.id, LocalDate.parse(it.date), it.value, it.target, it.skipped) },
            h.reminders.map { ReminderEntity(habitId = h.id, time = LocalTime.parse(it)) },
            h.pauses.map { PauseEntity(habitId = h.id, startDate = LocalDate.parse(it.start), endDate = it.end?.let(LocalDate::parse)) },
        )
    }

    private fun toSettings(s: BackupSettings) = AppSettings(
        ThemeChoice.valueOf(s.theme), s.remindersOn, QuietHours(s.quietOn, LocalTime.parse(s.quietStart), LocalTime.parse(s.quietEnd)),
        s.snoozeMinutes.also { require(it in 1..240) }, s.skipFinished, s.guide,
    )
}
