# Habit Builder: implementation plan

A new, simple Android habit app. No backend, no account, local storage only.
Design: version 2, approved. See `design/` (13 light and 12 dark screens).

## 1. Tech stack

| Area | Choice | Why |
|---|---|---|
| Language | Kotlin | Android's main language, and your previous app used it |
| UI | Jetpack Compose + Material 3 base | Suits a custom design with light and dark themes |
| Architecture | MVVM, one-way data flow, one `app` module | Simple, and easy to test |
| Habit data | Room (SQLite) | Reliable local database with tested upgrades |
| Settings | DataStore (Preferences) | Small key-value settings such as theme |
| Dependency injection | Hilt | Standard for Android |
| Async | Coroutines + Flow | Screens update when data changes |
| Navigation | Navigation Compose | Three tabs plus a few screens |
| Reminders | AlarmManager + BroadcastReceiver | Works with the app closed, no background service |
| Backup file | kotlinx.serialization (JSON) + Android file picker | Type-safe, no storage permission |
| Font | Figtree, bundled | Matches the design and works offline |
| Tests | JUnit, Turbine, Room testing, Compose UI tests | Covers rules, data and screens |
| Android versions | min 26 (Android 8), target 36 | Wide support, modern date and time APIs |
| App ID | `com.nakibul.hassan.habitbuilder` | Can be installed next to the old app |

Not needed: chart library (the calendar and bars are drawn in Compose), WorkManager, Retrofit, Firebase, multiple modules.

Choose current stable library versions when the project is created, and keep them in one version catalog.

## 2. Architecture

```
Compose screen  ->  ViewModel (StateFlow)  ->  Repository  ->  Room / DataStore
     ^                       |
     |                       +-> domain rules (streaks, schedules)
     +------------- Flow updates -------------+

ReminderScheduler -> AlarmManager -> ReminderReceiver -> notification (Done / Snooze / Skip)
```

```
com.nakibul.hassan.habitbuilder
  data/         Room entities, DAOs, repositories, settings, backup
  domain/       models, streak calculator, schedule rules
  reminder/     scheduler, receivers, notifications
  ui/theme/     colours, type, shapes
  ui/component/ buttons, rows, chips, toggles, tab bar, sheets
  ui/today/  ui/habitform/  ui/reminder/  ui/progress/  ui/settings/
```

Rules:
- Room is the only source of truth. Screens observe it.
- Streak and schedule rules are plain Kotlin with no Android code.
- Pass in the clock, so tests can control "today".

## 3. Data model

**habits**: `id`, `name`, `icon`, `colour`, `goalType` (`CHECK`, `COUNT`, `TIME`), `goalTarget`, `goalUnit`, `days` (which weekdays), `reason`, `reminderMessage`, `remindAgain`, `archived`, `sortOrder`, `createdAt`

**habit_logs**: `habitId`, `date`, `value`, `skipped`, `updatedAt`. One row per habit per day.

**reminders**: `id`, `habitId`, `time`, `enabled`. Several per habit.

**habit_pauses**: `id`, `habitId`, `startDate`, `endDate` (empty while paused).

Streaks are calculated from the logs and never stored.

### Streak rules
- Count back from today over the days the habit is scheduled.
- Done adds 1. Days off, paused days and skipped days are ignored: they neither add nor break.
- A missed scheduled day ends the streak.
- If today isn't done yet, the streak is not broken.
- A habit is done when `value` reaches `goalTarget`.
- If the schedule is edited, the new schedule applies to past days too.

### Reminder rules
- Schedule only the next alarm for each reminder. When it fires, schedule the one after.
- Reschedule after a restart, an app update, or a time or time zone change.
- Use exact alarms if the user allows them. Otherwise use a normal alarm that may arrive a little late.
- Don't show one if the habit is done, skipped, paused or archived, or during quiet hours.
- Ask for notification permission when the first reminder is turned on.

### Privacy
Exclude app data from Android cloud backup, because the design says "Your habits stay on this phone". Allow direct phone-to-phone transfer.

## 4. Phases

Each phase ends with a working app and passing tests.

1. **Foundation**: project setup, theme (light and dark), Figtree, shared components, three-tab navigation.
   *Done when:* the app builds and opens with all three tabs in both themes.
2. **Data**: Room, repositories, streak and schedule rules.
   *Done when:* every streak rule above has a passing test.
3. **Daily loop**: first habit, Today, Add and Edit Habit, check-in with undo.
   *Done when:* a new user can add and complete a habit, and it is still there after a restart.
4. **Progress**: streak cards, monthly calendar, edit, pause, archive, delete.
   *Done when:* the numbers match the logs.
5. **Reminders**: Set Reminder, Add Time, permission screen, notification buttons, notification settings.
   *Done when:* reminders arrive with the app closed and after a restart, and each button works.
6. **Settings and backup**: theme picker, manage habits (not drawn in the design), export, import, delete all data.
   *Done when:* export, delete all, then import restores everything exactly.
7. **Release check**: large text, TalkBack, small screens, app icon, signed build.

### What changed while building

- Each log also stores the goal of that day, so raising a goal later does not turn old done days into missed ones.
- The icon decides the colour, so `colour` was dropped. `sortOrder` was dropped too: habits show in the order they were added.
- One alarm is kept for the next reminder of any habit, instead of one per reminder.
- Quiet hours start switched off, so an early reminder is never hidden by a rule nobody chose.
- For Count habits the notification button is "Add 1" instead of "Done".
- Sound opens the phone's own setting for this app, because Android controls it there.
- Habits can be marked on the day itself, and yesterday until noon for people who forgot to tap before midnight. Older days can be seen but not changed. A reminder goes away at midnight.
- Turbine was not needed.

### Added after the first phone test

- **Welcome and splash.** Three pages with Pip, shown once. The original Figma had a Welcome Screen that the first build missed. "Delete all data" does not bring the pages back.
- **Habit library.** The + button opens ready-made habits in eight groups, with "Create your own" on top. The list is in `Presets.kt`.
- **66 habit icons** from Tabler Icons, in `HabitIcons.kt`. A typed name picks a fitting icon until the user chooses one. Icon keys are saved with habits, so never rename them.
- **Important habits** repeat every 5, 10, 15 or 30 minutes until Done or Skip, for up to 2 hours after each reminder time and never past midnight. Quiet hours still apply. Snooze holds repeats back, and so does "Add 1" on a Count habit until the next reminder time.
- **Snoozes and second reminders** are saved in DataStore (`FollowUp.kt`), so a restart does not lose them. One missed while the phone was off is shown up to 2 hours late.
- **Habit card** shows progress, reminder time, this week and the streak (`HabitCard.kt`). Font options are in `design/font-options.png`.
- **Home screen widget** built with Glance (`widget/`). It shows today's habits with a button for each, and is redrawn when data changes and at midnight. It has nine looks, from 2x1 to tablet width, chosen by size in `WidgetLayout`: a ring and the next habit when small, then the list, then the week as well. Only the sizes in use are sent, because sending all of them passes Android's 1 MB limit with about 30 habits. `WidgetLayoutTest` draws every look into `files/widget`. Glance brings in WorkManager, which needs its own rules in `proguard-rules.pro`. Test the widget in a release build too.
- **Pip, the guide.** An original plant pot, drawn in code (`Pip.kt`), with its words and rules in `domain/Guide.kt`. It welcomes new people and helps to pick a first habit, says one line on Today, celebrates once a day, and appears in reminders. The plant grows at 3, 7, 21 and 30 days with at least one habit done, and never shrinks for a missed day. Pip never blames, never sends extra notifications, and can be hidden. Sketches are in `design/guide-character.png`.
- **Missed reminders.** Some phones stop apps, which cancels their alarms. The planned alarm is saved together with the phone's running clock (`Planned.kt`), so the next time the app runs it can tell that a reminder never came, and Pip offers steps to fix it. It counts as missed after 15 minutes, or 75 without exact alarms. A changed clock never counts, and neither does a restart, because the phone may have been off or locked.
- The database is version 2 (`repeatMinutes`), with an automatic migration from version 1. Old backup files still open.

## 5. If iPhone is needed

- **Later:** Kotlin Multiplatform with Compose Multiplatform can reuse much of this code. Hilt and the reminder code would need replacing.
- **From day one:** use Flutter instead, and decide before phase 1.

Building for iPhone needs a Mac or a cloud Mac build service.

## 6. Not in version 1

Accounts, sync, community, Premium, categories, AI features.

## Motion patterns

All shared parts are in `ui/component/` (`Motion.kt`, `LiquidCheck.kt`, `SearchBar.kt`). They are short, and rest when nothing moves.

| Pattern | Where |
|---|---|
| Pill glide | Bottom bar, week strip, habit row in Progress, goal type, repeat minutes, quick times |
| Toggle squash | Every switch |
| Liquid fill | Check button on the habit cards |
| Hold to confirm | Delete habit, delete all data, restore over existing habits. Screen readers use a double tap |
| Search expand | Choose a habit |
| Origin-aware menu | Habit options in Progress, archived habits in Manage habits |
| Button to progress | Save habit, export and import |
| Skeleton handoff | Today, Progress, Settings, only when loading takes over 120 ms |
| Magnetic button | Add button and the main orange buttons |
| Velocity tilt | Habit cards on Today, 10 degrees at most |
