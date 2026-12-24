# Habit Builder

A simple Android habit tracker. No account, no internet, no backend: everything stays on the phone.

Kotlin, Jetpack Compose, Room, DataStore, Hilt. Android 8 (API 26) and newer.

- Plan and rules: [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md)
- Design: [design/](design/)
- Font and icon licences: [licenses/](licenses/)

## Build and test

Open the folder in Android Studio, or use a terminal with `JAVA_HOME` set to Android Studio's `jbr` folder:

    ./gradlew :app:installDebug                 # development build, installs next to the real app
    ./gradlew :app:testDebugUnitTest            # streak and reminder rules
    ./gradlew :app:connectedDebugAndroidTest    # database, backup and screens, needs a device

## Signed release

Create a key in Android Studio (Build > Generate Signed App Bundle), keep it safe and backed up, then add
`keystore.properties` in this folder. Git ignores it.

    storeFile=C:/path/to/your-key.jks
    storePassword=...
    keyAlias=...
    keyPassword=...

    ./gradlew :app:bundleRelease                # file for Google Play
