# Mewori

<p align="center">
  <img src="docs/assets/mewori_logo.png" alt="Mewori" width="144" />
</p>

A local-first Android planner, notebook, and diary with a warm pastel Material 3 look. No accounts, no cloud sync, no tracking — your notes, drawings, photos, videos, voice notes, and memories stay on your device.

Available in **Turkish**, **English**, and **German** (with in-app language, light/dark/system theme, and color palette switching).

## What it does
- **Calendar & Mood Map:** Monthly calendar with activity dots, color-coded daily moods, planned event highlights, custom reminder colors, and optional period/cycle tracking.
- **Multi-Page Daily Planner:** Ruled, dotted, grid, lavender, and sakura pages with baseline-aligned typing, tasks, exact alarms (`setAlarmClock`) and full-screen alerts, voice notes, Polaroid-framed photos & videos (with EXIF orientation support and press-and-hold quick peek), link preview cards, stickers (drag, pinch, rotate, flip, resize), and a drawing canvas (pen, pencil, highlighter, whole-stroke eraser, undo/redo). Choose between 3D horizontal page flip or vertical scroll with media-volume-controlled sound effects.
- **Dedicated Diary Tab & Connected Memories:** Calm chronological memory feed with 6 moods, mood filtering, distraction-free journal editor with separate media & voice notes, and **bidirectional diary references (backlinks)** to link related days and follow-up memories.
- **Media Gallery & Press-and-Hold Peek:** Central Media & Memories gallery for all photos, videos, and voice notes across Diary and Notebook, plus Instagram-style press-and-hold quick preview for photos, looping video clips, and voice notes.
- **Planned & Upcoming Hub:** Manage one-time or repeating reminders (daily, weekly, monthly, yearly — with automatic re-scheduling) and optional cycle tracking with cycle day, phase, and estimated dates.
- **Search, Themes, Security, Backup & Dark-Aware Widgets:** Instant filtered search across diary entries, notes, tasks, planned events, photo/video captions, voice notes, and `#tags`; unified Material 3 color palettes (Wallpaper on Android 12+ and 7 handcrafted light/dark palettes on Android 8–16); optional biometric/PIN lock; full local `.zip` backup & restore; and 4 dark-theme-aware home-screen widgets (**Today**, **Planned**, **Diary & Weekly Mood**, and **Cycle Tracker**).

## Stack
Kotlin, Jetpack Compose, Material 3, Hilt, Room (`v13`), DataStore, Coroutines/Flow.  
Targets Android 8.0+ (`minSdk 26`, `targetSdk 36`).

## Build
```bash
./gradlew assembleDebug
```

To publish an APK on GitHub Releases, trigger **Actions → Build & Publish APK Release → Run workflow** manually with a `version_name` and `version_code`.

## License
Apache 2.0 — see [LICENSE](LICENSE).
