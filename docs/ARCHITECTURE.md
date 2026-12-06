# Mewori Mimari Notları

## Katmanlar
- **`ui/theme/`**: Tek merkezli `Theme.kt` (`MeworiPalette`, `LocalMeworiColors`, `MeworiTypography`, `MeworiShapes`) ve `AppColorTheme` (Android 12+ Duvar Kağıdı + Android 8–16 için 7 el yapımı açık/koyu Material 3 paleti). İlk açılışta renk sıçramasını önlemek için `ThemePrefsCache` senkron önbelleği kullanılır.
- **`domain/`**: Android bağımsız modeller (`CalendarDay`, `DailyPage`, `ExtraPage`, `TaskItem`, `SpecialDay`, `DiaryEntry`, `DiaryReference`, `AlarmHistoryItem`, `DrawingStroke`, `PlacedSticker`, `VoiceNoteItem`, `MediaAttachment`, `CycleModels`) ve Repository arayüzleri.
- **`data/`**: Room `v16` (`MeworiDatabase`, 15 sıralı migration `MIGRATION_1_2`..`MIGRATION_15_16`), `UserPreferencesDataStore` ve Repository implementasyonları + Hilt modülleri (`LocalStorageModule`, `RepositoryModule`).
- **`core/`**: Tip güvenli Navigation Compose (`MeworiRoute`, `MeworiNavHost`), alarm zamanlama/ön plan servisi (`AlarmScheduler`, `AlarmReceiver`, `AlarmPlaybackService`, `BootCompletedReceiver`), medya kanalı uyumlu ses efektleri (`PageTurnSoundPlayer`, `VoiceNotePlayer`, `VoiceNoteRecorder`), EXIF yön düzeltmeli `LocalPhotoStorage`, SHA-256 doğrulamalı `.mewori` yedekleme (`BackupManager`), warm-up'sız `CustomTabLauncher`, OpenGraph/Twitter `LinkPreviewFetcher`, izin ve pil optimizasyonu yardımcıları.
- **`feature/`**: `calendar`, `dailypage`, `diary`, `upcoming`, `gallery`, `search`, `alarm`, `notifications`, `settings`, `security` ve 4 koyu/AMOLED-tema uyumlu ana ekran widget'ı (`feature/widget/`). 7 paket · 140 vektör çıkartma her iki defterde de ortak GPU hızlandırmalı çıkartma katmanını kullanır.

## Medya ve Ses Ayrımı
- `media_attachments.page_index` ve `voice_notes.page_index`: Günlük kayıtları için `-1`, Defter ana ve ek sayfaları için `>= 0`.
- Tüm uygulama içi ses efektleri ve sesli not oynatmaları `USAGE_MEDIA` (`STREAM_MUSIC`) kanalını kullanır; alarmlar yalnızca `USAGE_ALARM` (`STREAM_ALARM`) kanalından çalar.

## Alarm Güvenilirlik Akışı
1. Görev veya özel gün kaydedildiğinde `AlarmScheduler`, Doze modunu aşan `AlarmManager.setAlarmClock` ile kesin alarm kurar.
2. Saat geldiğinde `AlarmReceiver`, `AlarmPlaybackService` ön plan servisini (`mediaPlayback`) başlatır; tekrarlayan bir özel günün ana günü tetiklendiyse bir sonraki tekrar tarihinin alarmını otomatik olarak yeniden kurar.
3. Servis `USAGE_ALARM` kanalından görev bazlı sesi (veya varsayılan sistem alarmını) çalar, olayı anında `alarm_history` tablosuna yazar ve `AlarmAlertActivity` için tam ekran bildirimi (`setFullScreenIntent`) tetikler.
4. Cihaz yeniden başlatıldığında `BootCompletedReceiver` aktif görev ve özel gün alarmlarını yeniden kurar.
