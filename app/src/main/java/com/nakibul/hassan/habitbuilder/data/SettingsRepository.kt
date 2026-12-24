package com.nakibul.hassan.habitbuilder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nakibul.hassan.habitbuilder.domain.FollowUp
import com.nakibul.hassan.habitbuilder.domain.Planned
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeChoice { LIGHT, DARK, SYSTEM }

data class AppSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val remindersOn: Boolean = true,
    // Off at first, so an early reminder is never hidden by a rule the user didn't choose.
    val quiet: QuietHours = QuietHours(false, LocalTime.of(22, 0), LocalTime.of(7, 0)),
    val snoozeMinutes: Int = 15,
    val skipFinished: Boolean = true,
    /** Pip, the guide. */
    val guide: Boolean = true,
)

private val Context.store: DataStore<Preferences> by preferencesDataStore(
    "settings", ReplaceFileCorruptionHandler { emptyPreferences() },
)

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.store

    val settings: Flow<AppSettings> = store.data.map { it.read() }.distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(change: AppSettings.() -> AppSettings) {
        store.edit { p ->
            val s = p.read().change()
            p[Theme] = s.theme.name
            p[RemindersOn] = s.remindersOn
            p[QuietOn] = s.quiet.on
            p[QuietStart] = s.quiet.start.toString()
            p[QuietEnd] = s.quiet.end.toString()
            p[Snooze] = s.snoozeMinutes
            p[SkipFinished] = s.skipFinished
            p[Guide] = s.guide
        }
    }

    /** When the alarm that is set right now will go off. */
    suspend fun plannedAlarm(): Planned? = store.data.first().let { p ->
        p[PlannedAt]?.let { Planned(LocalDateTime.parse(it), p[PlannedBoot] ?: -1, p[PlannedElapsed] ?: 0) }
    }

    suspend fun setPlannedAlarm(alarm: Planned?) {
        store.edit { p ->
            if (alarm == null) p.remove(PlannedAt) else {
                p[PlannedAt] = alarm.at.toString()
                p[PlannedBoot] = alarm.boot
                p[PlannedElapsed] = alarm.elapsed
            }
        }
    }

    /** The last reminder that never came, until the user has seen it. */
    val missed: Flow<LocalDateTime?> = store.data.map { it[Missed]?.let(LocalDateTime::parse) }.distinctUntilChanged()

    suspend fun setMissed(at: LocalDateTime?) {
        store.edit { if (at == null) it.remove(Missed) else it[Missed] = at.toString() }
    }

    /** Habits whose repeating reminders are quiet for a while, and until when. */
    suspend fun mutes(): Map<Long, LocalDateTime> = store.data.first()[Mutes].orEmpty()
        .associate { it.substringBefore('|').toLong() to LocalDateTime.parse(it.substringAfter('|')) }

    suspend fun mute(habitId: Long, until: LocalDateTime, now: LocalDateTime) {
        val next = mutes().filterValues { it > now } + (habitId to until)
        store.edit { p -> p[Mutes] = next.map { "${it.key}|${it.value}" }.toSet() }
    }

    /** Snoozes and second reminders that are still to come. */
    suspend fun followUps(): List<FollowUp> = store.data.first()[FollowUps].orEmpty().mapNotNull(FollowUp::decode)

    suspend fun setFollowUps(all: List<FollowUp>) {
        store.edit { p -> p[FollowUps] = all.map { it.encode() }.toSet() }
    }

    val welcomeDone: Flow<Boolean> = store.data.map { it[WelcomeDone] ?: false }.distinctUntilChanged()

    suspend fun finishWelcome() {
        store.edit { it[WelcomeDone] = true }
    }

    /** True the first time it is asked on [today], so the celebration comes once a day. */
    suspend fun claimParty(today: LocalDate): Boolean {
        var first = false
        store.edit { p ->
            first = p[PartyDay] != today.toString()
            p[PartyDay] = today.toString()
        }
        return first
    }

    private fun Preferences.read(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            theme = ThemeChoice.entries.firstOrNull { it.name == this[Theme] } ?: d.theme,
            remindersOn = this[RemindersOn] ?: d.remindersOn,
            quiet = QuietHours(
                this[QuietOn] ?: d.quiet.on,
                this[QuietStart]?.let(LocalTime::parse) ?: d.quiet.start,
                this[QuietEnd]?.let(LocalTime::parse) ?: d.quiet.end,
            ),
            snoozeMinutes = this[Snooze] ?: d.snoozeMinutes,
            skipFinished = this[SkipFinished] ?: d.skipFinished,
            guide = this[Guide] ?: d.guide,
        )
    }

    private companion object {
        val Theme = stringPreferencesKey("theme")
        val RemindersOn = booleanPreferencesKey("reminders_on")
        val QuietOn = booleanPreferencesKey("quiet_on")
        val QuietStart = stringPreferencesKey("quiet_start")
        val QuietEnd = stringPreferencesKey("quiet_end")
        val Snooze = intPreferencesKey("snooze_minutes")
        val SkipFinished = booleanPreferencesKey("skip_finished")
        val Guide = booleanPreferencesKey("guide")
        val PartyDay = stringPreferencesKey("party_day")
        val Mutes = stringSetPreferencesKey("mutes")
        val FollowUps = stringSetPreferencesKey("follow_ups")
        val WelcomeDone = booleanPreferencesKey("welcome_done")
        val PlannedAt = stringPreferencesKey("planned_alarm")
        val PlannedBoot = intPreferencesKey("planned_boot")
        val PlannedElapsed = longPreferencesKey("planned_elapsed")
        val Missed = stringPreferencesKey("missed_reminder")
    }
}
