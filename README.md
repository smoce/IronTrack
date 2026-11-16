# IronTrack 🏋️

An Android app to log your gym workouts and check, week by week, whether you are getting stronger.
Its yellow-and-black look is inspired by Fitness Park.

> The app's user interface is in Spanish. Code, comments and documentation are in English.

## Features

- **Weekly routine**: the home screen has a **TODOS · L M X J V S D** day picker (All · Mon … Sun) and opens on today.
  - Each exercise can belong to one or more weekdays. Pick them when you create or edit the exercise, or use **ORGANIZAR** to tick which exercises belong to the selected day.
  - Days with exercises are shown in white and today has a yellow dot. A day with no exercises shows as a "rest day".
  - On today's view, exercises you have already logged are marked **✓ HECHO** (done).
- **Exercises**: create, edit and delete exercises, grouped by muscle group. Long-press an exercise to delete it. Each exercise is measured by:
  - **Peso** (weight): reps × kg, e.g. bench press.
  - **Peso corporal** (bodyweight): reps, plus optional added weight, e.g. pull-ups.
  - **Tiempo** (time): seconds per set, e.g. plank.
  Progress metrics, records and totals adapt to the type (best set, best time…).
- **Workout** (per day): add or remove sets. Each set has **reps** and **weight (kg)**, adjustable with −/+ buttons or by typing. Weight steps are 2.5 kg.
  - A new set is pre-filled from the same set of your previous session.
  - On a day with no sets, **REPETIR SESIÓN ANTERIOR** copies all the previous session's sets in one tap, as pending sets to tick off.
  - The previous session is shown for reference, and each set shows its weight difference from it.
  - Tap a set's number when you finish it: it turns yellow with a ✓. **Only sets marked as done count** for totals, progress and records, so pre-filled sets you skip do not skew your stats.
  - A **note** per day ("narrow grip", "shoulder hurt"…), saved as you type and shown in the next session and in History.
  - Arrows let you move to past days to log or fix those sessions.
- **Personal records**: max weight, estimated 1RM, volume in one session and reps in one set. When you beat one, the workout shows a yellow **🏆 ¡NUEVO RÉCORD!** card and a 🏆 next to the set. The Progress tab lists every record and the day you set it.
- **Progress**: compare your latest week with the **previous week**, **4 weeks ago** or your **first week**, by:
  - max weight, estimated 1RM (Epley formula), volume (reps × kg) or total reps.
  - A chart of the last 12 weeks and a week-by-week list with ▲▼ trends.
- **History**: every session, grouped by week, with its note. Tap a session to edit it.
- **Weekly summary**: a card on the home screen shows this week's done sets, training days and volume against last week; tap it to see sets per muscle group.
- **Body weight**: log your weight from the ⋮ menu (one entry per day) and see its chart and changes. Weight exercises then show your **relative strength** (estimated 1RM ÷ body weight) in the Progress tab.
- **Backup**: the ⋮ menu on the home screen can **export** all data (including body weight) to a JSON file (Drive, Downloads…) and **import** it back. Importing replaces all current data after a confirmation.
- **Automatic updates**: every push to `main` publishes a new version, and the app installs it by itself (see below).

All data is stored on the device in a Room (SQLite) database. No account needed; internet is only used to check for updates.

## Automatic updates

1. Every push to `main` (except Markdown-only changes) runs [`.github/workflows/release.yml`](.github/workflows/release.yml): it runs the unit tests, builds the release APK, signs it and publishes it as a GitHub Release tagged `v1.<versionCode>` with the asset `irontrack.apk`. The version code is `run number + 2`, so it always grows.
2. When the app comes to the foreground (at most once an hour) it asks the GitHub API for the latest release. If it is newer, it downloads the APK, verifies it and opens the system *"Update this app?"* dialog. A yellow banner shows the progress; tap **Ver novedades** to read what changed (one line per commit since the previous release).
3. The first time, Android asks you to allow IronTrack to *install unknown apps*; the banner's **PERMITIR** button opens that setting.

**First install on a phone**: open the [latest release](https://github.com/smoce/IronTrack/releases/latest) in the phone's browser, download `irontrack.apk` and install it. An older copy signed with a different key (for example a debug build) must be uninstalled first.

**Signing key**: the workflow reads it from the `RELEASE_KEYSTORE_BASE64` and `RELEASE_KEYSTORE_PASSWORD` repository secrets. Locally, `./gradlew assembleRelease` signs with `~/.irontrack/keystore.properties` when it exists. Keep a backup of the keystore: if it is lost, installed apps can no longer be updated and must be reinstalled (losing their data).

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
├── data/        Room entities, DAO, database (with migrations), repository and JSON backup
├── domain/      Weekly progress (Progress), personal records (Records), exercise types, weekly summary, weekday bitmask (WeekDays), validation, formatting
├── update/      Self-updater from GitHub Releases
└── ui/
    ├── theme/       Colors and typography
    ├── components/  Numeric stepper, trend badge, …
    ├── exercises/   Home screen: day picker, weekly summary and exercise list
    ├── bodyweight/  Body weight log
    └── detail/      Exercise detail: Workout, Progress (chart) and History tabs
```

## Security

- **No data leaves the device** except through Android backup. The only network traffic is the update check: an anonymous HTTPS request to the GitHub API and the APK download.
- **Permissions**: only `INTERNET` and `REQUEST_INSTALL_PACKAGES`, both for self-updates.
- **Update integrity** (`update/Updater.kt`): HTTPS only, the APK must come from this repository's release URL, its size is capped and its SHA-256 must match the digest GitHub reports, and its package name and version code must match the release. Android also rejects any update not signed with the same key as the installed app. The install-result receiver is not exported. Debug builds never self-update.
- **Minimal attack surface**: the only exported component is the launcher activity, which reads no intent data. The release build is not debuggable.
- **SQL injection safe**: every query goes through Room with bound parameters.
- **Input validation** (`domain/Validation.kt`): exercise names have control characters stripped and are capped at 50 characters; notes keep line breaks and are capped at 500. Reps are clamped to 0–999, weight to 0–1000 kg (NaN/∞ rejected), the day mask to 7 bits, body weight to 20–400 kg (rounded to 0.1), and unknown exercise types fall back to weight. These limits are enforced in the UI and again in the repository.
- **Imported files are untrusted** (`data/Backup.kt`): files over 10 MB and backups with too many exercises, sessions or sets are refused, every value goes through the same validation, and the import runs in one transaction, so a bad file never leaves half-imported data.
- **Android backup**: explicit rules (`res/xml/data_extraction_rules.xml`, `backup_rules.xml`) limit Android backup and device-to-device transfer to the workout database only.
- **Release hardening**: R8 code shrinking/obfuscation and resource shrinking are enabled.
- **Supply chain**: the Gradle wrapper pins `distributionSha256Sum`, so a tampered Gradle distribution is rejected. GitHub Actions are pinned to commit SHAs. Keystores and signing files are git-ignored, and the CI keystore is deleted after each build.

## Data model

- `Exercise`: name, muscle group, `days` (bitmask, bit 0 = Monday … bit 6 = Sunday) and `type` (`WEIGHT`, `BODYWEIGHT` or `TIME`).
- `ExerciseSession`: one per exercise and day (`epochDay`), with an optional `note`.
- `WorkSet`: reps, weight and `done`, ordered by `position` within a session. For timed exercises `reps` holds seconds; for bodyweight ones `weight` is the added weight.
- `BodyWeight`: kg per day (`epochDay`, unique).

Deleting an exercise cascades to its sessions and sets.

**Migrations** keep existing data: `1 → 2` adds `days`; `2 → 3` adds `note` and `done` (sets logged before v3 are marked as done); `3 → 4` adds the exercise `type` (existing exercises become `WEIGHT`) and the `body_weights` table. Room's exported schemas are committed in `app/schemas/`, and `MigrationTest` (a JVM test, so it runs in CI before every release) builds each old database from its schema, migrates it and checks that the result matches the newest schema and keeps the data. When you change an entity: bump the database version, add a migration to `GymDatabase.ALL_MIGRATIONS` and commit the new schema file.
