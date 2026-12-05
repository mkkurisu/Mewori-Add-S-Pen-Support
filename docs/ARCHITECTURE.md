# Mewori Mimari Notları

## Katmanlar
- **`ui/theme/`**: Tek merkezli `Theme.kt` (`MeworiPalette`, `LocalMeworiColors`, `MeworiTypography`, `MeworiShapes`). İleride koyu tema ekleneceğinde yalnızca `MeworiDarkPalette` + DataStore anahtarı eklenmesi yeterlidir.
- **`domain/`**: Android bağımsız modeller (`CalendarDay`, `DailyPage`, `TaskItem`, `SpecialDay`, `AlarmHistoryItem`, `DrawingStroke`, `PlacedSticker`, `VoiceNoteItem`) ve Repository arayüzleri.
- **`data/`**: Room v5 (`MeworiDatabase`), `DatabaseMigrations`, `UserPreferencesDataStore` ve Repository implementasyonları + Hilt modülleri (`LocalStorageModule`, `RepositoryModule`).
- **`core/`**: Tip güvenli Navigation Compose 2.10 (`MeworiRoute`, `MeworiNavHost`), alarm zamanlama/ön plan servisi (`AlarmScheduler`, `AlarmReceiver`, `AlarmPlaybackService`, `BootCompletedReceiver`), sesli not kaydedici (`VoiceNoteRecorder`), izin ve pil optimizasyonu yardımcıları.
- **`feature/`**: `calendar`, `dailypage`, `alarm`, `notifications`, `settings` ekranları ve ViewModel'leri.

## Alarm Güvenilirlik Akışı
1. Görev veya özel gün kaydedildiğinde `AlarmScheduler`, Doze modunu aşan `AlarmManager.setAlarmClock` ile kesin alarm kurar.
2. Saat geldiğinde `AlarmReceiver`, `AlarmPlaybackService` ön plan servisini (`mediaPlayback`) başlatır.
3. Servis `USAGE_ALARM` kanalından görev bazlı sesi (veya varsayılan sistem alarmını) çalar, olayı anında `alarm_history` tablosuna yazar ve `AlarmAlertActivity` için tam ekran bildirimi (`setFullScreenIntent`) tetikler.
4. Cihaz yeniden başlatıldığında `BootCompletedReceiver` aktif görev ve özel gün alarmlarını yeniden kurar.
