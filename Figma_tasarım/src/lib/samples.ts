import type { DocSheet, ImportedDoc } from "./docTypes";

const tr = (n: number, d = 2) =>
  n.toLocaleString("tr-TR", { minimumFractionDigits: d, maximumFractionDigits: d });

/* ---------- Lab sheet: values are computed, not typed ---------- */
function labSheet(): DocSheet {
  const R = 8.314;
  const n = 0.1;
  const V = 1.0;
  const noise = [0.004, -0.006, 0.002, 0.007, -0.003, 0.001, -0.005, 0.004];
  const temps = [20, 25, 30, 35, 40, 45, 50, 55];
  const ratios: number[] = [];
  const body = temps.map((c, i) => {
    const T = c + 273.15;
    const P = ((n * R * T) / V) * (1 + noise[i]);
    const ratio = (P * V) / (n * T);
    ratios.push(ratio);
    return [
      `D-${String(i + 1).padStart(2, "0")}`,
      tr(c, 1),
      tr(P, 1),
      tr(V),
      tr(n, 3),
      tr(ratio, 3),
    ];
  });
  const mean = ratios.reduce((a, b) => a + b, 0) / ratios.length;
  const sd = Math.sqrt(ratios.reduce((a, b) => a + (b - mean) ** 2, 0) / (ratios.length - 1));
  const err = (Math.abs(mean - R) / R) * 100;
  const rows = [
    ["Deney", "Sıcaklık (°C)", "Basınç (kPa)", "Hacim (L)", "n (mol)", "PV/nT (J/mol·K)"],
    ...body,
    [
      "Ortalama",
      tr(temps.reduce((a, b) => a + b, 0) / temps.length, 1),
      "—",
      "—",
      "—",
      tr(mean, 3),
    ],
    ["Std. sapma", "—", "—", "—", "—", tr(sd, 3)],
    ["Hata (R = 8,314)", "—", "—", "—", "—", `%${tr(err, 2)}`],
  ];
  return { name: "Ölçümler", rows, summaryFrom: body.length + 1 };
}

export const SAMPLES: ImportedDoc[] = [
  {
    id: "sample-calc",
    sample: true,
    name: "Kalkülüs_II_İntegral_ve_Grafikler.pdf",
    ext: "pdf",
    kind: "pdf",
    size: 2_418_304,
    modified: "09.10.2025",
    pages: [
      {
        blocks: [
          { t: "h1", text: "Kalkülüs II — Belirli İntegral ve Alan Hesabı" },
          { t: "p", text: "MAT 152 · Hafta 6 · Doç. Dr. Selin Kaya" },
          { t: "h2", text: "1. Belirli İntegralin Tanımı" },
          {
            t: "p",
            text: "Bir f fonksiyonunun [a, b] aralığındaki belirli integrali, aralık n eşit parçaya bölündüğünde oluşan Riemann toplamlarının limiti olarak tanımlanır.",
          },
          { t: "formula", label: "Tanım 1.1", text: "∫ₐᵇ f(x) dx = lim₍ₙ→∞₎ Σᵢ₌₁ⁿ f(xᵢ*) · Δx" },
          {
            t: "p",
            text: "Burada Δx = (b − a) / n ve xᵢ* her alt aralıktan seçilen örnek noktadır. n büyüdükçe dikdörtgenlerin toplam alanı eğri altındaki alana yaklaşır.",
          },
          {
            t: "figure",
            figure: "riemann",
            caption: "Şekil 1 · f(x) = x² için n = 6 sağ uç Riemann toplamı",
          },
        ],
      },
      {
        blocks: [
          { t: "h2", text: "2. Kalkülüsün Temel Teoremi" },
          {
            t: "callout",
            label: "Teorem 2.1",
            tone: "var(--slate)",
            text: "f, [a, b] üzerinde sürekli ve F′(x) = f(x) ise belirli integral, ilkel fonksiyonun uç noktalardaki değerlerinin farkına eşittir.",
          },
          { t: "formula", label: "Temel Teorem", text: "∫ₐᵇ f(x) dx = F(b) − F(a)" },
          {
            t: "p",
            text: "Bu teorem türev ile integral arasındaki köprüyü kurar ve alan hesabını ilkel fonksiyon bulma problemine indirger.",
          },
          { t: "bullet", text: "Süreklilik koşulu sağlanmazsa teorem doğrudan uygulanamaz." },
          {
            t: "bullet",
            text: "F(x) + C ailesindeki her ilkel aynı sonucu verir; sabit C sadeleşir.",
          },
          { t: "formula", label: "Türev biçimi", text: "d/dx ∫ₐˣ f(t) dt = f(x)" },
        ],
      },
      {
        blocks: [
          { t: "h2", text: "3. Eğri Altında Kalan Alan" },
          {
            t: "p",
            text: "Örnek: f(x) = x² eğrisi, x ekseni ve x = 1 ile x = 3 doğruları arasında kalan bölgenin alanını bulalım.",
          },
          {
            t: "figure",
            figure: "integral",
            caption: "Şekil 2 · y = x² altında [1, 3] aralığındaki alan",
          },
          {
            t: "formula",
            label: "Çözüm",
            text: "A = ∫₁³ x² dx = [x³ / 3]₁³ = 27/3 − 1/3 = 26/3 ≈ 8,67",
          },
          {
            t: "callout",
            label: "Dikkat",
            tone: "var(--ochre)",
            text: "Eğri x ekseninin altına indiğinde integral negatif değer verir; geometrik alan için mutlak değer alınmalıdır.",
          },
        ],
      },
      {
        blocks: [
          { t: "h2", text: "4. Alıştırmalar" },
          { t: "bullet", text: "∫₀² (3x² − 2x) dx integralini hesaplayın." },
          { t: "bullet", text: "y = √x ve y = x eğrileri arasında kalan alanı bulun." },
          { t: "bullet", text: "∫₁ᵉ (1/x) dx = 1 olduğunu gösterin." },
          { t: "bullet", text: "f(x) = sin x için [0, π] aralığındaki alanı hesaplayın." },
          {
            t: "table",
            caption: "Tablo 1 · Temel ilkeller",
            rows: [
              ["Fonksiyon f(x)", "İlkel F(x)"],
              ["xⁿ  (n ≠ −1)", "xⁿ⁺¹ / (n + 1)"],
              ["1 / x", "ln |x|"],
              ["eˣ", "eˣ"],
              ["sin x", "−cos x"],
              ["cos x", "sin x"],
            ],
          },
        ],
      },
    ],
  },
  {
    id: "sample-ds",
    sample: true,
    name: "Veri_Yapıları_Hafta_04.pptx",
    ext: "pptx",
    kind: "slides",
    size: 5_204_992,
    modified: "11.10.2025",
    slides: [
      {
        layout: "title",
        title: "Veri Yapıları · Hafta 4",
        bullets: ["Yığın (Stack) ve Kuyruk (Queue)", "BIL 204 · Dr. Mert Arslan"],
        notes: [
          "Geçen haftanın bağlı liste konusunu kısaca hatırlat.",
          "Bugünün hedefi: LIFO ve FIFO farkını kavratmak.",
        ],
      },
      {
        title: "Yığın (Stack) · LIFO",
        bullets: [
          "Son giren ilk çıkar (Last In, First Out)",
          "push(x): en üste ekler · O(1)",
          "pop(): en üstteki elemanı çıkarır · O(1)",
          "Kullanım: geri al, çağrı yığını",
        ],
        figure: "stack",
        notes: ["Tarayıcının geri tuşu örneğini ver.", "Taşma (overflow) durumunu sınıfa sor."],
      },
      {
        title: "Kuyruk (Queue) · FIFO",
        bullets: [
          "İlk giren ilk çıkar (First In, First Out)",
          "enqueue(x): sona ekler · O(1)",
          "dequeue(): baştan çıkarır · O(1)",
          "Kullanım: yazıcı kuyruğu, BFS",
        ],
        figure: "queue",
        notes: ["Dairesel kuyruk uygulamasını tahtada göster."],
      },
      {
        title: "Karmaşıklık Karşılaştırması",
        bullets: [
          "Dizi tabanlı yığın: rastgele erişim yok",
          "Bağlı liste: dinamik boyut, ek bellek",
          "Amortize analiz: dinamik dizi büyütme",
        ],
        figure: "complexity",
        notes: ["Quiz: BFS için hangi yapı uygundur?", "Ödev 3 teslim tarihi: 21 Ekim."],
      },
    ],
  },
  {
    id: "sample-lab",
    sample: true,
    name: "Laboratuvar_Ölçüm_Tablosu.xlsx",
    ext: "xlsx",
    kind: "sheet",
    size: 88_064,
    modified: "12.10.2025",
    sheets: [
      labSheet(),
      {
        name: "Kalibrasyon",
        rows: [
          ["Sensör", "Referans", "Okunan", "Sapma"],
          ["Termometre T1", "25,0 °C", "25,2 °C", "+0,2"],
          ["Termometre T2", "50,0 °C", "49,9 °C", "−0,1"],
          ["Manometre M1", "101,3 kPa", "101,1 kPa", "−0,2"],
          ["Hacim ölçer", "1,000 L", "1,002 L", "+0,002"],
        ],
      },
      {
        name: "Notlar",
        rows: [
          ["Tarih", "Not"],
          ["10.10.2025", "D-04 ölçümünde valf tam kapanmadı, tekrar alındı."],
          ["11.10.2025", "Oda sıcaklığı 22 °C, nem %41."],
          ["12.10.2025", "Sonuçlar ideal gaz yasasıyla uyumlu."],
        ],
      },
    ],
  },
  {
    id: "sample-req",
    sample: true,
    name: "Proje_Gereksinim_Analizi.docx",
    ext: "docx",
    kind: "doc",
    size: 350_208,
    modified: "10.10.2025",
    pages: [
      {
        blocks: [
          { t: "h1", text: "Kampüs Etkinlik Uygulaması — Gereksinim Analizi" },
          { t: "p", text: "Sürüm 1.2 · 10 Ekim 2025 · Hazırlayan: Takım Pusula" },
          { t: "h2", text: "1. Amaç ve Kapsam" },
          {
            t: "p",
            text: "Bu belge, öğrencilerin kampüsteki etkinlikleri keşfetmesini, kayıt olmasını ve kulüplerin etkinlik yönetimini kolaylaştıracak mobil uygulamanın gereksinimlerini tanımlar.",
          },
          {
            t: "callout",
            label: "Özet",
            tone: "var(--sage)",
            text: "İlk sürüm iOS ve Android için yayınlanacak; web yönetim paneli ikinci aşamaya bırakılmıştır.",
          },
          { t: "h2", text: "2. Paydaşlar" },
          {
            t: "table",
            rows: [
              ["Paydaş", "Beklenti", "Öncelik"],
              ["Öğrenciler", "Etkinlik keşfi, hızlı kayıt", "Yüksek"],
              ["Kulüpler", "Etkinlik yayınlama, katılım takibi", "Yüksek"],
              ["Öğrenci İşleri", "Mekân onayı, raporlama", "Orta"],
            ],
          },
        ],
      },
      {
        blocks: [
          { t: "h2", text: "3. Fonksiyonel Gereksinimler" },
          { t: "bullet", text: "FR-01 · Kullanıcı üniversite e-postasıyla giriş yapabilmelidir." },
          {
            t: "bullet",
            text: "FR-02 · Etkinlikler tarih, kategori ve konuma göre filtrelenebilmelidir.",
          },
          {
            t: "bullet",
            text: "FR-03 · Kontenjanlı etkinliklerde bekleme listesi oluşturulmalıdır.",
          },
          { t: "bullet", text: "FR-04 · Etkinlikten 1 saat önce anlık bildirim gönderilmelidir." },
          { t: "h2", text: "4. Fonksiyonel Olmayan Gereksinimler" },
          { t: "bullet", text: "NFR-01 · Liste ekranı 3G bağlantıda 2 saniyede açılmalıdır." },
          { t: "bullet", text: "NFR-02 · KVKK kapsamında kişisel veriler şifrelenmelidir." },
          { t: "figure", figure: "arch", caption: "Şekil 1 · Önerilen sistem mimarisi" },
        ],
      },
      {
        blocks: [
          { t: "h2", text: "5. Riskler ve Önlemler" },
          {
            t: "callout",
            label: "Risk",
            tone: "var(--ochre)",
            text: "Kulüplerin uygulamayı benimsememesi. Önlem: ilk dönem için 5 pilot kulüple ortak tasarım atölyesi.",
          },
          {
            t: "p",
            text: "Ek olarak mekân rezervasyon sisteminin eski altyapısı entegrasyon gecikmesine yol açabilir; bunun için ara katman servis planlanmıştır.",
          },
          { t: "h2", text: "6. Zaman Planı" },
          {
            t: "table",
            rows: [
              ["Aşama", "Başlangıç", "Bitiş"],
              ["Analiz ve tasarım", "06.10", "24.10"],
              ["MVP geliştirme", "27.10", "05.12"],
              ["Pilot ve test", "08.12", "26.12"],
            ],
          },
          { t: "p", text: "Onay için danışman hocaya 17 Ekim'de sunulacaktır." },
        ],
      },
    ],
  },
];
