package com.nakibul.hassan.habitbuilder.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import com.nakibul.hassan.habitbuilder.domain.Reminder
import com.nakibul.hassan.habitbuilder.domain.finished
import com.nakibul.hassan.habitbuilder.domain.skipped
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, HabitDatabase::class.java,
    ).build()
    private val repo = HabitRepository(db)
    private val today = LocalDate.of(2026, 10, 25)
    private val settings = AppSettings(ThemeChoice.DARK, false, QuietHours(true, LocalTime.of(21, 5), LocalTime.of(6, 0)), 30, false, guide = false)

    @After fun close() = db.close()

    private suspend fun fill() {
        val a = repo.save(
            Habit(
                name = "Läsa \"böcker\" 📚", icon = "moon", goalType = GoalType.COUNT, goalTarget = 3, goalUnit = "pages",
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), reason = "Calm\nmind", remindersOn = true, remindAgain = true, repeatMinutes = 10,
                reminders = listOf(Reminder(time = LocalTime.of(8, 0)), Reminder(time = LocalTime.of(20, 30))),
                reminderMessage = "Read!", createdOn = today.minusDays(30),
            ),
            today,
        )
        val h = repo.find(a)!!.habit
        repo.setDay(a, today, h.finished(today))
        repo.setDay(a, today.minusDays(1), h.skipped(today.minusDays(1)))
        repo.pause(a, today.minusDays(9)); repo.resume(a, today.minusDays(5)); repo.pause(a, today)
        val b = repo.save(Habit(name = "Old one", createdOn = today), today)
        repo.setArchived(b, true)
    }

    @Test fun exportDeleteImportRestoresEverything() = runBlocking {
        fill()
        val before = repo.all()
        val backup = BackupCodec.read(BackupCodec.write(repo.records(), settings, today))
        repo.deleteAll()
        assertTrue(repo.all().isEmpty())
        repo.replaceAll(backup.habits)
        // Reminder ids are new, everything else is identical.
        fun List<com.nakibul.hassan.habitbuilder.domain.HabitHistory>.plain() =
            map { it.copy(habit = it.habit.copy(reminders = it.habit.reminders.map { r -> r.copy(id = 0) })) }
        assertEquals(before.plain(), repo.all().plain())
        assertEquals(settings, backup.settings)
        assertEquals(today, backup.date)
    }

    @Test fun badFilesAreRefused() = runBlocking {
        fill()
        val good = BackupCodec.write(repo.records(), settings, today)
        val bad = listOf(
            "", "hello", "{}", "[1]", good.dropLast(40),
            good.replace("habitbuilder", "other"), good.replace("\"version\": 1", "\"version\": 2"),
            good.replace("2026-10-24", "2026-10-25"), good.replace("COUNT", "NOPE"), good.replace("20:30", "25:30"),
        )
        bad.forEachIndexed { i, text ->
            assertTrue("case $i is not different", text != good)
            assertThrows("case $i", BackupException::class.java) { BackupCodec.read(text) }
        }
    }

    @Test fun failedRestoreKeepsOldHabits() = runBlocking {
        fill()
        val before = repo.all()
        val broken = repo.records().let { it + it.first() } // the same id twice
        try {
            repo.replaceAll(broken)
            fail("Should not restore")
        } catch (_: Exception) {
        }
        assertEquals(before, repo.all())
    }
}
