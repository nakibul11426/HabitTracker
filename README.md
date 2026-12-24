# Habit Builder

A simple Android habit tracker. No account, no internet, no backend: everything stays on the phone.

Kotlin, Jetpack Compose, Room, DataStore, Hilt. Android 8 (API 26) and newer.

## Download

**[Download HabitBuilder.apk](https://github.com/nakibul11426/HabitTracker/raw/main/download/HabitBuilder.apk)** (about 3 MB, Android 8 or newer)

1. Open this page on your Android phone and tap the link above.
2. Open the downloaded file. If the phone asks, allow your browser to install apps.
3. Tap Install. Android may warn you because the app is not from the Play Store.

This is an early test version. To update, install the new file over the old one, and your habits stay. If a later version
asks you to uninstall first, save your habits with Settings > Export backup, then import them again.

## About

- Plan and rules: [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md)
- Design: [design/](design/)
- Font and icon licences: [licenses/](licenses/)

## The app

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/welcome.png" width="190" alt="Welcome screen in the app"><br>Welcome</td>
    <td align="center"><img src="docs/screenshots/today.png" width="190" alt="Today screen in the app"><br>Today</td>
    <td align="center"><img src="docs/screenshots/today-dark.png" width="190" alt="Today, dark screen in the app"><br>Today, dark</td>
    <td align="center"><img src="docs/screenshots/library.png" width="190" alt="Habit library screen in the app"><br>Habit library</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/icons.png" width="190" alt="Icons screen in the app"><br>Icons</td>
    <td align="center"><img src="docs/screenshots/important.png" width="190" alt="Important habit screen in the app"><br>Important habit</td>
    <td align="center"><img src="docs/screenshots/progress.png" width="190" alt="Streaks and calendar screen in the app"><br>Streaks and calendar</td>
    <td align="center"><img src="docs/screenshots/widget.png" width="190" alt="Home screen widget screen in the app"><br>Home screen widget</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/forgot.png" width="190" alt="Forgot yesterday? screen in the app"><br>Forgot yesterday?</td>
    <td align="center"><img src="docs/screenshots/yesterday.png" width="190" alt="Yesterday, until noon screen in the app"><br>Yesterday, until noon</td>
    <td align="center"><img src="docs/screenshots/past-day.png" width="190" alt="An older day screen in the app"><br>An older day</td>
    <td align="center"><img src="docs/screenshots/party.png" width="190" alt="All done party in the app"><br>All done, with Pip</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/missed-help.png" width="190" alt="Help for a missed reminder in the app"><br>A missed reminder</td>
  </tr>
</table>

## Design

The design the app was built from. The app has since gained the walkthrough, the habit library, more icons, important
habits, a widget, a new habit card and Pip the guide, so some screens above look different.

### Light

<table>
  <tr>
    <td align="center"><img src="design/light/01-first-habit.png" width="190" alt="First habit design, light theme"><br>First habit</td>
    <td align="center"><img src="design/light/02-add-habit.png" width="190" alt="Add habit design, light theme"><br>Add habit</td>
    <td align="center"><img src="design/light/03-add-habit-more-options.png" width="190" alt="More options design, light theme"><br>More options</td>
    <td align="center"><img src="design/light/04-set-reminder.png" width="190" alt="Set reminder design, light theme"><br>Set reminder</td>
  </tr>
  <tr>
    <td align="center"><img src="design/light/05-add-time.png" width="190" alt="Add time design, light theme"><br>Add time</td>
    <td align="center"><img src="design/light/06-allow-notifications.png" width="190" alt="Allow notifications design, light theme"><br>Allow notifications</td>
    <td align="center"><img src="design/light/07-notification.png" width="190" alt="Notification design, light theme"><br>Notification</td>
    <td align="center"><img src="design/light/08-today-check-in.png" width="190" alt="Today design, light theme"><br>Today</td>
  </tr>
  <tr>
    <td align="center"><img src="design/light/09-progress-streak-calendar.png" width="190" alt="Streaks and calendar design, light theme"><br>Streaks and calendar</td>
    <td align="center"><img src="design/light/10-edit-pause-delete.png" width="190" alt="Edit, pause, delete design, light theme"><br>Edit, pause, delete</td>
    <td align="center"><img src="design/light/11-settings.png" width="190" alt="Settings design, light theme"><br>Settings</td>
    <td align="center"><img src="design/light/12-theme.png" width="190" alt="Theme design, light theme"><br>Theme</td>
  </tr>
  <tr>
    <td align="center"><img src="design/light/13-notification-settings.png" width="190" alt="Notification settings design, light theme"><br>Notification settings</td>
  </tr>
</table>

<details>
<summary><b>Dark</b></summary>

<table>
  <tr>
    <td align="center"><img src="design/dark/01-first-habit.png" width="190" alt="First habit design, dark theme"><br>First habit</td>
    <td align="center"><img src="design/dark/02-add-habit.png" width="190" alt="Add habit design, dark theme"><br>Add habit</td>
    <td align="center"><img src="design/dark/03-add-habit-more-options.png" width="190" alt="More options design, dark theme"><br>More options</td>
    <td align="center"><img src="design/dark/04-set-reminder.png" width="190" alt="Set reminder design, dark theme"><br>Set reminder</td>
  </tr>
  <tr>
    <td align="center"><img src="design/dark/05-add-time.png" width="190" alt="Add time design, dark theme"><br>Add time</td>
    <td align="center"><img src="design/dark/06-allow-notifications.png" width="190" alt="Allow notifications design, dark theme"><br>Allow notifications</td>
    <td align="center"><img src="design/dark/08-today-check-in.png" width="190" alt="Today design, dark theme"><br>Today</td>
    <td align="center"><img src="design/dark/09-progress-streak-calendar.png" width="190" alt="Streaks and calendar design, dark theme"><br>Streaks and calendar</td>
  </tr>
  <tr>
    <td align="center"><img src="design/dark/10-edit-pause-delete.png" width="190" alt="Edit, pause, delete design, dark theme"><br>Edit, pause, delete</td>
    <td align="center"><img src="design/dark/11-settings.png" width="190" alt="Settings design, dark theme"><br>Settings</td>
    <td align="center"><img src="design/dark/12-theme.png" width="190" alt="Theme design, dark theme"><br>Theme</td>
    <td align="center"><img src="design/dark/13-notification-settings.png" width="190" alt="Notification settings design, dark theme"><br>Notification settings</td>
  </tr>
</table>

</details>

## Build and test

Open the folder in Android Studio, or use a terminal with `JAVA_HOME` set to Android Studio's `jbr` folder:

    ./gradlew :app:installDebug                 # development build, installs next to the real app
    ./gradlew :app:testDebugUnitTest            # streak and reminder rules
    ./gradlew :app:connectedDebugAndroidTest    # database, backup and screens, needs a device

## Signed release

Run this once. It asks for a password, makes the key in Documents/HabitBuilder-key and writes `keystore.properties`,
which Git ignores. Back up the key and the password: without them, people who installed the app can't get updates.

    powershell -ExecutionPolicy Bypass -File tools\make-key.ps1

To use a key you already have, write `keystore.properties` in this folder yourself:

    storeFile=C:/path/to/your-key.jks
    storePassword=...
    keyAlias=...
    keyPassword=...

    ./gradlew :app:assembleRelease              # APK to share, copy it to download/HabitBuilder.apk
    ./gradlew :app:bundleRelease                # file for Google Play
