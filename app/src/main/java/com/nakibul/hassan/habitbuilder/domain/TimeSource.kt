package com.nakibul.hassan.habitbuilder.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** The only place that reads the clock, so tests can choose the date. */
open class TimeSource @Inject constructor() {
    open fun now(): LocalDateTime = LocalDateTime.now()

    fun today(): LocalDate = now().toLocalDate()

    /** Today's date. Changes at midnight, or when the phone's date changes, while the app is open. */
    val days: Flow<LocalDate> = flow {
        while (true) {
            emit(today())
            delay(15_000)
        }
    }.distinctUntilChanged()
}
