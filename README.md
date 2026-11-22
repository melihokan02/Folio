# Folio — Planlayıcı ve Not Defteri (Android)

Üniversite öğrencileri için Türkçe, çevrimdışı çalışan planlayıcı ve not uygulaması.
Tasarım kaynağı: `Figma_tasarım/` (Figma Make prototipi). Uygulama Kotlin + Jetpack Compose ile yazıldı.

## Özellikler

| Sekme | İçerik |
|---|---|
| **Bugün** | Selamlama, özelleştirilebilir pano: ilerleme halkası, sınav geri sayımı, hızlı eskiz, öncelikli görevler, alışkanlıklar, hava durumu (örnek veri) |
| **Ajanda** | Haftalık şerit, 08–23 saat çizelgesi, çakışan blokları şeritleme, planlanmamış görevleri sürükle-bırak, detay ve zaman kaydırma |
| **Defterler** | Kapaklı defterler, blok tabanlı not düzenleyici (başlık, madde, not kutusu, formül, tablo, görsel, slayt), kalem/fosforlu/silgi, kâğıt ve yazı tipi |
| **Odak** | Pomodoro (uygulama kapalıyken de sayar, bildirimli), ortam sesleri, görev bağlama, oturum geçmişi |
| **İçe Aktar** | PDF, PPTX, Keynote önizlemesi, DOCX, XLSX, CSV ve görseller; okuyucu ya da düzenlenebilir nota dönüştürme |

Ayrıca: yerel profil, Hızlı Ekle, Şablon Stüdyosu, açık/koyu tema, örnek veriler (Profil'den silinebilir).

## Teknik yapı

- Kotlin 2.3 · Compose (BOM 2026.11) · Material 3 (özel tema) · minSdk 26, target 37
- Hilt (DI) · Room (görev, etkinlik, defter, not, eskiz, oturum, alışkanlık, içe aktarma) · DataStore (ayarlar)
- PDF: `PdfRenderer` (sayfa görüntüsü) + PdfBox-Android (metin) — her şey cihazda işlenir
- Paketler: `data/` (Room, repository, ayarlar, örnek veri) · `domain/model/` · `docs/` (ayrıştırıcı, dönüştürücü) ·
  `focus/` (zamanlayıcı, servis, ses) · `ui/` (tema, bileşenler, ekranlar, kabuk)

## Derleme

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:installDebug        # hata ayıklama sürümünü bağlı cihaza kur
.\gradlew.bat :app:testDebugUnitTest   # birim testleri
.\gradlew.bat :app:assembleRelease     # küçültülmüş yayın sürümü (app/build/outputs/apk/release)
```

### Yayın imzası

Proje kökünde `keystore.properties` yoksa yayın sürümü **hata ayıklama anahtarıyla** imzalanır
(yalnızca cihazda denemek için; Play Store'a yüklenemez). Kendi anahtarınla imzalamak için:

1. Android Studio → *Build › Generate Signed App Bundle/APK* ile bir anahtar deposu (`.jks`) oluştur.
2. Proje köküne `keystore.properties` ekle (git'e girmez):

```properties
storeFile=folio-upload.jks
storePassword=...
keyAlias=folio
keyPassword=...
```

## Yardımcı araçlar

- `tools/gen_lucide.py` — `tools/lucide/` altındaki Lucide SVG'lerinden `ui/icons/Lucide.kt` üretir.
