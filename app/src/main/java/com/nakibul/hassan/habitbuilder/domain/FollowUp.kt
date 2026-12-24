package com.nakibul.hassan.habitbuilder.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * A one-off reminder that is still to come: a snooze, or the second reminder of the day. It is saved,
 * because Android forgets alarms when the phone restarts.
 */
data class FollowUp(val habitId: Long, val date: LocalDate, val at: Instant, val snoozed: Boolean) {
    fun isDue(now: Instant) = at <= now

    /** The phone was off for too long, so the reminder is no use any more. */
    fun isStale(now: Instant) = Duration.between(at, now) > Duration.ofHours(LATE_HOURS)

    fun encode() = "$habitId|$date|${at.toEpochMilli()}|$snoozed"

    companion object {
        fun decode(text: String): FollowUp? = runCatching {
            val (id, date, at, snoozed) = text.split('|')
            FollowUp(id.toLong(), LocalDate.parse(date), Instant.ofEpochMilli(at.toLong()), snoozed.toBooleanStrict())
        }.getOrNull()
    }
}

/** How late a missed reminder may still be shown. */
const val LATE_HOURS = 2L
