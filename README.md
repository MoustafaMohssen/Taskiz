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

**History** opens on a month grid: days kept are filled in the accent, partly
kept days at a lighter tint, days off as a grey outline, today ringed, and days
that have not happened yet left blank. Under the grid sit the three numbers that
answer "am I actually consistent": the best streak, this month's completion, and
how many whole days the month holds. Below it, the last seven days as bars, the
consistency number, every day that has something recorded, and the backup card.
A skipped day is drawn in grey with no percentage, because it is a day off and
not a failure.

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

## A reminder that knows the schedule

A task can carry one reminder time. At that time, if the task is still unchecked
and is due that day, the app posts a local notification with the task's name;
tapping it opens the app on today. If the task was ticked earlier, nothing is
posted. A task scheduled for Mondays does not remind on a Tuesday, and a
"three times a week" task stops reminding once its week is met.

The reminder is a `WorkManager` one-time job per task, named after the task, so
scheduling it again replaces it instead of stacking a second one. WorkManager is
used rather than an exact alarm: a reminder does not need the second, it needs no
special permission, and it comes back after a reboot. The whole list is
re-scheduled from the database whenever a task or a day changes, after a reboot
and after an import, so a pending reminder can never drift away from the data.
The notification permission is asked for at the moment the first reminder is set,
not on launch.

## Export, import, and a file that says no

Export writes the whole database (tasks, checks, day entries, settings) as one
JSON file through the system file picker, so the user decides where it goes and
the app never learns the path. Import reads a file back and replaces everything,
after a confirmation that says what is in the file and that there is no undo.

The file carries a schema version. A file from a newer build is refused rather
than read half-way, because it can hold fields this build does not know about and
importing it would silently drop them. An import runs in one transaction: a file
that fails half-way leaves the old data untouched.

## Structure

```
app/src/main/java/com/moustafa/taskiz/
  data/local        Room entities, DAOs, the database and its migrations
  data/repository   RoutineRepository and its offline (Room) implementation
  domain            RoutineCalculator (pure rules), schedules, and the models
  ui/today          Today screen, UI state, ViewModel, events
  ui/history        History screen, month grid, UI state, ViewModel
  ui/backup         The backup card and the import confirmation
  reminders         Notification channel, WorkManager scheduling, boot receiver
  data/backup       The JSON backup format and its schema version
  ui/task           The task editor sheet
  ui/onboarding     The first-run starter suggestions
  ui/components     TaskCard, ProgressRing, StreakChip, WeekChart, ProgressBar
  ui/theme          Colours, the bundled Arabic typeface, Material 3 theme
```

The ViewModels hold one immutable state object each, the screens draw it, and
every rule (which tasks are due, the percent of a day, the streak, the
consistency number, the greeting) lives in `RoutineCalculator`, and the phase two
rules sit next to it: `ReminderRules` (whether a reminder should fire, and when
it should next) and `MonthCalendar` (how a month maps to a grid). All three are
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
- **WorkManager** (`androidx.work:work-runtime-ktx`): the reminder scheduler. It
  is the one runtime dependency phase two added; notifications themselves come
  from the platform and AndroidX core.
- **org.json** (test only): `android.jar` only stubs the JSON classes, so the JVM
  tests need a real implementation to read the backup format the app writes.
- **IBM Plex Sans Arabic**, bundled as font resources under SIL Open Font
  License 1.1 (see `res/raw/ibm_plex_sans_arabic_ofl.txt`). The system Arabic
  fallback differs on every phone; this keeps the type identical everywhere.

No dependency injection framework: the repository is constructed once in
`TaskizApp` and handed to the ViewModels by hand.

## Deliberately not built yet

- Home-screen widgets, per-habit statistics, and prayer-time anchors.
- Sync and accounts. The app is local only; export is the honest answer to
  backup before there is a server.

## What is not verified

Notifications cannot be checked off-device. The rule that decides whether a
reminder fires is tested on the JVM, the scheduling and the notification code are
ordinary Android code, but whether the notification actually appears on a phone,
at the right minute, with the app closed, has to be seen on a device. The
database migration from version 2 to 3 (the reminder column) is a single
`ALTER TABLE`, and it is not covered by an instrumentation test either.
