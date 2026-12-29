# Taskiz

An Arabic daily task tracker for Android. Offline, no account, one screen for today.

<p>
  <img src="docs/screenshots/today-light.png" width="230" alt="Today, light">
  <img src="docs/screenshots/today-dark.png" width="230" alt="Today, dark">
  <img src="docs/screenshots/history-month.png" width="230" alt="History, month view">
</p>

## Why I built it

I kept dropping my own habits, and every app I tried either wanted an account or
killed my streak the first day I missed. I also wanted a real project to learn
Compose and Room on instead of another tutorial. This is the app I use every day.

## What it does

- **Your own list.** Add, rename, re-icon, recolour, drag to reorder, delete. The
  starter habits are only suggestions: edit them, accept them, or start empty.
- **A note per task**, shown as one line on the card.
- **Skip days.** A skipped day freezes the streak instead of breaking it, and
  "22 من آخر 30 يوم" sits next to it so one bad day does not define the month.
- **Schedules.** Daily, chosen weekdays, or three times a week. A Monday-only
  task does not make Tuesday look like a failure.
- **One reminder per task.** It fires only if the task is still unchecked and is
  due that day.
- **History** with a month grid, best streak and completion rate.
- **Export and import** to a JSON file. No cloud, no sync.
- Dark mode, Arabic RTL, bundled Arabic font.

## Stack

Kotlin, Jetpack Compose, Material 3, Room, Coroutines and Flow, WorkManager,
Navigation Compose. MVVM with one immutable state object per screen. No DI
framework: the repository is built once in `TaskizApp` and passed by hand.

The rules that actually matter, meaning what is due today, the percentage, the
streak, the skip logic, whether a reminder should fire, and how a month maps to a
grid, all live in `domain/` as pure functions with no Android imports. That is why
they can be tested on the JVM without a device or a database.

## Run it

```
./gradlew assembleDebug
./gradlew installDebug
```

minSdk 26, targetSdk 35, Kotlin 2.0.21, AGP 8.7.3, JDK 17.

## Tests

118 unit tests, plus 20 screens rendered off-device with Paparazzi in both
palettes so the RTL layout and the Arabic font can be checked without an emulator.

```
./gradlew testDebugUnitTest
./gradlew recordPaparazziDebug
```

## Not done, or not verified

- No widgets, no sync, no accounts. Export is the backup.
- Reminder rules are unit tested, but whether a notification actually arrives at
  the right minute with the app closed I have only checked by hand on one phone.
- The database migration 2 to 3 is a single `ALTER TABLE` with no instrumentation
  test.
- Drag-to-reorder has no automated test. It needs a finger.
