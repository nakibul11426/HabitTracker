package com.nakibul.hassan.habitbuilder.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** [open] is yesterday while it can still be marked, or null. */
data class Day(val today: LocalDate, val open: LocalDate?)

/** The only place that reads the clock, so tests can choose the date. */
open class TimeSource @Inject constructor() {
    open fun now(): LocalDateTime = LocalDateTime.now()

    fun today(): LocalDate = now().toLocalDate()

    /** Changes at midnight, at noon, or when the phone's date changes, while the app is open. */
    val days: Flow<Day> = flow {
        while (true) {
            emit(day())
            delay(15_000)
        }
    }.distinctUntilChanged()

    fun day(): Day = now().let { Day(it.toLocalDate(), openYesterday(it)) }
}
