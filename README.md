# IronTrack 🏋️

An Android app to log your gym workouts and check, week by week, whether you are getting stronger.
Its yellow-and-black look is inspired by Fitness Park.

> The app's user interface is in Spanish. Code, comments and documentation are in English.

## Features

- **Weekly routine**: the home screen has a **TODOS · L M X J V S D** day picker (All · Mon … Sun) and opens on today.
  - Each exercise can belong to one or more weekdays. Pick them when you create or edit the exercise, or use **ORGANIZAR** to tick which exercises belong to the selected day.
  - Days with exercises are shown in white and today has a yellow dot. A day with no exercises shows as a "rest day".
  - On today's view, exercises you have already logged are marked **✓ HECHO** (done).
- **Exercises**: create, edit and delete exercises, grouped by muscle group. Long-press an exercise to delete it.
- **Workout** (per day): add or remove sets. Each set has **reps** and **weight (kg)**, adjustable with −/+ buttons or by typing. Weight steps are 2.5 kg.
  - A new set is pre-filled from the same set of your previous session.
  - The previous session is shown for reference, and each set shows its weight difference from it.
  - Arrows let you move to past days to log or fix those sessions.
- **Progress**: compare your latest week with the **previous week**, **4 weeks ago** or your **first week**, by:
  - max weight, estimated 1RM (Epley formula), volume (reps × kg) or total reps.
  - A chart of the last 12 weeks and a week-by-week list with ▲▼ trends.
- **History**: every session, grouped by week. Tap a session to edit it.

All data is stored on the device in a Room (SQLite) database. No internet connection or account needed.

## Tech stack

Kotlin 2.4 · AGP 9.5 (built-in Kotlin) · Gradle 9.9 · Jetpack Compose (BOM 2026.09, Material 3) · Room 2.8 · Navigation Compose 2.10 · minSdk 26 (Android 8.0) · targetSdk 36 · compileSdk 37

## Building

### With Android Studio

1. Install [Android Studio](https://developer.android.com/studio). It bundles JDK 17+ and the Android SDK.
2. *File → Open* and select the `IronTrack` folder.
3. Let Gradle sync, connect a phone with USB debugging enabled (or create an emulator), then press ▶ *Run*.

### From the command line

Requires JDK 17+ and an Android SDK with platform 37. Point `local.properties` at your SDK:

```properties
sdk.dir=C\:/Users/<you>/AppData/Local/Android/Sdk
```

(The colon after the drive letter must be escaped as `\:` in `.properties` files.)

Then build the APK and run the unit tests:

```bash
./gradlew assembleDebug testDebugUnitTest
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project structure

```
app/src/main/java/com/irontrack/app/
├── data/        Room entities, DAO, database (with migrations) and repository
├── domain/      Weekly progress calculations (Progress), weekday bitmask (WeekDays), formatting (Fmt)
└── ui/
    ├── theme/       Colors and typography
    ├── components/  Numeric stepper, trend badge, …
    ├── exercises/   Home screen: day picker and exercise list
    └── detail/      Exercise detail: Workout, Progress (chart) and History tabs
```

## Security

- **No network access**: the app requests no permissions, so no data ever leaves the device except through Android backup.
- **Minimal attack surface**: the only exported component is the launcher activity, which reads no intent data. The release build is not debuggable.
- **SQL injection safe**: every query goes through Room with bound parameters.
- **Input validation** (`domain/Validation.kt`): exercise names have control characters stripped and are capped at 50 characters. Reps are clamped to 0–999, weight to 0–1000 kg (NaN/∞ rejected), and the day mask to 7 bits. These limits are enforced in the UI and again in the repository.
- **Backups**: explicit rules (`res/xml/data_extraction_rules.xml`, `backup_rules.xml`) limit Android backup and device-to-device transfer to the workout database only.
- **Release hardening**: R8 code shrinking/obfuscation and resource shrinking are enabled.
- **Supply chain**: the Gradle wrapper pins `distributionSha256Sum`, so a tampered Gradle distribution is rejected. Keystores and signing files are git-ignored.

## Data model

- `Exercise`: name, muscle group, and `days` (bitmask, bit 0 = Monday … bit 6 = Sunday).
- `ExerciseSession`: one per exercise and day (`epochDay`).
- `WorkSet`: reps and weight, ordered by `position` within a session.

Deleting an exercise cascades to its sessions and sets. Database version 2 adds the `days` column, and migration `1 → 2` keeps existing data.
