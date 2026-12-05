# Mewori'ye Katkıda Bulunma Rehberi

Mewori açık kaynaklı ve çevrimdışı öncelikli bir Android uygulamasıdır. Katkıda bulunurken aşağıdaki kurallara dikkat etmeniz projeyi düzenli tutar:

## 1. Yeni Çıkartma Ekleme
1. PNG, WebP veya Vector XML dosyanızı `app/src/main/res/drawable/` klasörüne ekleyin (örn. `sticker_mochi.webp`).
2. `domain/model/StickerModels.kt` içindeki `StickerCatalog.allStickers` listesine tek satırda kaydedin.

## 2. Yeni Yazı Tipi (`.ttf` / `.otf`) Ekleme
- Dosyayı `app/src/main/assets/fonts/` klasörüne bırakmanız yeterlidir. `AssetFontLoader` klasörü otomatik tarar ve metin modunda listeler.

## 3. Yeni Sayfa Şablonu Ekleme
1. `domain/model/PageTemplate.kt` enum'ına yeni şablonu ekleyin.
2. `feature/dailypage/components/NotebookPaperSurface.kt` içindeki `when (template)` bloğunda çizimini tanımlayın.

## 4. Veritabanı (Room) Değişiklikleri
- **Asla** `fallbackToDestructiveMigration()` eklemeyin.
- `MeworiDatabase` sürümünü artırın ve `data/local/db/DatabaseMigrations.kt` içine ilgili `Migration(N, N+1)` nesnesini ekleyip `ALL_MIGRATIONS` dizisine dahil edin.

## 5. Koyu Tema veya Yeni Renk Tokenları
- Tüm renk, tipografi ve köşe yuvarlaklığı değerleri yalnızca `ui/theme/Theme.kt` içinde tutulmalıdır. Ekranlarda sabit hex renk kodu kullanmayın.
