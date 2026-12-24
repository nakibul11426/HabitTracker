package com.nakibul.hassan.habitbuilder.domain

import java.time.LocalDate

/** Pip's plant. It grows with every day that had at least one habit done, and never shrinks for a missed day. */
enum class Growth(val days: Int) {
    SEED(0), SPROUT(3), LEAVES(7), BUD(21), FLOWER(30);

    val next: Growth? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun after(days: Int) = entries.last { days >= it.days }
    }
}

/** Days with at least one habit done, over all habits. Archived habits count too. */
fun List<HabitHistory>.goodDays(): Int = flatMap { h -> h.logs.values.filter { it.done }.map { it.date } }.distinct().size

enum class Mood { HELLO, CALM, HAPPY, PARTY, SLEEPY, AGAIN }

/** What Pip says and how it looks while saying it. */
data class Say(val mood: Mood, val text: String)

private const val EVENING = 20

private fun HabitHistory.wasMissed(today: LocalDate) = stateOn(today.minusDays(1), today) == DayState.MISSED

/** One short line that fits the day. It never blames: a missed day is simply a new start. */
fun guideSay(listed: List<HabitHistory>, today: LocalDate, hour: Int): Say {
    val open = listed.filter { it.stateOn(today, today) == DayState.PENDING }
    val done = listed.count { it.logs[today]?.done == true }
    val next = open.firstOrNull()?.habit?.name
    return when {
        listed.isEmpty() -> Say(Mood.CALM, "A free day. Rest is good for us too.")
        next == null && done == 0 -> Say(Mood.CALM, "Resting today? That’s fine. See you tomorrow!")
        next == null && hour >= EVENING -> Say(Mood.SLEEPY, "All done. Sleep well!")
        next == null -> Say(Mood.HAPPY, "All done for today. Well done!")
        done == 0 && listed.any { it.wasMissed(today) } && listed.none { it.logs[today.minusDays(1)]?.done == true } ->
            Say(Mood.AGAIN, "New day, fresh start. $next first?")
        done == 0 && hour >= EVENING -> Say(Mood.HELLO, "There’s still time. $next?")
        done == 0 -> Say(Mood.HELLO, "${greeting(hour)} $next first?")
        open.size == 1 -> Say(Mood.HAPPY, "Almost there! Only $next left.")
        else -> Say(Mood.HAPPY, "$done done, ${open.size} to go. $next next?")
    }
}

private fun greeting(hour: Int) = when (hour) {
    in 4..11 -> "Good morning!"
    in 12..16 -> "Good afternoon!"
    else -> "Hello!"
}

/** Shown once a day, when the last habit of the day is done. */
data class Celebration(val done: Int, val streak: Int, val goodDays: Int) {
    val growth get() = Growth.after(goodDays)

    /** Pip reached this size today. */
    val grew get() = goodDays > 0 && growth.days == goodDays

    val text: String
        get() {
            val habits = if (done == 1) "1 habit done." else "$done habits done."
            val next = growth.next
            return when {
                grew && next == null -> "$habits Look, I’m in bloom!"
                grew -> "$habits Look, I grew!"
                next == null -> "$habits I bloom because of you."
                next.days - goodDays == 1 -> "$habits 1 more good day and I’ll grow."
                else -> "$habits ${next.days - goodDays} more good days and I’ll grow."
            }
        }
}

/** Null while something is still open today, or when everything was skipped. */
fun celebration(all: List<HabitHistory>, today: LocalDate, open: LocalDate?): Celebration? {
    val listed = all.filter { !it.habit.archived }
    val done = listed.filter { it.logs[today]?.done == true }
    if (done.isEmpty() || listed.any { it.stateOn(today, today) == DayState.PENDING }) return null
    return Celebration(done.size, done.maxOf { it.streak(today, open).current }, all.goodDays())
}
