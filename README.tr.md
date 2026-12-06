<p align="center">
  <img src="docs/assets/mewori_logo.png" alt="Mewori Logo" width="160" />
</p>

<h1 align="center">Mewori</h1>

<p align="center">
  <a href="README.md">English</a> · <strong>Türkçe</strong> · <a href="README.de.md">Deutsch</a>
</p>

<p align="center">
  Sıcak Material 3 tasarımına sahip, tamamen cihaz içi çalışan kişisel <strong>planlayıcı, hatırlatıcı ve hatıra defteri</strong>.<br />
  Hesap yok, reklam yok, bulut yok, takip yok — tüm planların, alarmların ve anıların yalnızca kendi cihazında kalır.
</p>

---

## Özellikler

- **Senkronize Planlama & Hatırlatıcı Sistemi:** **Takvim**, **Günlük Ajanda**, **Planlananlar** ve **Ana Ekran Widget'ları** üç net kayıt türüyle tam senkronize çalışır:
  - **Görevler:** Her zaman tiklenebilir (`✓`), kesin alarmlar (`setAlarmClock`), tam ekran alarm uyarısı ve günlük / hafta içi / hafta sonu / özel haftalık günler / aylık / yıllık tekrarlama desteği (gün bazlı bağımsız tamamlama).
  - **Hatırlatmalar:** Kira, fatura, randevu ve rutinler için — ödeyince işaretlemek istersen isteğe bağlı **tik kutusu**, istemezsen yalnızca alarm/bilgi hatırlatıcısı.
  - **Özel Günler & Döngü Takibi:** Doğum günü, yıldönümü ve önemli tarihler için geri sayım (*"X gün kaldı"*) ve önceden hatırlatma; ayrıca isteğe bağlı regl/döngü takibi.
- **Ayrıştırılmış Çift Defter Deneyimi:**
  - **Ajanda Defteri (Günlük Plan):** Çizgili, noktalı, kareli, lavanta ve sakura sayfa şablonları, satıra oturan yazım, serbest çizim tuvali (kalem, kurşun kalem, fosforlu, silgi, geri/ileri al), sesli notlar, Polaroid medya kartları ve 3D sayfa çevirme veya dikey kaydırma.
  - **Hatıra Defteri (Günlük):** 6 farklı ruh hali ve filtreleme, çizgili / noktalı / sade hatıra kağıdı, medya ekleri ve ilgili günleri birbirine bağlayan **çift yönlü bağlı anılar**.
- **7 Paket · 140 Özel Vektör Çıkartma:** Hem Ajanda hem Hatıra Defteri üzerinde sürükle, boyutlandır, döndür, çevir ve kilitle desteğiyle Açık ve AMOLED kağıtlarda net görünen 140 özel vektör çıkartma (*Mewori Kedileri, Anı & Ruh Hali, Ajanda & Washi, Mevsimsel & Sakura, Kafe & Fincanlar, Kurabiye Karakterler, Suratlı Pastalar*).
- **Temalar, Kağıt Tonu & Widget'lar:** Varsayılan **Klasik Defter Kağıdı** veya **Temaya Uyumlu Kağıt** seçeneği; 7 el yapımı tema + Android 12+ Duvar Kağıdı dinamik rengi (Açık, Koyu ve saf siyah AMOLED); 4 tema uyumlu ana ekran widget'ı (**Bugün**, **Planlananlar**, **Günlük & Haftalık Ruh Hali** ve **Döngü Takibi**).
- **Gizlilik, Arama & Doğrulamalı Yedekleme:** Görev, hatırlatma, günlük, medya açıklaması, sesli not ve `#etiket` içinde anlık arama; isteğe bağlı biyometrik/PIN kilit; SHA-256 doğrulamalı yerel `.mewori` yedekleme ve geri yükleme (eski `.zip` yedekleriyle uyumlu).
- **Çoklu Dil Desteği:** Uygulama içi **Türkçe**, **İngilizce** ve **Almanca** desteği.

## Teknik Bilgiler

- **Paket Adı (`applicationId`):** `com.tempestian.mewori`
- **Teknoloji Yığını:** Kotlin, Jetpack Compose, Material 3, Hilt, Room (`v16`), DataStore, Coroutines/Flow — %100 açık kaynak AndroidX kütüphaneleri, sıfır kapalı kaynak SDK veya analitik.
- **Uyumluluk:** Android 8.0+ (`minSdk 26`, `targetSdk 36`).

## Derleme

```bash
./gradlew assembleDebug
```

Birim testlerini çalıştırmak için:

```bash
./gradlew testDebugUnitTest
```

GitHub Releases üzerinde imzalı APK yayınlamak için **Actions → Build & Publish APK Release → Run workflow** iş akışını `version_name` ve `version_code` parametreleriyle manuel tetikleyebilirsiniz.

## Teşekkürler

- Hata geri bildirimleri ve önerileri için **[mkkurisu](https://github.com/mkkurisu)**'ya teşekkürler.
- Çıkartma önerileri ve yaratıcı fikirleri için **Elif ❤️**'e teşekkürler.

## Lisans

Apache 2.0 — detaylar için [LICENSE](LICENSE) dosyasına bakın.
