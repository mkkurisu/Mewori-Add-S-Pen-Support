# Mewori

<p align="center">
  <img src="docs/assets/mewori_logo.png" alt="Mewori" width="144" />
</p>

An offline Android planner and notebook with a warm pastel look. No accounts, no cloud sync, no tracking — everything stays in a local database on your phone.

Available in **Turkish**, **English**, and **German** (follows your device language automatically).

## What it does
- Monthly calendar with today highlight, activity dots, and upcoming special days.
- Daily ruled notebook page with checkboxes, free-form text notes, and custom `.ttf` fonts (`assets/fonts/`).
- Exact alarms (`setAlarmClock`) with lock-screen full-screen alerts, per-task ringtones or local audio files, reboot rescheduling, and a missed/past alarms log.
- Recurring special days with custom labels, repeat rules (one-time, daily, weekly, monthly, yearly), and countdown reminders.
- 5 page templates, gallery/camera background photos, quick voice notes, stickers (drag, pinch-zoom, rotate), and a drawing canvas (pen, pencil, highlighter, eraser, undo/redo).
- Automatic light and dark theme based on system settings.

## Stack
Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, Coroutines/Flow.  
Targets Android 8.0+ (`minSdk 26`, `targetSdk 36`).

## Build
```bash
./gradlew assembleDebug
```

To publish an APK on GitHub Releases, trigger **Actions → Build & Publish APK Release → Run workflow** manually with a `version_name` and `version_code`.

## License
Apache 2.0 — see [LICENSE](LICENSE).
