package com.okanm.folio.docs

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/* ------------------------------------------------------------------
   "Örnek Dosyalarla Dene" — prototipteki samples.ts.
   Laboratuvar tablosundaki değerler elle yazılmadı, ideal gaz yasasından hesaplanır.
   ------------------------------------------------------------------ */

private val tr = Locale.forLanguageTag("tr")
private fun f(n: Double, d: Int = 2) = NumberFormat.getNumberInstance(tr).apply {
    minimumFractionDigits = d
    maximumFractionDigits = d
}.format(n)

private fun labSheet(): DocSheet {
    val r = 8.314
    val n = 0.1
    val v = 1.0
    val noise = listOf(0.004, -0.006, 0.002, 0.007, -0.003, 0.001, -0.005, 0.004)
    val temps = listOf(20, 25, 30, 35, 40, 45, 50, 55)
    val ratios = mutableListOf<Double>()
    val body = temps.mapIndexed { i, c ->
        val t = c + 273.15
        val p = (n * r * t / v) * (1 + noise[i])
        val ratio = p * v / (n * t)
        ratios += ratio
        listOf("D-%02d".format(i + 1), f(c.toDouble(), 1), f(p, 1), f(v), f(n, 3), f(ratio, 3))
    }
    val mean = ratios.average()
    val sd = sqrt(ratios.sumOf { (it - mean) * (it - mean) } / (ratios.size - 1))
    val err = abs(mean - r) / r * 100
    val rows = listOf(listOf("Deney", "Sıcaklık (°C)", "Basınç (kPa)", "Hacim (L)", "n (mol)", "PV/nT (J/mol·K)")) +
        body +
        listOf(
            listOf("Ortalama", f(temps.average(), 1), "—", "—", "—", f(mean, 3)),
            listOf("Std. sapma", "—", "—", "—", "—", f(sd, 3)),
            listOf("Hata (R = 8,314)", "—", "—", "—", "—", "%${f(err, 2)}"),
        )
    return DocSheet("Ölçümler", rows, summaryFrom = body.size + 1)
}

private fun h1(t: String) = DocBlock.H1(t)
private fun h2(t: String) = DocBlock.H2(t)
private fun p(t: String) = DocBlock.P(t)
private fun b(t: String) = DocBlock.Bullet(t)

val SampleDocs: List<ImportedDoc> = listOf(
    ImportedDoc(
        "sample-calc", "Kalkülüs_II_İntegral_ve_Grafikler.pdf", "pdf", DocKind.Pdf, 2_418_304, "09.10.2025", sample = true,
        pages = listOf(
            DocPage(
                listOf(
                    h1("Kalkülüs II — Belirli İntegral ve Alan Hesabı"),
                    p("MAT 152 · Hafta 6 · Doç. Dr. Selin Kaya"),
                    h2("1. Belirli İntegralin Tanımı"),
                    p("Bir f fonksiyonunun [a, b] aralığındaki belirli integrali, aralık n eşit parçaya bölündüğünde oluşan Riemann toplamlarının limiti olarak tanımlanır."),
                    DocBlock.Formula("∫ₐᵇ f(x) dx = lim₍ₙ→∞₎ Σᵢ₌₁ⁿ f(xᵢ*) · Δx", "Tanım 1.1"),
                    p("Burada Δx = (b − a) / n ve xᵢ* her alt aralıktan seçilen örnek noktadır. n büyüdükçe dikdörtgenlerin toplam alanı eğri altındaki alana yaklaşır."),
                    DocBlock.Figure(FigureKey.Riemann, "Şekil 1 · f(x) = x² için n = 6 sağ uç Riemann toplamı"),
                ),
            ),
            DocPage(
                listOf(
                    h2("2. Kalkülüsün Temel Teoremi"),
                    DocBlock.Callout("f, [a, b] üzerinde sürekli ve F′(x) = f(x) ise belirli integral, ilkel fonksiyonun uç noktalardaki değerlerinin farkına eşittir.", "Teorem 2.1", "slate"),
                    DocBlock.Formula("∫ₐᵇ f(x) dx = F(b) − F(a)", "Temel Teorem"),
                    p("Bu teorem türev ile integral arasındaki köprüyü kurar ve alan hesabını ilkel fonksiyon bulma problemine indirger."),
                    b("Süreklilik koşulu sağlanmazsa teorem doğrudan uygulanamaz."),
                    b("F(x) + C ailesindeki her ilkel aynı sonucu verir; sabit C sadeleşir."),
                    DocBlock.Formula("d/dx ∫ₐˣ f(t) dt = f(x)", "Türev biçimi"),
                ),
            ),
            DocPage(
                listOf(
                    h2("3. Eğri Altında Kalan Alan"),
                    p("Örnek: f(x) = x² eğrisi, x ekseni ve x = 1 ile x = 3 doğruları arasında kalan bölgenin alanını bulalım."),
                    DocBlock.Figure(FigureKey.Integral, "Şekil 2 · y = x² altında [1, 3] aralığındaki alan"),
                    DocBlock.Formula("A = ∫₁³ x² dx = [x³ / 3]₁³ = 27/3 − 1/3 = 26/3 ≈ 8,67", "Çözüm"),
                    DocBlock.Callout("Eğri x ekseninin altına indiğinde integral negatif değer verir; geometrik alan için mutlak değer alınmalıdır.", "Dikkat", "ochre"),
                ),
            ),
            DocPage(
                listOf(
                    h2("4. Alıştırmalar"),
                    b("∫₀² (3x² − 2x) dx integralini hesaplayın."),
                    b("y = √x ve y = x eğrileri arasında kalan alanı bulun."),
                    b("∫₁ᵉ (1/x) dx = 1 olduğunu gösterin."),
                    b("f(x) = sin x için [0, π] aralığındaki alanı hesaplayın."),
                    DocBlock.Table(
                        listOf(
                            listOf("Fonksiyon f(x)", "İlkel F(x)"), listOf("xⁿ  (n ≠ −1)", "xⁿ⁺¹ / (n + 1)"),
                            listOf("1 / x", "ln |x|"), listOf("eˣ", "eˣ"), listOf("sin x", "−cos x"), listOf("cos x", "sin x"),
                        ),
                        "Tablo 1 · Temel ilkeller",
                    ),
                ),
            ),
        ),
    ),
    ImportedDoc(
        "sample-ds", "Veri_Yapıları_Hafta_04.pptx", "pptx", DocKind.Slides, 5_204_992, "11.10.2025", sample = true,
        slides = listOf(
            DocSlide(
                "Veri Yapıları · Hafta 4", listOf("Yığın (Stack) ve Kuyruk (Queue)", "BIL 204 · Dr. Mert Arslan"),
                listOf("Geçen haftanın bağlı liste konusunu kısaca hatırlat.", "Bugünün hedefi: LIFO ve FIFO farkını kavratmak."),
                titleLayout = true,
            ),
            DocSlide(
                "Yığın (Stack) · LIFO",
                listOf("Son giren ilk çıkar (Last In, First Out)", "push(x): en üste ekler · O(1)", "pop(): en üstteki elemanı çıkarır · O(1)", "Kullanım: geri al, çağrı yığını"),
                listOf("Tarayıcının geri tuşu örneğini ver.", "Taşma (overflow) durumunu sınıfa sor."), figure = FigureKey.Stack,
            ),
            DocSlide(
                "Kuyruk (Queue) · FIFO",
                listOf("İlk giren ilk çıkar (First In, First Out)", "enqueue(x): sona ekler · O(1)", "dequeue(): baştan çıkarır · O(1)", "Kullanım: yazıcı kuyruğu, BFS"),
                listOf("Dairesel kuyruk uygulamasını tahtada göster."), figure = FigureKey.Queue,
            ),
            DocSlide(
                "Karmaşıklık Karşılaştırması",
                listOf("Dizi tabanlı yığın: rastgele erişim yok", "Bağlı liste: dinamik boyut, ek bellek", "Amortize analiz: dinamik dizi büyütme"),
                listOf("Quiz: BFS için hangi yapı uygundur?", "Ödev 3 teslim tarihi: 21 Ekim."), figure = FigureKey.Complexity,
            ),
        ),
    ),
    ImportedDoc(
        "sample-lab", "Laboratuvar_Ölçüm_Tablosu.xlsx", "xlsx", DocKind.Sheet, 88_064, "12.10.2025", sample = true,
        sheets = listOf(
            labSheet(),
            DocSheet(
                "Kalibrasyon",
                listOf(
                    listOf("Sensör", "Referans", "Okunan", "Sapma"), listOf("Termometre T1", "25,0 °C", "25,2 °C", "+0,2"),
                    listOf("Termometre T2", "50,0 °C", "49,9 °C", "−0,1"), listOf("Manometre M1", "101,3 kPa", "101,1 kPa", "−0,2"),
                    listOf("Hacim ölçer", "1,000 L", "1,002 L", "+0,002"),
                ),
            ),
            DocSheet(
                "Notlar",
                listOf(
                    listOf("Tarih", "Not"), listOf("10.10.2025", "D-04 ölçümünde valf tam kapanmadı, tekrar alındı."),
                    listOf("11.10.2025", "Oda sıcaklığı 22 °C, nem %41."), listOf("12.10.2025", "Sonuçlar ideal gaz yasasıyla uyumlu."),
                ),
            ),
        ),
    ),
    ImportedDoc(
        "sample-req", "Proje_Gereksinim_Analizi.docx", "docx", DocKind.Doc, 350_208, "10.10.2025", sample = true,
        pages = listOf(
            DocPage(
                listOf(
                    h1("Kampüs Etkinlik Uygulaması — Gereksinim Analizi"),
                    p("Sürüm 1.2 · 10 Ekim 2025 · Hazırlayan: Takım Pusula"),
                    h2("1. Amaç ve Kapsam"),
                    p("Bu belge, öğrencilerin kampüsteki etkinlikleri keşfetmesini, kayıt olmasını ve kulüplerin etkinlik yönetimini kolaylaştıracak mobil uygulamanın gereksinimlerini tanımlar."),
                    DocBlock.Callout("İlk sürüm iOS ve Android için yayınlanacak; web yönetim paneli ikinci aşamaya bırakılmıştır.", "Özet", "sage"),
                    h2("2. Paydaşlar"),
                    DocBlock.Table(
                        listOf(
                            listOf("Paydaş", "Beklenti", "Öncelik"), listOf("Öğrenciler", "Etkinlik keşfi, hızlı kayıt", "Yüksek"),
                            listOf("Kulüpler", "Etkinlik yayınlama, katılım takibi", "Yüksek"), listOf("Öğrenci İşleri", "Mekân onayı, raporlama", "Orta"),
                        ),
                    ),
                ),
            ),
            DocPage(
                listOf(
                    h2("3. Fonksiyonel Gereksinimler"),
                    b("FR-01 · Kullanıcı üniversite e-postasıyla giriş yapabilmelidir."),
                    b("FR-02 · Etkinlikler tarih, kategori ve konuma göre filtrelenebilmelidir."),
                    b("FR-03 · Kontenjanlı etkinliklerde bekleme listesi oluşturulmalıdır."),
                    b("FR-04 · Etkinlikten 1 saat önce anlık bildirim gönderilmelidir."),
                    h2("4. Fonksiyonel Olmayan Gereksinimler"),
                    b("NFR-01 · Liste ekranı 3G bağlantıda 2 saniyede açılmalıdır."),
                    b("NFR-02 · KVKK kapsamında kişisel veriler şifrelenmelidir."),
                    DocBlock.Figure(FigureKey.Arch, "Şekil 1 · Önerilen sistem mimarisi"),
                ),
            ),
            DocPage(
                listOf(
                    h2("5. Riskler ve Önlemler"),
                    DocBlock.Callout("Kulüplerin uygulamayı benimsememesi. Önlem: ilk dönem için 5 pilot kulüple ortak tasarım atölyesi.", "Risk", "ochre"),
                    p("Ek olarak mekân rezervasyon sisteminin eski altyapısı entegrasyon gecikmesine yol açabilir; bunun için ara katman servis planlanmıştır."),
                    h2("6. Zaman Planı"),
                    DocBlock.Table(
                        listOf(
                            listOf("Aşama", "Başlangıç", "Bitiş"), listOf("Analiz ve tasarım", "06.10", "24.10"),
                            listOf("MVP geliştirme", "27.10", "05.12"), listOf("Pilot ve test", "08.12", "26.12"),
                        ),
                    ),
                    p("Onay için danışman hocaya 17 Ekim'de sunulacaktır."),
                ),
            ),
        ),
    ),
)
