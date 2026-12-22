package com.okanm.folio.docs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.okanm.folio.data.newId
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max

/**
 * Belge ayrıştırıcı — tamamen cihazda çalışır, hiçbir şey yüklenmez (prototipteki parseDoc.ts).
 * Çıkarılan görseller ve PDF sayfa görüntüleri uygulamanın iç belleğine
 * (hesabın `imports/<belge>/` klasörüne) yazılır; notlar bu dosyalara yol ile başvurur.
 */
@Singleton
class DocParser @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accounts: com.okanm.folio.data.account.AccountStore,
) {
    private val tr = Locale.forLanguageTag("tr")

    suspend fun parse(uri: Uri): ImportedDoc = withContext(Dispatchers.IO) {
        val (name, size) = meta(uri)
        val ext = extOf(name).ifEmpty { context.contentResolver.getType(uri)?.substringAfter('/') ?: "" }
        val kind = kindFromExt(ext)
        val id = newId()
        val dir = File(accounts.importsDir(), id).apply { mkdirs() }
        val base = ImportedDoc(
            id, name, ext, kind, size,
            modified = DateTimeFormatter.ofPattern("dd.MM.yyyy", tr).format(Instant.now().atZone(ZoneId.systemDefault())),
        )
        fun fallback(remark: String) = base.copy(
            pages = listOf(DocPage(listOf(DocBlock.H1(name), DocBlock.P(remark)))), remark = remark,
        )
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("okunamadı")
            when {
                kind == DocKind.Image -> {
                    val f = File(dir, "image.$ext").apply { writeBytes(bytes) }
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                    base.copy(image = DocImage(f.absolutePath, o.outWidth, o.outHeight))
                }
                ext == "csv" || ext == "tsv" -> {
                    val rows = parseCsv(Ooxml.decodeText(bytes))
                    base.copy(sheets = listOf(DocSheet(baseName(name), rows)))
                }
                kind == DocKind.Pdf -> runCatching {
                    val (pages, remark) = parsePdf(bytes, dir)
                    base.copy(pages = pages, remark = remark)
                }.getOrElse { fallback("Bu PDF çözümlenemedi (şifreli ya da bozuk olabilir).") }
                ext == "key" -> {
                    val zip = unzip(bytes)
                    val preview = listOf("preview.jpg", "QuickLook/Thumbnail.jpg", "preview-web.jpg").firstOrNull { it in zip }
                    if (preview == null) {
                        fallback("Keynote içeriği cihazda okunamıyor; dosya bilgileri aktarıldı.")
                    } else {
                        val f = File(dir, "keynote.jpg").apply { writeBytes(zip.getValue(preview)) }
                        base.copy(
                            slides = listOf(DocSlide(baseName(name), emptyList(), emptyList(), image = f.absolutePath)),
                            remark = "Keynote yalnızca kapak önizlemesiyle açılabildi.",
                        )
                    }
                }
                ext in setOf("docx", "docm", "dotx") -> unzip(bytes).let { z -> base.copy(pages = Ooxml.docx(z, sink(z, dir))) }
                ext in setOf("pptx", "pptm", "ppsx") -> unzip(bytes).let { z ->
                    val r = Ooxml.pptx(z, sink(z, dir))
                    base.copy(slides = r.slides, remark = r.remark)
                }
                ext in setOf("xlsx", "xlsm") -> {
                    val r = Ooxml.xlsx(unzip(bytes))
                    if (r.sheets.isEmpty()) fallback("Tabloda aktarılacak dolu hücre bulunamadı.")
                    else base.copy(sheets = r.sheets, remark = r.remark)
                }
                ext in setOf("doc", "ppt", "xls") -> fallback("Eski Office biçimi (.$ext) cihazda okunamıyor; dosyayı .${ext}x olarak kaydedip yeniden dene.")
                else -> fallback("Bu dosya türü önizlenemiyor; dosya bilgileri gösteriliyor.")
            }
        } catch (_: Throwable) {
            fallback("Dosya okunurken bir sorun oluştu; yalnızca dosya bilgileri aktarılabilir.")
        }
    }

    private fun meta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment ?: "belge"
        var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { name = it }
                if (!c.isNull(1)) size = c.getLong(1)
            }
        }
        return name to size
    }

    /* ---------- Zip ---------- */

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = HashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (!e.isDirectory) {
                    val data = z.readBytes()
                    total += data.size
                    if (total > 300L * 1024 * 1024) error("arşiv çok büyük")
                    out[e.name.removePrefix("/")] = data
                }
            }
        }
        return out
    }

    /**
     * Arşivdeki görseli hesabın içe aktarma klasörüne yazar. Çizilemeyen biçimler (emf, wmf, tiff…)
     * ve simge boyutundaki süsler (madde imleri, ayraçlar) atlanır.
     */
    private fun sink(zip: Map<String, ByteArray>, dir: File) = ImageSink { target ->
        val data = zip[target] ?: return@ImageSink null
        val ext = target.substringAfterLast('.', "").lowercase()
        if (ext !in setOf("png", "jpg", "jpeg", "gif", "bmp", "webp")) return@ImageSink null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, o)
        if (o.outWidth < 48 || o.outHeight < 48) return@ImageSink null
        val f = File(dir, "${newId().take(8)}-${target.substringAfterLast('/')}")
        f.writeBytes(data)
        f.absolutePath
    }

    /* ---------- PDF ---------- */

    /** Konumlu metin parçalarından satırları kurar (pdf.js ile aynı yaklaşım). */
    private class LineStripper : PDFTextStripper() {
        val lines = mutableListOf<PdfLine>()
        override fun writeString(text: String, positions: MutableList<TextPosition>) {
            if (text.isBlank() || positions.isEmpty()) return
            val p = positions.first()
            val y = p.yDirAdj
            // PdfBox'ın glif yüksekliği yazı boyutundan küçüktür; satır aralığı kıyası için punto esas alınır.
            val h = max(p.heightDir, p.fontSizeInPt)
            val i = lines.indexOfFirst { abs(it.y - y) < it.h * 0.5f }
            if (i >= 0) {
                val line = lines[i]
                lines[i] = line.copy(text = line.text + (if (line.text.endsWith(" ")) "" else " ") + text)
            } else {
                lines += PdfLine(y, h, text)
            }
        }
    }

    private data class PdfImg(val key: String, val x: PDImageXObject)

    /** Sayfadaki gömülü görseller (form nesnelerinin içindekiler dahil). */
    private fun pageImages(res: PDResources?, depth: Int = 0): List<PdfImg> {
        if (res == null || depth > 2) return emptyList()
        val out = mutableListOf<PdfImg>()
        for (n in res.xObjectNames) {
            when (val x = runCatching { res.getXObject(n) }.getOrNull()) {
                is PDImageXObject -> out += PdfImg("${x.width}x${x.height}:${x.cosObject.length}", x)
                is PDFormXObject -> out += pageImages(x.resources, depth + 1)
                else -> Unit
            }
        }
        return out
    }

    private fun parsePdf(bytes: ByteArray, dir: File): Pair<List<DocPage>, String?> {
        val src = File(dir, "source.pdf").apply { writeBytes(bytes) }
        var total = 0
        // 1) Sayfa görüntüleri — Android'in yerleşik PDF çizicisi.
        val images = mutableListOf<String>()
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                total = r.pageCount
                for (i in 0 until minOf(r.pageCount, MaxPdfPages)) {
                    r.openPage(i).use { page ->
                        val w = minOf(1200, (page.width * 2.0).toInt())
                        val h = (w.toFloat() * page.height / page.width).toInt()
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val f = File(dir, "page-${i + 1}.jpg")
                        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 86, it) }
                        bmp.recycle()
                        images += f.absolutePath
                    }
                }
            }
        }
        // 2) Metin ve gömülü şekiller — PdfBox.
        var lines: List<List<PdfLine>> = List(images.size) { emptyList() }
        val figures = MutableList(images.size) { mutableListOf<String>() }
        runCatching {
            PDFBoxResourceLoader.init(context)
            PDDocument.load(src).use { pdf ->
                val n = minOf(pdf.numberOfPages, images.size)
                lines = (1..n).map { k ->
                    runCatching {
                        val s = LineStripper().apply { sortByPosition = true; startPage = k; endPage = k }
                        s.getText(pdf)
                        s.lines.toList()
                    }.getOrDefault(emptyList())
                }
                // Her sayfada (ya da sayfaların çoğunda) tekrar eden görseller logo/arka plandır → atlanır.
                val perPage = (0 until n).map { i -> runCatching { pageImages(pdf.getPage(i).resources) }.getOrDefault(emptyList()) }
                val seen = HashMap<String, Int>()
                perPage.forEach { list -> list.map { it.key }.toSet().forEach { seen[it] = (seen[it] ?: 0) + 1 } }
                val logoAt = max(3, (n * 0.4).toInt())
                var saved = 0
                perPage.forEachIndexed { i, list ->
                    for (img in list.distinctBy { it.key }) {
                        if (saved >= 80) break
                        val x = img.x
                        if (x.width < 120 || x.height < 80 || x.width * x.height < 24_000) continue
                        if ((seen[img.key] ?: 0) >= logoAt) continue
                        val bmp = runCatching { x.image }.getOrNull() ?: continue
                        val f = File(dir, "fig-${i + 1}-${newId().take(6)}.jpg")
                        runCatching {
                            val flat = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                            android.graphics.Canvas(flat).apply { drawColor(Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
                            f.outputStream().use { flat.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                            flat.recycle()
                        }.onSuccess { figures[i] += f.absolutePath; saved++ }
                        bmp.recycle()
                    }
                }
            }
        }
        val blocks = PdfLayout.blocks(lines)
        val pages = images.mapIndexed { i, img ->
            DocPage(blocks.getOrElse(i) { emptyList() } + figures[i].map { DocBlock.Image(it) }, img)
        }
        val remark = if (total > MaxPdfPages) "Belgenin ilk $MaxPdfPages sayfası aktarıldı (toplam $total)." else null
        return pages to remark
    }

    companion object {
        const val MaxPdfPages = 150
    }
}

/** CSV ayrıştırma: ayraç (; , sekme) ilk satırdan seçilir, tırnaklı alanlar desteklenir. */
fun parseCsv(text: String): List<List<String>> {
    val first = text.lineSequence().firstOrNull().orEmpty()
    val delim = listOf(';', '\t', ',').maxBy { d -> first.count { it == d } }
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var q = false
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        if (q) {
            if (ch == '"' && i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ }
            else if (ch == '"') q = false
            else cell.append(ch)
        } else when (ch) {
            '"' -> q = true
            delim -> { row += cell.toString().trim(); cell.clear() }
            '\n', '\r' -> {
                if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                row += cell.toString().trim(); cell.clear()
                rows += row; row = mutableListOf()
            }
            else -> cell.append(ch)
        }
        i++
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) rows += row + cell.toString().trim()
    val dense = rows.filter { r -> r.any { it.isNotEmpty() } }.take(Ooxml.MaxRows)
    val width = max(1, dense.maxOfOrNull { it.size } ?: 1)
    return dense.map { r -> (0 until width).map { r.getOrElse(it) { "" } } }
}
