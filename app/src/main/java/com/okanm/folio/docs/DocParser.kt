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
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.max

/**
 * Belge ayrıştırıcı — tamamen cihazda çalışır, hiçbir şey yüklenmez (prototipteki parseDoc.ts).
 * Çıkarılan görseller ve PDF sayfa görüntüleri uygulamanın iç belleğine
 * (`files/imports/<belge>/`) yazılır; notlar bu dosyalara yol ile başvurur.
 */
@Singleton
class DocParser @Inject constructor(@ApplicationContext private val context: Context) {
    private val tr = Locale.forLanguageTag("tr")

    suspend fun parse(uri: Uri): ImportedDoc = withContext(Dispatchers.IO) {
        val (name, size) = meta(uri)
        val ext = extOf(name).ifEmpty { context.contentResolver.getType(uri)?.substringAfter('/') ?: "" }
        val kind = kindFromExt(ext)
        val id = newId()
        val dir = File(context.filesDir, "imports/$id").apply { mkdirs() }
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
                ext == "csv" -> base.copy(sheets = listOf(DocSheet(baseName(name), parseCsv(bytes.toString(Charsets.UTF_8)))))
                kind == DocKind.Pdf -> runCatching { base.copy(pages = parsePdf(bytes, dir)) }
                    .getOrElse { fallback("Bu PDF çözümlenemedi (şifreli ya da bozuk olabilir).") }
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
                ext == "docx" -> base.copy(pages = parseDocx(unzip(bytes), dir))
                ext == "pptx" -> base.copy(slides = parsePptx(unzip(bytes), dir))
                ext == "xlsx" -> base.copy(sheets = parseXlsx(unzip(bytes)))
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

    /* ---------- Zip + XML yardımcıları ---------- */

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = HashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (!e.isDirectory) {
                    val data = z.readBytes()
                    total += data.size
                    if (total > 200L * 1024 * 1024) error("arşiv çok büyük")
                    out[e.name.removePrefix("/")] = data
                }
            }
        }
        return out
    }

    private fun xml(bytes: ByteArray?): Document? = bytes?.let {
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(ByteArrayInputStream(it))
    }

    private fun Node.all(local: String): List<Element> {
        val list = when (this) {
            is Document -> getElementsByTagNameNS("*", local)
            is Element -> getElementsByTagNameNS("*", local)
            else -> return emptyList()
        }
        return (0 until list.length).map { list.item(it) as Element }
    }

    private fun Element.children(): List<Element> =
        (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

    private fun Element.attr(qname: String): String = getAttribute(qname) ?: ""
    private fun Node.text(): String = all("t").joinToString("") { it.textContent ?: "" }

    private fun resolvePath(base: String, target: String): String {
        if (target.startsWith("/")) return target.removePrefix("/")
        val parts = base.split('/').dropLast(1).toMutableList()
        for (seg in target.split('/')) when (seg) {
            ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
            ".", "" -> Unit
            else -> parts += seg
        }
        return parts.joinToString("/")
    }

    private data class Rel(val target: String, val type: String)

    private fun rels(zip: Map<String, ByteArray>, path: String): Map<String, Rel> {
        val dir = path.substringBeforeLast('/', "")
        val file = path.substringAfterLast('/')
        val doc = xml(zip["$dir/_rels/$file.rels"]) ?: return emptyMap()
        return doc.all("Relationship").associate { it.attr("Id") to Rel(resolvePath(path, it.attr("Target")), it.attr("Type")) }
    }

    private fun saveImage(zip: Map<String, ByteArray>, target: String?, dir: File): String? {
        val data = target?.let { zip[it] } ?: return null
        val f = File(dir, "${newId().take(8)}-${target.substringAfterLast('/')}")
        f.writeBytes(data)
        return f.absolutePath
    }

    /* ---------- DOCX ---------- */

    private fun parseDocx(zip: Map<String, ByteArray>, dir: File): List<DocPage> {
        val path = "word/document.xml"
        val doc = xml(zip[path]) ?: error("document.xml yok")
        val relMap = rels(zip, path)
        val body = doc.all("body").firstOrNull() ?: return emptyList()
        val pages = mutableListOf(mutableListOf<DocBlock>())
        var sawTitle = false
        for (node in body.children()) {
            val cur = pages.last()
            if (node.localName == "tbl") {
                val rows = node.all("tr").map { tr -> tr.all("tc").map { it.text().trim() } }
                if (rows.isNotEmpty()) cur += DocBlock.Table(rows)
                continue
            }
            if (node.localName != "p") continue
            if (node.all("br").any { it.attr("w:type") == "page" }) pages.add(mutableListOf())
            for (blip in node.all("blip")) {
                saveImage(zip, relMap[blip.attr("r:embed")]?.target, dir)?.let { pages.last() += DocBlock.Image(it) }
            }
            val text = node.text().trim()
            if (text.isEmpty()) continue
            val style = node.all("pStyle").firstOrNull()?.attr("w:val") ?: ""
            val list = node.all("numPr").isNotEmpty() || style.contains("List", true)
            val target = pages.last()
            when {
                Regex("^(Title|Heading1|Başlık1)$", RegexOption.IGNORE_CASE).matches(style) ||
                    (style.startsWith("Heading", true) && !sawTitle && style.endsWith("1")) -> {
                    target += if (sawTitle) DocBlock.H2(text) else DocBlock.H1(text)
                    sawTitle = true
                }
                Regex("^(Heading|Başlık)\\d", RegexOption.IGNORE_CASE).containsMatchIn(style) || style.equals("Subtitle", true) -> target += DocBlock.H2(text)
                list -> target += DocBlock.Bullet(text)
                else -> target += DocBlock.P(text)
            }
        }
        // Sayfa sonu olmayan belgeler uzunluğa göre sayfalanır.
        val flat = pages.filter { it.isNotEmpty() }
        val paged = if (flat.size > 1) flat else (flat.firstOrNull() ?: emptyList()).chunked(14).ifEmpty { listOf(emptyList()) }
        return paged.map { DocPage(it) }
    }

    /* ---------- PPTX ---------- */

    private fun parsePptx(zip: Map<String, ByteArray>, dir: File): List<DocSlide> {
        val slidePaths = zip.keys.filter { Regex("^ppt/slides/slide\\d+\\.xml$").matches(it) }
            .sortedBy { Regex("\\d+").findAll(it).last().value.toInt() }
        val slides = mutableListOf<DocSlide>()
        for (path in slidePaths) {
            val doc = xml(zip[path]) ?: continue
            val relMap = rels(zip, path)
            var title = ""
            val bullets = mutableListOf<String>()
            for (sp in doc.all("sp")) {
                val ph = sp.all("ph").firstOrNull()?.attr("type") ?: ""
                val paras = sp.all("p").map { it.text().trim() }.filter { it.isNotEmpty() }
                if (paras.isEmpty()) continue
                if (title.isEmpty() && (ph == "title" || ph == "ctrTitle")) title = paras.joinToString(" ")
                else if (ph != "sldNum" && ph != "dt" && ph != "ftr") bullets += paras
            }
            if (title.isEmpty() && bullets.isNotEmpty()) title = bullets.removeAt(0)
            val image = doc.all("blip").firstOrNull()?.let { saveImage(zip, relMap[it.attr("r:embed")]?.target, dir) }
            val notes = mutableListOf<String>()
            relMap.values.firstOrNull { it.type.endsWith("/notesSlide") }?.let { r ->
                xml(zip[r.target])?.all("sp")?.forEach { sp ->
                    if ((sp.all("ph").firstOrNull()?.attr("type") ?: "") == "body") {
                        notes += sp.all("p").map { it.text().trim() }.filter { it.isNotEmpty() }
                    }
                }
            }
            slides += DocSlide(
                title.ifEmpty { "Slayt ${slides.size + 1}" }, bullets, notes, image = image,
                titleLayout = slides.isEmpty() && bullets.size <= 2,
            )
        }
        return slides
    }

    /* ---------- XLSX / CSV ---------- */

    private fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref.filter { it.isLetter() }.uppercase()) n = n * 26 + (ch - 'A' + 1)
        return n - 1
    }

    private val numFmt = DecimalFormat("#,##0.####", DecimalFormatSymbols(tr))
    private fun fmtNum(v: String): String = v.toDoubleOrNull()?.let { numFmt.format(it) } ?: v

    private fun parseXlsx(zip: Map<String, ByteArray>): List<DocSheet> {
        val strings = xml(zip["xl/sharedStrings.xml"])?.all("si")?.map { si -> si.all("t").joinToString("") { it.textContent ?: "" } }.orEmpty()
        val wbPath = "xl/workbook.xml"
        val wb = xml(zip[wbPath]) ?: return emptyList()
        val relMap = rels(zip, wbPath)
        val sheets = mutableListOf<DocSheet>()
        for (sh in wb.all("sheet").take(8)) {
            val doc = xml(relMap[sh.attr("r:id")]?.target?.let { zip[it] }) ?: continue
            val rows = sortedMapOf<Int, MutableMap<Int, String>>()
            for ((i, row) in doc.all("row").take(300).withIndex()) {
                val r = row.attr("r").toIntOrNull()?.minus(1) ?: i
                val cells = HashMap<Int, String>()
                for (c in row.all("c")) {
                    val ci = colIndex(c.attr("r").ifEmpty { "A1" })
                    if (ci > 40) continue
                    val t = c.attr("t")
                    val v = c.all("v").firstOrNull()?.textContent ?: ""
                    cells[ci] = when (t) {
                        "s" -> strings.getOrElse(v.toIntOrNull() ?: -1) { "" }
                        "inlineStr" -> c.text()
                        "b" -> if (v == "1") "DOĞRU" else "YANLIŞ"
                        "str" -> v
                        else -> fmtNum(v)
                    }
                }
                rows[r] = cells
            }
            val dense = rows.values.filter { m -> m.values.any { it.isNotEmpty() } }
            val width = max(1, (dense.maxOfOrNull { (it.keys.maxOrNull() ?: 0) + 1 } ?: 1))
            sheets += DocSheet(
                sh.attr("name").ifEmpty { "Sayfa ${sheets.size + 1}" },
                dense.map { m -> (0 until width).map { m[it] ?: "" } },
            )
        }
        return sheets
    }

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
        val dense = rows.filter { r -> r.any { it.isNotEmpty() } }.take(500)
        val width = max(1, dense.maxOfOrNull { it.size } ?: 1)
        return dense.map { r -> (0 until width).map { r.getOrElse(it) { "" } } }
    }

    /* ---------- PDF ---------- */

    private data class Line(val y: Float, val h: Float, var text: String)

    /** Konumlu metin parçalarından satırları kurar (pdf.js ile aynı yaklaşım). */
    private class LineStripper : PDFTextStripper() {
        val lines = mutableListOf<Line>()
        override fun writeString(text: String, positions: MutableList<TextPosition>) {
            if (text.isBlank() || positions.isEmpty()) return
            val p = positions.first()
            val y = p.yDirAdj
            // PdfBox'ın glif yüksekliği yazı boyutundan küçüktür; satır aralığı kıyası için punto esas alınır.
            val h = max(p.heightDir, p.fontSizeInPt)
            val line = lines.firstOrNull { abs(it.y - y) < h * 0.5f }
            if (line != null) line.text += (if (line.text.endsWith(" ")) "" else " ") + text
            else lines += Line(y, h, text)
        }
    }

    private fun parsePdf(bytes: ByteArray, dir: File): List<DocPage> {
        val src = File(dir, "source.pdf").apply { writeBytes(bytes) }
        // 1) Sayfa görüntüleri — Android'in yerleşik PDF çizicisi.
        val images = mutableListOf<String>()
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                for (i in 0 until minOf(r.pageCount, 40)) {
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
        // 2) Metin — PdfBox; satırlar dikey boşluklara göre paragraflara, büyük satırlar başlıklara.
        val texts = runCatching {
            PDFBoxResourceLoader.init(context)
            PDDocument.load(src).use { pdf ->
                (1..minOf(pdf.numberOfPages, images.size)).map { n ->
                    val s = LineStripper().apply { sortByPosition = true; startPage = n; endPage = n }
                    s.getText(pdf)
                    s.lines.sortedBy { it.y }
                }
            }
        }.getOrDefault(List(images.size) { emptyList() })

        var sawTitle = false
        val bulletRx = Regex("^[•●▪\\-–]\\s")
        // Gövde yazı boyutu tüm belgeden bulunur; az satırlı sayfada başlık kendi eşiğini yükseltmesin.
        val all = texts.flatten().map { it.h }.sorted()
        val median = all.getOrElse(all.size / 2) { 10f }
        return images.mapIndexed { i, img ->
            val lines = texts.getOrElse(i) { emptyList() }
            val blocks = mutableListOf<DocBlock>()
            val para = StringBuilder()
            var prev: Line? = null
            fun flush() {
                val t = para.toString().trim()
                if (t.isNotEmpty()) blocks += if (bulletRx.containsMatchIn(t)) DocBlock.Bullet(t.replace(bulletRx, "").trim()) else DocBlock.P(t)
                para.clear()
            }
            for (l in lines) {
                if (l.h > median * 1.25f && l.text.length < 120) {
                    flush()
                    blocks += if (sawTitle) DocBlock.H2(l.text.trim()) else DocBlock.H1(l.text.trim())
                    sawTitle = true
                } else {
                    val p = prev
                    if (p != null && (l.y - p.y > l.h * 1.7f || bulletRx.containsMatchIn(l.text))) flush()
                    if (para.isNotEmpty()) para.append(' ')
                    para.append(l.text.trim())
                }
                prev = l
            }
            flush()
            DocPage(blocks, img)
        }
    }
}
