package com.okanm.folio.docs

/* ------------------------------------------------------------------
   İçe aktarılan belgelerin cihaz içi modeli (prototipteki docTypes.ts).
   Görseller dosya yolu olarak tutulur (uygulamanın iç belleğinde).
   ------------------------------------------------------------------ */

enum class DocKind(val label: String) {
    Pdf("PDF"), Slides("Sunum"), Doc("Word"), Sheet("Tablo"), Image("Görsel"), File("Dosya"),
}

/** Uygulamanın çizebildiği vektör şekiller. */
object FigureKey {
    const val Riemann = "riemann"
    const val Integral = "integral"
    const val Stack = "stack"
    const val Queue = "queue"
    const val Complexity = "complexity"
    const val Arch = "arch"

    val labels = mapOf(
        Riemann to "Riemann toplamı", Integral to "Eğri altı alan", Stack to "Yığın diyagramı",
        Queue to "Kuyruk diyagramı", Complexity to "Karmaşıklık grafiği", Arch to "Mimari diyagram",
    )
}

sealed interface DocBlock {
    data class H1(val text: String) : DocBlock
    data class H2(val text: String) : DocBlock
    data class P(val text: String) : DocBlock
    data class Bullet(val text: String) : DocBlock
    data class Formula(val text: String, val label: String? = null) : DocBlock
    /** [tone]: "ochre", "sage", "slate", "rose", "accent". */
    data class Callout(val text: String, val label: String, val tone: String) : DocBlock
    data class Figure(val figure: String, val caption: String? = null) : DocBlock
    data class Image(val src: String, val caption: String? = null) : DocBlock
    data class Table(val rows: List<List<String>>, val caption: String? = null) : DocBlock
}

/** Sayfa; [image] gerçek PDF'lerde sayfanın görüntüsü (dosya yolu). */
data class DocPage(val blocks: List<DocBlock>, val image: String? = null)

data class DocSlide(
    val title: String,
    val bullets: List<String>,
    val notes: List<String>,
    val figure: String? = null,
    val image: String? = null,
    val titleLayout: Boolean = false,
    /** İlk görselden sonraki görseller (slayttaki sırayla). */
    val images: List<String> = emptyList(),
    /** Slayttaki tablolar (satır × hücre). */
    val tables: List<List<List<String>>> = emptyList(),
)

/** PDF sayfalarının özgün görüntüsü nota ne zaman eklenir. */
enum class PageImages(val label: String) { Auto("Otomatik"), All("Tümü"), None("Hiçbiri") }

/** "Nota Ekle" seçenekleri — kullanıcı neyin aktarılacağını seçer. */
data class ImportOptions(
    val pageImages: PageImages = PageImages.Auto,
    val images: Boolean = true,
    val notes: Boolean = true,
)

data class DocSheet(val name: String, val rows: List<List<String>>, val summaryFrom: Int? = null)

data class DocImage(val src: String, val w: Int, val h: Int)

data class ImportedDoc(
    val id: String,
    val name: String,
    val ext: String,
    val kind: DocKind,
    val size: Long,
    val modified: String? = null,
    val pages: List<DocPage>? = null,
    val slides: List<DocSlide>? = null,
    val sheets: List<DocSheet>? = null,
    val image: DocImage? = null,
    /** Kullanıcıya gösterilecek ayrıştırma notu (ör. kısmi çıkarım). */
    val remark: String? = null,
    val sample: Boolean = false,
)

val FormatList = listOf(".pdf", ".pptx", ".key", ".docx", ".xlsx", ".csv", ".png", ".jpg", ".webp")

fun kindFromExt(ext: String): DocKind = when (ext.lowercase()) {
    "pdf" -> DocKind.Pdf
    "pptx", "pptm", "ppsx", "key", "ppt" -> DocKind.Slides
    "docx", "docm", "dotx", "doc" -> DocKind.Doc
    "xlsx", "xlsm", "xls", "csv", "tsv" -> DocKind.Sheet
    "png", "jpg", "jpeg", "webp", "gif", "heic", "avif" -> DocKind.Image
    else -> DocKind.File
}

fun extOf(name: String) = if ('.' in name) name.substringAfterLast('.').lowercase() else ""
fun baseName(name: String) = name.substringBeforeLast('.').replace('_', ' ')

fun fmtSize(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "${(b / 1024.0).toInt()} KB"
    else -> "%.1f MB".format(b / 1024.0 / 1024.0).replace('.', ',')
}

fun docCount(doc: ImportedDoc): String = when {
    doc.slides != null -> "${doc.slides.size} slayt"
    doc.sheets != null -> "${doc.sheets.size} sayfa · ${doc.sheets.firstOrNull()?.rows?.size ?: 0} satır"
    doc.image != null -> "${doc.image.w}×${doc.image.h}"
    doc.pages != null -> "${doc.pages.size} sayfa"
    else -> "önizleme yok"
}
