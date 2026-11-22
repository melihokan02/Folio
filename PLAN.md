# Folio — Android (Kotlin) Uygulama Planı

Kaynak: `Figma_tasarım/` (Figma Make çıktısı, React + Tailwind web prototipi, ~9.300 satır).
Hedef: Aynı tasarım ve davranışı **Kotlin + Jetpack Compose** ile yerel Android uygulaması olarak yazmak.
Test cihazı: Xiaomi 2201116TG (Redmi Note 11 Pro), Android 13 / API 33, 1080×2400, 440 dpi — emülatör kullanılmayacak.

---

## 1. Tasarımdan çıkan kapsam

| Alan | İçerik |
|---|---|
| **Tasarım dili** | "Warm Linen & Terracotta" (açık) / "Obsidian Studio & Warm Clay" (koyu). Kâğıt hissi, ince çizgiler, gölge yalnızca yüzen katmanlarda. 5 yazı tipi: Plus Jakarta Sans, Newsreader, Caveat, JetBrains Mono, Nunito |
| **Giriş / Profil** | Ad, yaş, okul, bölüm, sınıf, günlük odak hedefi, profil rengi. Profil sayfası, düzenleme, çıkış |
| **Bugün** | Selamlama + kalan görev sayısı, özelleştirilebilir "bento" pano: İlerleme halkası, Sınav geri sayımı, Hızlı eskiz, Öncelikli görevler, Alışkanlık takibi, Hava durumu |
| **Ajanda** | 7 günlük şerit, 08–23 saat çizelgesi, çakışan etkinlikleri şeritlere yerleştirme, planlanmamış görevler çekmecesi, sürükle-bırak ile planlama, etkinlik detayı, "şimdi" çizgisi |
| **Defterler** | Kapaklı defter listesi, defter içi not listesi, eskizler, panoya sabitleme |
| **Not editörü** | Blok tabanlı (başlık, paragraf, madde, not kutusu, formül, şekil, görsel, tablo, slayt), kâğıt tipi (noktalı/kareli/çizgili/Cornell/boş), üstüne serbest çizim (kalem, fosforlu, silgi), yazı tipi seçici, geri al |
| **Odak** | Pomodoro (odak/kısa/uzun mola), dairesel zamanlayıcı, görev bağlama, 4'lü tur göstergesi, ortam sesleri (yağmur, kafe, orman, gürültü — sentezlenmiş), ses düzeyi, oturum geçmişi, bitiş sesi |
| **Hızlı Ekle** | Alt sayfa: Görev / Eskiz / Ders Notu / Belge |
| **Stüdyo** | Kapak, kâğıt şablonu, çıkartma paketleri, pano bileşenlerini aç/kapa, varsayılan yazı tipi |
| **İçe Aktar** | PDF, PPTX, DOCX, XLSX/CSV, görsel. İki yol: (A) okuyucuda aç (sayfalı, slayt, tablo, görsel + zoom), (B) nota dönüştürüp deftere ekle. Örnek dosyalar, son aktarılanlar |

---

## 2. Teknik yaklaşım (önerilen)

- **Dil:** Kotlin 2.x · **UI:** Jetpack Compose + Material 3 (tamamen özel tema; tasarım tokenları birebir)
- **Mimari:** Tek modül, paket bazlı katmanlar (`ui/`, `data/`, `domain/`), MVVM + `StateFlow`, tek yönlü veri akışı
- **Navigasyon:** Navigation Compose (alt sekmeler + tam ekran editör/okuyucu + alt sayfalar)
- **Kalıcılık:** Room (görev, defter, not, eskiz, oturum, içe aktarma kayıtları) + DataStore (tema, yazı tipi, profil, pano ayarları)
- **DI:** Hilt
- **Çizim:** Compose `Canvas` + pointer input (kalem basıncı/stylus desteğiyle)
- **Ses:** `AudioTrack` ile ortam sesi sentezi (web'deki WebAudio mantığının karşılığı)
- **Belge:** PDF → yerleşik `PdfRenderer`; DOCX/PPTX/XLSX → `java.util.zip` + XML ayrıştırma (prototipteki `parseDoc.ts` mantığı taşınır); dosya seçimi SAF ile
- **Yazı tipleri:** `res/font` içine gömülü (çevrimdışı, Türkçe karakter garantili)
- **Build:** Gradle Kotlin DSL + version catalog, minSdk 26, target/compile SDK 36, JDK 21 (Android Studio JBR)

---

## 3. Adım adım yol haritası

Her adımın sonunda: derleme → cihaza kurulum → birlikte kontrol → (varsa) senin değişikliklerin → sonraki adım.

| # | Adım | Çıktı / Kontrol noktası |
|---|---|---|
| **0** | **Proje iskeleti** — Gradle, bağımlılıklar, paket yapısı, uygulama ikonu yer tutucu | Boş uygulama cihazda açılıyor |
| **1** | **Tasarım sistemi** — renk tokenları (açık/koyu), tipografi, kâğıt desenleri, temel bileşenler (Card, Eyebrow, IconButton, Pill, InkCheck, Switch, Ring, Avatar, Fab, BottomSheet, Toast, NotebookCover, BottomNav) | Bileşen vitrini ekranı (prototipteki `ComponentsFrame` karşılığı), tema geçişi |
| **2** | **Veri katmanı** — modeller, Room, DataStore, repository'ler, başlangıç (örnek) verileri | Veriler uygulama kapanıp açılınca korunuyor |
| **3** | **Uygulama kabuğu + Giriş/Profil** — alt gezinme, sekmeler, toast, giriş formu + doğrulama, profil sayfası | Giriş → ana ekran akışı |
| **4** | **Bugün ekranı** — başlık, selamlama, bento pano ve 6 bileşen | Pano bileşenleri çalışıyor |
| **5** | **Hızlı Ekle** — görev / eskiz / not formları (belge sekmesi Adım 10'a bağlanır) | Eklenenler ilgili ekranlarda görünüyor |
| **6** | **Ajanda** — gün şeridi, saat çizelgesi, şerit yerleşimi, çekmece, sürükle-bırak, detay | Görev sürükleyip planlama |
| **7** | **Defterler + Not editörü** — liste, kapaklar, blok editör, kâğıt tipleri, çizim katmanı, yazı tipi seçici | Not yazma + üstüne çizim |
| **8** | **Odak** — pomodoro, görev bağlama, ortam sesleri, oturum geçmişi, bitiş bildirimi | Zamanlayıcı arka planda da doğru |
| **9** | **Stüdyo** — kapak, kâğıt, çıkartma, pano, yazı tipi | Özelleştirmeler tüm uygulamaya yansıyor |
| **10** | **İçe Aktar + Belge okuyucu** — dosya seçimi, ayrıştırıcılar, okuyucu, nota dönüştürme, örnek dosyalar | Gerçek bir PDF/DOCX açılıp nota çevriliyor |
| **11** | **Cilalama** — animasyonlar, kenardan kenara görünüm, splash, erişilebilirlik, performans, temel testler, release build | Bitmiş sürüm |

---

## 4. Alınan kararlar

1. **Başlangıç verisi:** İlk açılışta örnek veri yüklenir; Profil sayfasından "örnek verileri sil" ile temizlenebilir.
2. **Tarih:** Gerçek, güncel tarih/saat kullanılır (Türkçe yerel ayar).
3. **Hava durumu:** Şimdilik sahte veri.
4. **İçe aktarma:** Tüm formatlar — PDF, PPTX, DOCX, XLSX, CSV, görsel.
5. **Odak:** Ön plan servisi ile uygulama kapalıyken de devam eder; bitişte bildirim + ses.
6. **Ad / paket:** "Folio", `com.okanm.folio`.
7. **Giriş:** Yalnızca yerel profil (hesap yok).

---

## 5. Durum (22.11.2026)

Tüm adımlar (0–11) tamamlandı ve bağlı cihazda (Redmi Note 11 Pro, Android 13) test edildi.

Plandan bilerek ayrılanlar:
- Renk paleti terrakota yerine "Krem Kâğıt & Mürekkep Mavisi" (kullanıcı isteği).
- Navigation Compose yerine tek ekranlı kabuk + katmanlar (prototipin yapısına daha yakın).
- Gecikmiş görevler Bugün listesinde "gecikti" etiketiyle görünür; ajanda haftalar arası gezinir.
- PDF metni için PdfBox-Android eklendi (Android 13'te yerleşik metin çıkarma yok).

Açık kalanlar / olası sonraki işler:
- Hava durumu örnek veri (gerçek servis kararı bekliyor).
- Çıkartma paketleri yalnızca eklenip kaldırılıyor; notlara çıkartma yapıştırma yok.
- Yayın imzası için kullanıcının kendi anahtar deposu (README › Yayın imzası).
