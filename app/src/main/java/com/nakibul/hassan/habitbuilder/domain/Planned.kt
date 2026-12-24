package com.nakibul.hassan.habitbuilder.domain

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * The alarm that is set right now. [boot] and [elapsed] say when it is due on the phone's own running clock, which a
 * change of the date or time doesn't move.
 */
data class Planned(val at: LocalDateTime, val boot: Int, val elapsed: Long)

/**
 * True when the phone was on but the alarm never came, because the phone stopped the app. After a restart nobody can
 * tell whether the phone was off or still locked at that time, so then it is false.
 */
fun Planned.neverCame(now: LocalDateTime, boot: Int, elapsed: Long, graceMinutes: Long): Boolean =
    boot == this.boot && at <= now && elapsed - this.elapsed >= graceMinutes * 60_000

/** Pip's words for a reminder that never came. */
fun missedText(missed: LocalDateTime, today: LocalDate, time: String): String {
    val which = when (missed.toLocalDate()) {
        today -> "$time reminder"
        today.minusDays(1) -> "$time reminder yesterday"
        else -> "last reminder"
    }
    return "My $which didn’t get through. Your phone may have stopped me."
}
