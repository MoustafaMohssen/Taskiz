# Taskiz

An offline daily tracker for one person: your own list of tasks, one note per
task, a streak that survives a day off, and a history you can read at a glance.
Arabic UI, right to left, built with Kotlin and Jetpack Compose.

## What is on screen

**Today** is a single list. A compact header carries the Arabic date, a greeting
for the hour, a small ring with today's count and the streak, so five tasks fit
above the fold. Each task is one card: its own icon and colour, its name, one
meta line (the note if it has one, otherwise its schedule) and a check. Ticking
springs the card once and gives a short haptic. When every task due today is
done, the small ring is replaced by the large one, which pulses once, and the
list stays where it was.

**History** shows the last seven days as bars, the consistency number, and every
day that has something recorded. A skipped day is drawn in grey with no
percentage, because it is a day off and not a failure.

## The list belongs to the user

Nothing about the list is fixed. A task can be added, renamed, given any of the
twenty icons and six colours, scheduled, noted, deleted and dragged into a new
order. Deleting is undone from a snackbar rather than confirmed in a dialog.

The seven habits the app started with (exercise, project, study, job
applications, no unhealthy food, sugar in its window, waking for Fajr) are
offered once, on first run, as editable suggestions with "add all" and "start
empty". After that they are ordinary rows in the database. Skipping the screen
leaves an empty state that offers the same seven plus three quick-add chips.

## A day off does not break the chain

A day can be marked as skipped. A skipped day freezes the streak instead of
breaking it, and it is taken out of the consistency window, so "22 من آخر 30 يوم"
counts the days the user was actually expected to show up.

The same idea applies to schedules. A task can be daily, limited to chosen
weekdays, or "three times a week", which stays due until its weekly target is
met. A day is scored against the tasks that are due that day, so a Monday-only
task does not make Tuesday look like a failure.

## Structure

```
app/src/main/java/com/moustafa/taskiz/
  data/local        Room entities, DAOs, the database and its migrations
  data/repository   RoutineRepository and its offline (Room) implementation
  domain            RoutineCalculator (pure rules), schedules, and the models
  ui/today          Today screen, UI state, ViewModel, events
  ui/history        History screen, UI state, ViewModel
  ui/task           The task editor sheet
  ui/onboarding     The first-run starter suggestions
  ui/components     TaskCard, ProgressRing, StreakChip, WeekChart, ProgressBar
  ui/theme          Colours, the bundled Arabic typeface, Material 3 theme
```

The ViewModels hold one immutable state object each, the screens draw it, and
every rule (which tasks are due, the percent of a day, the streak, the
consistency number, the greeting) lives in `RoutineCalculator`, which is a set of
pure functions testable on the JVM with no Android, database or test doubles.

## Build and test

```
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`.
`minSdk` is 26 (Android 8), `targetSdk` 35, Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9,
JDK 17.

The screens are rendered off-device with Paparazzi in Arabic, right to left, in
both palettes:

```
./gradlew recordPaparazziDebug     # writes app/src/test/snapshots/images
./gradlew verifyPaparazziDebug     # fails if a screen changes unexpectedly
```

## Dependencies worth naming

Everything else is AndroidX and Room. Two additions beyond the standard set:

- **Paparazzi** (test only): renders the screens on the JVM so layout, RTL and
  the Arabic font can be checked without an emulator. It never ships in the APK.
- **IBM Plex Sans Arabic**, bundled as font resources under SIL Open Font
  License 1.1 (see `res/raw/ibm_plex_sans_arabic_ofl.txt`). The system Arabic
  fallback differs on every phone; this keeps the type identical everywhere.

No dependency injection framework: the repository is constructed once in
`TaskizApp` and handed to the ViewModels by hand.

## Deliberately not built yet

- Reminders and notifications. The schema already stores a schedule per task, so
  a reminder is a field and a `WorkManager` job, not a redesign.
- A month heat calendar, export and import, home-screen widgets, per-habit
  statistics, and prayer-time anchors.
- Sync and accounts. The app is local only; export is the honest answer to
  backup before there is a server.
