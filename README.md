# Taskiz

An Arabic daily task tracker for Android. One screen for today, no account, everything on the phone.

<table>
  <tr>
    <td align="center"><img src="screenshots/today.png" width="230"><br><sub>Today</sub></td>
    <td align="center"><img src="screenshots/streak.png" width="230"><br><sub>Streak</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/calendar.png" width="230"><br><sub>History</sub></td>
    <td align="center"><img src="screenshots/editor.png" width="230"><br><sub>Task editor</sub></td>
  </tr>
</table>

## What it does

Taskiz keeps one list for today. Add a task, give it an icon and a colour, drag it into place, edit or delete it from the card.

Each task has a schedule (every day, chosen weekdays, or three times a week), an optional note shown as one line on the card, and one reminder that fires only if the task is still unchecked and due that day.

Miss a day and the streak freezes instead of resetting, with a line showing how many of the last 30 days you hit. History has a month grid, your best streak and your completion rate.

No server, no sign-up. Tasks live in a local database, and export writes a JSON file you can import on another phone.

## Tests

107 unit tests run on the JVM, and 21 screens render off-device with Paparazzi, so the RTL layout and the Arabic font get checked without an emulator.

## Build

```
./gradlew assembleDebug
./gradlew installDebug
```

Kotlin 2.0.21, AGP 8.7.3, JDK 17, minSdk 26, targetSdk 35.
