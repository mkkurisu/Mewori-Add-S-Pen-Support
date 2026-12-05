# Mewori

<p align="center">
  <img src="docs/assets/mewori_logo.png" alt="Mewori" width="144" />
</p>

A local-first Android planner, notebook, and diary with a warm pastel look. No accounts, no cloud sync, no tracking — your notes, drawings, photos, and memories stay on your device.

Available in **Turkish**, **English**, and **German** (with in-app language and theme switching).

## What it does
- **Calendar & Mood Map:** Monthly calendar with activity dots, color-coded daily moods, planned event highlights, and optional period/cycle tracking.
- **Multi-Page Daily Planner:** Ruled/dotted/grid/pastel pages with tasks, exact alarms (`setAlarmClock`) and full-screen alerts, voice notes, Polaroid-framed photos & videos, link preview cards, stickers (drag, pinch, rotate, flip, resize), and a drawing canvas (pen, pencil, highlighter, whole-stroke eraser, undo/redo). Choose between 3D horizontal page flip or vertical scroll with a soft paper-rustle sound.
- **Dedicated Diary Tab:** Calm chronological memory feed with 6 moods, mood filtering, and a distraction-free journal editor synced with the calendar mood map.
- **Planned & Upcoming Hub:** Manage one-time or repeating reminders (daily, weekly, monthly, yearly) and optional cycle tracking with cycle day, phase, and estimated dates.
- **Search, Security, Backup & Widget:** Instant search across notes, diary entries, tasks, events, and `#tags`; optional fingerprint/PIN notebook lock; full local `.zip` backup & restore; and a pastel **Mewori Today** home-screen widget.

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
