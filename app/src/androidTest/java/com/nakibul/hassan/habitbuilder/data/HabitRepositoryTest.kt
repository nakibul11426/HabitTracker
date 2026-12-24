package com.nakibul.hassan.habitbuilder.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.Reminder
import com.nakibul.hassan.habitbuilder.domain.finished
import com.nakibul.hassan.habitbuilder.domain.streak
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class HabitRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, HabitDatabase::class.java,
    ).build()
    private val repo = HabitRepository(db)
    private val today = LocalDate.of(2026, 10, 25)
    private val water = Habit(
        name = "Drink water", icon = "drop", goalType = GoalType.COUNT, goalTarget = 8, goalUnit = "glasses",
        days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), reason = "Feel better", remindersOn = true,
        reminders = listOf(Reminder(time = LocalTime.of(20, 30)), Reminder(time = LocalTime.of(8, 0))), createdOn = today,
    )

    @After fun close() = db.close()

    @Test fun savesEveryField() = runBlocking {
        val id = repo.save(water, today)
        val saved = repo.find(id)!!.habit
        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(20, 30)), saved.reminders.map { it.time })
        assertEquals(water.copy(id = id, reminders = saved.reminders), saved)
    }

    @Test fun editKeepsHistoryAndUpdatesTodaysGoal() = runBlocking {
        val id = repo.save(water, today)
        val habit = repo.find(id)!!.habit
        repo.setDay(id, today.minusDays(1), habit.finished(today.minusDays(1)))
        repo.setDay(id, today, habit.finished(today))
        repo.save(habit.copy(goalTarget = 10), today)
        val h = repo.find(id)!!
        assertTrue(h.logs.getValue(today.minusDays(1)).done)
        assertFalse(h.logs.getValue(today).done)
    }

    @Test fun undoRemovesTheDay() = runBlocking {
        val id = repo.save(water, today)
        repo.setDay(id, today, repo.find(id)!!.habit.finished(today))
        repo.setDay(id, today, null)
        assertTrue(repo.find(id)!!.logs.isEmpty())
    }

    @Test fun deleteRemovesHistoryToo() = runBlocking {
        val id = repo.save(water, today)
        repo.setDay(id, today, repo.find(id)!!.habit.finished(today))
        repo.delete(id)
        assertNull(repo.find(id))
        assertTrue(repo.habits.first().isEmpty())
    }

    @Test fun pauseAndResume() = runBlocking {
        val id = repo.save(water.copy(days = DayOfWeek.entries.toSet(), createdOn = today.minusDays(5)), today)
        val habit = repo.find(id)!!.habit
        repo.setDay(id, today.minusDays(5), habit.finished(today.minusDays(5)))
        repo.pause(id, today.minusDays(4))
        repo.pause(id, today.minusDays(3)) // a second tap changes nothing
        assertTrue(repo.find(id)!!.paused)
        repo.resume(id, today)
        val h = repo.find(id)!!
        assertFalse(h.paused)
        assertEquals(1, h.pauses.size)
        assertEquals(1, h.streak(today).current)
        assertTrue(h.dueOn(today))
    }

    @Test fun pauseAndResumeOnTheSameDayLeavesNothing() = runBlocking {
        val id = repo.save(water, today)
        repo.pause(id, today)
        repo.resume(id, today)
        assertTrue(repo.find(id)!!.pauses.isEmpty())
    }
}
