# IronTrack 🏋️

An Android app to log your gym workouts and check, week by week, whether you are getting stronger.
Its yellow-and-black look is inspired by Fitness Park.

> The app is available in Spanish and English (Settings → language; by default it follows the phone). Code, comments and documentation are in English.

## Features

- **Weekly routine**: the home screen has a **TODOS · L M X J V S D** day picker (All · Mon … Sun) and opens on today.
  - The routine is split into numbered days (Day 1, Day 2…), not weekdays, so it fits any schedule. **Ajustes → Días de entrenamiento** sets how many days you train per week (rest days not counted, 1–7): the home screen shows one tab per day. Routines carried over from weekdays are renumbered once to close the rest-day gaps (Monday, Wednesday, Friday → days 1, 2, 3). The home screen opens on the day due next (the one after the last day trained). Each exercise can belong to one or more days. Pick them when you create or edit the exercise, or use **ORGANIZAR** to tick which exercises belong to the selected day.
  - Days with exercises are shown in white and today has a yellow dot. A day with no exercises shows as a "rest day".
  - On today's view, exercises you have already logged are marked **✓ HECHO** (done).
- **Exercises**: create, edit and delete exercises, grouped by muscle group. Long-press an exercise to delete it. Each exercise is measured by:
  - **Peso** (weight): reps × kg, e.g. bench press.
  - **Peso corporal** (bodyweight): reps, plus optional added weight, e.g. pull-ups.
  - **Tiempo** (time): seconds per set, e.g. plank.
  - **Cardio**: minutes on a machine (*cinta*, *elíptica*, *remo*, *bicicleta*, *escaladora* or other). Each machine shows its own options: speed (km/h), incline (%), level and distance (km).
  Progress metrics, records and totals adapt to the type (best set, best time, total time, distance…).
- **Equipment**: strength exercises can say what they are done with: *barra* (barbell), *mancuernas* (dumbbells), *máquina* (machine), *polea* (cable) or other. Machines and cables have a **machine setup** note (seat height, backrest, pulley position…) shown at the top of the workout.
- **Muscle groups** split the legs into *pierna anterior* (front: quads) and *pierna posterior* (back: hamstrings and glutes).
- **Routine order**: on a day's view, exercises are numbered in the order you do them; **ORDENAR** lets you move them up and down. The *TODOS* view groups them by muscle.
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
- **Settings** (⋮ menu → *Ajustes*):
  - **Weight unit**: show and type weights in kilograms or pounds. Everything is stored in kg, so switching never changes your data.
  - **Language**: Spanish or English. Until you choose, the app follows the phone's language. Numbers and dates follow it too (62,5 / 62.5).
- **Smooth motion**: screens slide in and out, tabs and days cross-fade, sets and exercises animate in, out and into place when reordered, and charts draw their line in. The APK ships Compose's baseline profiles (installed by `androidx.profileinstaller`), so the code is compiled ahead of time instead of being interpreted during the first scrolls and animations.
- **Automatic updates**: every push to `main` publishes a new version, and the app installs it by itself (see below). After an update, a **"Novedades"** pop-up lists what changed (it can be shown again from *Ajustes*).

All data is stored on the device in a Room (SQLite) database. No account needed; internet is only used to check for updates.

## Automatic updates

1. Every push to `main` (except Markdown-only changes) runs [`.github/workflows/release.yml`](.github/workflows/release.yml): it runs the unit tests, builds the release APK, signs it and publishes it as a GitHub Release tagged `v1.<versionCode>` with the asset `irontrack.apk`. The version code is `run number + 2`, so it always grows.
2. When the app comes to the foreground (at most once an hour) it asks the GitHub API for the latest release. If it is newer, it downloads the APK, verifies it and opens the system *"Update this app?"* dialog. A yellow banner shows the progress; tap **Ver novedades** to read what changed. The notes are one line per change since the previous release, in English and Spanish, shown in the app's language. CI also bundles them into the APK (`assets/whatsnew.txt`, not committed), so the app shows them once after updating, even offline. Local builds have no notes and never show the pop-up.

**Writing release notes**: they come from the commit messages. In the body, `- ` bullets are the English notes; after a line containing only `ES:`, the `- ` bullets are the Spanish ones (wrapped lines are indented two spaces). A commit without bullets contributes its subject, one with `[no notes]` in its message contributes nothing (for CI or tooling changes), and a commit without a Spanish part shows the English notes in Spanish too. Example:

```
Add rest timer

- Rest timer between sets, with vibration.
ES:
- Temporizador de descanso entre series, con vibración.
```

In the release body both parts are separated by `<!-- es -->` (hidden on GitHub); `WhatsNew.section` picks the right one.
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
├── domain/      Weekly progress (Progress), personal records (Records), exercise types, weekly summary, routine-day bitmask (RoutineDays), validation, formatting
├── update/      Self-updater from GitHub Releases
└── ui/
    ├── theme/       Colors and typography
    ├── components/  Numeric stepper, trend badge, …
    ├── exercises/   Home screen: day picker, weekly summary and exercise list
    ├── bodyweight/  Body weight log
    ├── settings/    Settings (kg / lb, language)
    └── detail/      Exercise detail: Workout, Progress (chart) and History tabs
```

## Security

- **No data leaves the device** except through Android backup. The only network traffic is the update check: an anonymous HTTPS request to the GitHub API and the APK download.
- **Permissions**: only `INTERNET` and `REQUEST_INSTALL_PACKAGES`, both for self-updates.
- **Update integrity** (`update/Updater.kt`): HTTPS only, the APK must come from this repository's release URL, its size is capped and its SHA-256 must match the digest GitHub reports, and its package name and version code must match the release. The checks run again right before every install, including a retry from the banner. Android also rejects any update not signed with the same key as the installed app. The install-result receiver is not exported. Debug builds never self-update.
- **Minimal attack surface**: the only exported component is the launcher activity, which reads no intent data. The release build is not debuggable.
- **SQL injection safe**: every query goes through Room with bound parameters.
- **Input validation** (`domain/Validation.kt`): exercise names have control characters and invisible text-direction overrides (which can disguise how a text reads) stripped and are capped at 50 characters; notes keep line breaks and are capped at 500. Reps are clamped to 0–999 (timed and cardio sets to 6 hours), weight to 0–1000 kg (NaN/∞ rejected), cardio speed, incline, level and distance to sensible ranges, the day mask to 7 bits, body weight to 20–400 kg (rounded to 0.01), machine setups to 300 characters, and unknown exercise types fall back to weight. These limits are enforced in the UI and again in the repository.
- **Imported files are untrusted** (`data/Backup.kt`): files over 10 MB, JSON nested deeper than 32 levels (`domain/JsonGuard.kt`: Android's built-in JSON parser has no depth limit, and a 400 kB file of nested brackets crashed the app) and backups with too many exercises, sessions or sets are refused, every value goes through the same validation, and the import runs in one transaction, so a bad file never leaves half-imported data.
- **Android backup**: explicit rules (`res/xml/data_extraction_rules.xml`, `backup_rules.xml`) limit Android backup and device-to-device transfer to the workout database only, and cloud backups only happen when the device encrypts them end to end.
- **Release hardening**: R8 code shrinking/obfuscation and resource shrinking are enabled.

## Translations

Every user-visible text is written in Spanish and goes through `tr("…")` (`domain/I18n.kt`), which returns the English version from a table when the app is in English. Texts with values use `%s` placeholders: `tr("Versión %s lista para instalar.", version)`. Muscle groups are stored in Spanish and translated when shown, so changing the language never touches the data. `I18nTest` reads the source code and fails if a `tr()` text has no English entry or if a screen text skips `tr()`.
- **Supply chain**: the Gradle wrapper pins `distributionSha256Sum`, so a tampered Gradle distribution is rejected. Every dependency and plugin is checked against the SHA-256 in `gradle/verification-metadata.xml`, so a tampered artifact cannot end up in a signed release (after changing dependencies, regenerate it with `./gradlew --write-verification-metadata sha256 testDebugUnitTest assembleDebug assembleRelease lintRelease`, and keep the Linux `aapt2` entry that CI needs). GitHub Actions are pinned to commit SHAs. Keystores and signing files are git-ignored, and the CI keystore is deleted after each build.

## Data model

- `Exercise`: name, muscle group, `days` (bitmask, bit 0 = day 1 … bit 6 = day 7) `type` (`WEIGHT`, `BODYWEIGHT`, `TIME` or `CARDIO`), `equipment` (an `Equipment` name or empty), `position` (routine order) and `machineSettings`.
- `ExerciseSession`: one per exercise and day (`epochDay`), with an optional `note`.
- `WorkSet`: reps, weight and `done`, ordered by `position` within a session. For timed and cardio exercises `reps` holds seconds; for bodyweight ones `weight` is the added weight. Cardio sets also use `distance`, `speed`, `incline` and `level` (0 = not used).
- `BodyWeight`: kg per day (`epochDay`, unique).

Deleting an exercise cascades to its sessions and sets.

**Migrations** keep existing data: `1 → 2` adds `days`; `2 → 3` adds `note` and `done` (sets logged before v3 are marked as done); `3 → 4` adds the exercise `type` (existing exercises become `WEIGHT`) and the `body_weights` table; `4 → 5` adds equipment, routine order (initially alphabetical) and machine setup per exercise, and the cardio fields per set. Room's exported schemas are committed in `app/schemas/`, and `MigrationTest` (a JVM test, so it runs in CI before every release) builds each old database from its schema, migrates it and checks that the result matches the newest schema and keeps the data. When you change an entity: bump the database version, add a migration to `GymDatabase.ALL_MIGRATIONS` and commit the new schema file.

### Keeping releases safe

Every push to `main` is signed and installed on the phone automatically, so whoever controls the GitHub account controls the app on the phone. Keep two-factor authentication on the GitHub account, and consider protecting `main` (Settings → Branches) so nothing is pushed by mistake.
