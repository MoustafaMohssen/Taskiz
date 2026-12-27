# روتيني — Daily Routine Tracker

An Android app for tracking a daily routine, built with Kotlin and Jetpack Compose.
The interface is Arabic and right-to-left: you open it, you see today, you tick what you did.

The app tracks seven daily items, a step count against a target you choose, and a short note:

| Item | What it means |
| --- | --- |
| التمرين | Trained today |
| المشروع | Worked on the side project |
| المذاكرة | Studied something that moves you forward |
| تقديم شغل | Applied for a job |
| ممنوع أكل غير صحي | Stuck to the "no junk food" rule |
| السكر في الوقت المسموح | Sugar only in the allowed window (after dinner, up to two hours before sleep) |
| صحيان الفجر | Woke up at Fajr |

The two food items are worded as rules on purpose, so a tick always means "I did it right"
across the whole screen.

A day's progress is the share of the seven items ticked. A streak counts consecutive
complete days; an unfinished today does not break it, because the streak runs back from
yesterday until the first incomplete day.

## Screens

- **النهاردة** — today only: progress card, the seven items, steps against the target, note.
- **السجل** — every day recorded so far, newest first, with its percentage.

## Architecture

Single-module MVVM, one-way data flow:

```
ui/          Compose screens + ViewModels (immutable UI state, events in, state out)
domain/      DayEntry, Habit, RoutineCalculator (pure Kotlin, no Android)
data/        Room entities, DAOs, database, repository + mappers
```

- The ViewModel exposes a `StateFlow<TodayUiState>`. The screen sends `TodayEvent` values back.
- `TodayUiState` is a single immutable object, so the screen cannot drift out of sync.
- Ticking an item updates the screen immediately and writes to Room in the background.
- `RoutineCalculator` holds the percentage and streak rules and has no dependencies at all,
  which is why those rules are tested without mocks or an emulator.
- The repository is an interface. `OfflineRoutineRepository` is the Room implementation;
  the tests use `FakeRoutineRepository` in memory.

## Stack

Kotlin 2.0 · Jetpack Compose (Material 3) · MVVM + `ViewModel` · Coroutines and Flow ·
Room (KSP) · Navigation Compose · JUnit 4 + `kotlinx-coroutines-test`

Versions live in `gradle/libs.versions.toml`. `minSdk` 26, `targetSdk` 35, JDK 17.

## Build and run

```bash
git clone <this repo>
cd RoutineTracker
# open in Android Studio (Ladybug or newer) and press Run,
# or from the command line:
./gradlew :app:assembleDebug
```

Android Studio will create `local.properties` with your SDK path on first sync.
The debug APK lands in `app/build/outputs/apk/debug/`.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

- `RoutineCalculatorTest` — percentage rounding, complete vs. partial days, streak rules
  (consecutive days, unfinished today, a missed day breaking the chain, future days ignored).
- `TodayViewModelTest` — loading today, ticking and unticking an item, persistence through the
  repository, steps never going negative, the target being reached, changing the target,
  saving the note, and the streak coming from earlier days.

## Deliberately left for later

The first cut is deliberately narrow. These are the next steps, roughly in order:

1. **Hilt** for dependency injection instead of the manual factory in `AppViewModelProvider`.
2. **Reminders** — `WorkManager` for a Fajr/evening nudge, since the app cannot wake you by itself.
3. **History detail** — tap a day in السجل to edit a past day.
4. **Export** — CSV or a share sheet, so the data is not trapped in the app.
5. **Widget** — a small today widget so ticking does not need the app open.
6. **English strings** — `values-en/`, and letting the layout direction follow the locale
   instead of being pinned to RTL in `MainActivity`.
7. **Instrumented tests** for the Room DAOs and a screenshot test for the today screen.
8. **CI** — a GitHub Actions workflow running `testDebugUnitTest` and `assembleDebug` on every push.
