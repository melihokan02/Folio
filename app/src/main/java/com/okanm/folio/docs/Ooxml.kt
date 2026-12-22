package com.okanm.folio.docs

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Office Open XML (docx · pptx · xlsx) ayrıştırıcı — Android'e bağımlı değildir, birim testlidir.
 * Görseller [ImageSink] ile dışarıda kaydedilir; sink null dönerse (desteklenmeyen biçim,
 * simge boyutunda görsel…) görsel atlanır.
 */
fun interface ImageSink {
    /** [zipPath] arşivdeki görselin yolu; kaydedilen dosyanın yolunu döner. */
    fun save(zipPath: String): String?
}

data class SheetsResult(val sheets: List<DocSheet>, val remark: String?)
data class SlidesResult(val slides: List<DocSlide>, val remark: String?)

object Ooxml {
    private val tr = Locale.forLanguageTag("tr")

    /* ------------------------------------------------------------------
       XML yardımcıları
       ------------------------------------------------------------------ */

    fun xml(bytes: ByteArray?): Document? = bytes?.let {
        runCatching {
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                isExpandEntityReferences = false
            }.newDocumentBuilder().parse(ByteArrayInputStream(it))
        }.getOrNull()
    }

    private fun Node.all(local: String): List<Element> {
        val list = when (this) {
            is Document -> getElementsByTagNameNS("*", local)
            is Element -> getElementsByTagNameNS("*", local)
            else -> return emptyList()
        }
        return (0 until list.length).map { list.item(it) as Element }
    }

    private fun Element.kids(): List<Element> = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
    private fun Element.kid(local: String): Element? = kids().firstOrNull { it.localName == local }
    private fun Element.kidsNamed(local: String): List<Element> = kids().filter { it.localName == local }

    /** Önekten bağımsız öznitelik (w:val, r:embed…). */
    private fun Element.a(local: String): String {
        val attrs = attributes
        for (i in 0 until attrs.length) {
            val n = attrs.item(i)
            if ((n.localName ?: n.nodeName.substringAfter(':')) == local) return n.nodeValue ?: ""
        }
        return ""
    }

    /** İlişki öznitelikleri (r:id, r:embed): aynı adlı düz öznitelikle karışmasın diye ad alanıyla okunur. */
    private fun Element.rel(local: String): String {
        val attrs = attributes
        for (i in 0 until attrs.length) {
            val n = attrs.item(i)
            if (n.localName == local && n.namespaceURI?.endsWith("/relationships") == true) return n.nodeValue ?: ""
        }
        return a(local)
    }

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

    private data class Rel(val target: String, val type: String, val external: Boolean)

    private fun rels(zip: Map<String, ByteArray>, path: String): Map<String, Rel> {
        val dir = path.substringBeforeLast('/', "")
        val file = path.substringAfterLast('/')
        val doc = xml(zip[if (dir.isEmpty()) "_rels/$file.rels" else "$dir/_rels/$file.rels"]) ?: return emptyMap()
        return doc.all("Relationship").associate {
            val external = it.a("TargetMode").equals("External", true)
            it.a("Id") to Rel(if (external) it.a("Target") else resolvePath(path, it.a("Target")), it.a("Type"), external)
        }
    }

    private fun clean(s: String) = s.replace('\u00A0', ' ').replace(Regex("[ \\t]+"), " ").replace(Regex(" *\\n *"), "\n").trim()

    /* ------------------------------------------------------------------
       DOCX
       ------------------------------------------------------------------ */

    /** Stil seviyesi: 0 = belge başlığı, 1..9 = başlık seviyesi, -1 = içindekiler. */
    private class Styles(val level: Map<String, Int>, val boldStyles: Set<String>, val num: Map<String, Pair<String, Int>> = emptyMap())

    private val headingName = Regex("^(heading|başlık|baslik|überschrift|titre|título|titolo)\\s*(\\d)$", RegexOption.IGNORE_CASE)
    private val tocName = Regex("^(toc|içindekiler|i̇çindekiler|table of contents|toc heading)\\b.*", RegexOption.IGNORE_CASE)

    private fun docxStyles(doc: Document?): Styles {
        if (doc == null) return Styles(emptyMap(), emptySet())
        data class S(val name: String, val basedOn: String, val outline: Int?, val bold: Boolean, val numId: String?, val ilvl: Int)
        val raw = HashMap<String, S>()
        for (st in doc.all("style")) {
            if (st.a("type") != "paragraph") continue
            val id = st.a("styleId")
            val name = st.kid("name")?.a("val").orEmpty().trim()
            val outline = st.kid("pPr")?.kid("outlineLvl")?.a("val")?.toIntOrNull()
            val b = st.kid("rPr")?.kid("b")
            val numPr = st.kid("pPr")?.kid("numPr")
            raw[id] = S(
                name, st.kid("basedOn")?.a("val").orEmpty(), outline, b != null && b.a("val") !in setOf("0", "false"),
                numPr?.kid("numId")?.a("val"), numPr?.kid("ilvl")?.a("val")?.toIntOrNull() ?: 0,
            )
        }
        fun levelOf(id: String, depth: Int = 0): Int? {
            val s = raw[id] ?: return null
            val n = s.name.lowercase(tr)
            return when {
                n == "title" || n == "konu başlığı" || n == "başlık" || id.equals("Title", true) || id == "KonuBal" -> 0
                tocName.matches(n) || id.startsWith("TOC", true) -> -1
                headingName.find(n) != null -> headingName.find(n)!!.groupValues[2].toInt()
                s.outline != null && s.outline in 0..8 -> s.outline + 1
                n == "subtitle" || n == "alt konu başlığı" || id == "AltKonuBal" -> 2
                depth < 6 && s.basedOn.isNotEmpty() -> levelOf(s.basedOn, depth + 1)
                else -> null
            }
        }
        // Liste stilleri (ör. "List Number") numarayı stilin kendisinde taşır.
        fun numOf(id: String, depth: Int = 0): Pair<String, Int>? {
            val s = raw[id] ?: return null
            return s.numId?.let { it to s.ilvl } ?: if (depth < 6 && s.basedOn.isNotEmpty()) numOf(s.basedOn, depth + 1) else null
        }
        val level = raw.keys.mapNotNull { id -> levelOf(id)?.let { id to it } }.toMap()
        val num = raw.keys.mapNotNull { id -> numOf(id)?.let { id to it } }.toMap()
        return Styles(level, raw.filterValues { it.bold }.keys, num)
    }

    /** Numaralı listeler: numId → seviye → (biçim, metin kalıbı). */
    private class Numbering(val fmt: Map<String, Map<Int, Pair<String, String>>>) {
        val counters = HashMap<String, IntArray>()
        fun label(numId: String, ilvl: Int): String? {
            val lv = fmt[numId] ?: return null
            val (f, pattern) = lv[ilvl] ?: return null
            if (f == "bullet" || f == "none") return null
            val c = counters.getOrPut(numId) { IntArray(9) }
            c[ilvl]++
            for (k in ilvl + 1 until 9) c[k] = 0
            var out = pattern.ifEmpty { "%${ilvl + 1}." }
            for (k in 0..ilvl) {
                val fk = lv[k]?.first ?: "decimal"
                out = out.replace("%${k + 1}", fmtNum(max(1, c[k]), fk))
            }
            return out
        }

        private fun fmtNum(n: Int, f: String): String = when (f) {
            "lowerLetter" -> letters(n).lowercase()
            "upperLetter" -> letters(n)
            "lowerRoman" -> roman(n).lowercase()
            "upperRoman" -> roman(n)
            "decimalZero" -> n.toString().padStart(2, '0')
            else -> n.toString()
        }

        private fun letters(n: Int): String { var s = ""; var k = n; while (k > 0) { s = ('A' + (k - 1) % 26) + s; k = (k - 1) / 26 }; return s }
        private fun roman(n: Int): String {
            val v = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
            val r = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
            var k = n; val sb = StringBuilder()
            for (i in v.indices) while (k >= v[i]) { sb.append(r[i]); k -= v[i] }
            return sb.toString()
        }
    }

    private fun docxNumbering(doc: Document?): Numbering {
        if (doc == null) return Numbering(emptyMap())
        val abstract = doc.all("abstractNum").associate { an ->
            an.a("abstractNumId") to an.kidsNamed("lvl").associate { lvl ->
                (lvl.a("ilvl").toIntOrNull() ?: 0) to (lvl.kid("numFmt")?.a("val").orEmpty().ifEmpty { "decimal" } to lvl.kid("lvlText")?.a("val").orEmpty())
            }
        }
        val map = doc.all("num").mapNotNull { n ->
            val abs = n.kid("abstractNumId")?.a("val") ?: return@mapNotNull null
            abstract[abs]?.let { n.a("numId") to it }
        }.toMap()
        return Numbering(map)
    }

    /** Bir paragrafın içeriği: metin, görseller, metin kutuları, formül, sayfa sonu bilgisi. */
    private class Para {
        val text = StringBuilder()
        val images = mutableListOf<String>()
        val boxes = mutableListOf<Element>()
        val math = mutableListOf<String>()
        var pageBreak = false
        var runs = 0
        var boldRuns = 0
        var bigRuns = 0
    }

    private val skipInRun = setOf("pPr", "rPr", "Fallback", "del", "moveFrom", "instrText", "delText", "rPh", "footnoteReference", "endnoteReference", "commentReference")

    private fun collect(el: Element, p: Para, relMap: Map<String, Rel>) {
        for (k in el.kids()) {
            when (k.localName) {
                in skipInRun -> Unit
                "t" -> p.text.append(k.textContent ?: "")
                "tab", "ptab" -> p.text.append(' ')
                "br" -> if (k.a("type") == "page") p.pageBreak = true else p.text.append('\n')
                "cr" -> p.text.append('\n')
                "noBreakHyphen" -> p.text.append('-')
                "softHyphen" -> Unit
                "lastRenderedPageBreak" -> p.pageBreak = true
                "sym" -> k.a("char").toIntOrNull(16)?.let { code -> if (code !in 0xF000..0xF0FF) p.text.appendCodePoint(code) }
                "r" -> {
                    val rPr = k.kid("rPr")
                    val hasText = k.kids().any { it.localName == "t" && !it.textContent.isNullOrBlank() }
                    if (hasText) {
                        p.runs++
                        val b = rPr?.kid("b")
                        if (b != null && b.a("val") !in setOf("0", "false")) p.boldRuns++
                        if ((rPr?.kid("sz")?.a("val")?.toIntOrNull() ?: 0) >= 28) p.bigRuns++
                    }
                    collect(k, p, relMap)
                }
                "blip" -> relMap[k.rel("embed")]?.takeIf { !it.external }?.let { p.images += it.target }
                "imagedata" -> relMap[k.rel("id")]?.takeIf { !it.external }?.let { p.images += it.target }
                "txbxContent" -> p.boxes += k
                "oMathPara" -> k.all("oMath").forEach { p.math += mathText(it) }
                "oMath" -> {
                    val m = mathText(k)
                    if (p.text.isBlank()) p.math += m else p.text.append(' ').append(m).append(' ')
                }
                else -> collect(k, p, relMap)
            }
        }
    }

    /** Word denklemi (OMML) → okunur doğrusal metin: (a)/(b), x², √x, ∑… */
    fun mathText(el: Element): String {
        fun inner(e: Element?): String = e?.let { mathText(it) }.orEmpty()
        fun wrap(s: String) = if (s.length <= 1 || s.all { it.isLetterOrDigit() }) s else "($s)"
        val sb = StringBuilder()
        for (k in el.kids()) {
            when (k.localName) {
                "t" -> sb.append(k.textContent ?: "")
                "f" -> sb.append(wrap(inner(k.kid("num")))).append('/').append(wrap(inner(k.kid("den"))))
                "sSup" -> sb.append(inner(k.kid("e"))).append(sup(inner(k.kid("sup"))))
                "sSub" -> sb.append(inner(k.kid("e"))).append(sub(inner(k.kid("sub"))))
                "sSubSup" -> sb.append(inner(k.kid("e"))).append(sub(inner(k.kid("sub")))).append(sup(inner(k.kid("sup"))))
                "rad" -> {
                    val deg = inner(k.kid("deg"))
                    sb.append(if (deg.isBlank()) "√" else "${sup(deg)}√").append(wrap(inner(k.kid("e"))))
                }
                "nary" -> {
                    val chr = k.kid("naryPr")?.kid("chr")?.a("val").orEmpty().ifEmpty { "∫" }
                    sb.append(chr).append(sub(inner(k.kid("sub")))).append(sup(inner(k.kid("sup")))).append(' ').append(inner(k.kid("e")))
                }
                "d" -> {
                    val pr = k.kid("dPr")
                    val beg = pr?.kid("begChr")?.a("val") ?: "("
                    val end = pr?.kid("endChr")?.a("val") ?: ")"
                    val sep = pr?.kid("sepChr")?.a("val") ?: ","
                    sb.append(beg).append(k.kidsNamed("e").joinToString(sep) { mathText(it) }).append(end)
                }
                "func" -> sb.append(inner(k.kid("fName"))).append(' ').append(inner(k.kid("e")))
                "acc" -> sb.append(inner(k.kid("e"))).append(k.kid("accPr")?.kid("chr")?.a("val") ?: "\u0302")
                "bar" -> sb.append(inner(k.kid("e"))).append('\u0305')
                "limLow" -> sb.append(inner(k.kid("e"))).append(sub(inner(k.kid("lim"))))
                "limUpp" -> sb.append(inner(k.kid("e"))).append(sup(inner(k.kid("lim"))))
                "m" -> sb.append('[').append(k.kidsNamed("mr").joinToString("; ") { r -> r.kidsNamed("e").joinToString(", ") { mathText(it) } }).append(']')
                "eqArr" -> sb.append(k.kidsNamed("e").joinToString("; ") { mathText(it) })
                "rPr", "ctrlPr", "fPr", "sSupPr", "sSubPr", "radPr", "naryPr", "dPr", "funcPr", "accPr", "barPr", "mPr", "eqArrPr", "limLowPr", "limUppPr", "oMathParaPr" -> Unit
                else -> sb.append(mathText(k))
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private const val SupChars = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾ⁿⁱ"
    private const val SupFrom = "0123456789+-=()ni"
    private const val SubChars = "₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎ₐₑₒₓᵢⱼₙ"
    private const val SubFrom = "0123456789+-=()aeoxijn"
    private fun sup(s: String): String = if (s.isEmpty()) "" else if (s.all { it in SupFrom }) s.map { SupChars[SupFrom.indexOf(it)] }.joinToString("") else "^(${s})"
    private fun sub(s: String): String = if (s.isEmpty()) "" else if (s.all { it in SubFrom }) s.map { SubChars[SubFrom.indexOf(it)] }.joinToString("") else "_(${s})"

    /** Word belgesi → sayfalar. Sayfa sonları belgedeki gerçek kırılımlardan, yoksa içerik uzunluğundan çıkar. */
    fun docx(zip: Map<String, ByteArray>, sink: ImageSink): List<DocPage> {
        val path = zip.keys.firstOrNull { it.equals("word/document.xml", true) } ?: error("document.xml yok")
        val doc = xml(zip[path]) ?: error("document.xml okunamadı")
        val relMap = rels(zip, path)
        val styles = docxStyles(xml(zip["word/styles.xml"]))
        val numbering = docxNumbering(xml(zip["word/numbering.xml"]))
        val body = doc.all("body").firstOrNull() ?: return emptyList()

        val pages = mutableListOf(mutableListOf<DocBlock>())
        val savedImages = HashMap<String, String?>()
        var sawTitle = false
        var hardBreaks = 0
        lateinit var walk: (Element) -> Unit

        fun image(target: String) {
            val saved = savedImages.getOrPut(target) { sink.save(target) } ?: return
            pages.last() += DocBlock.Image(saved)
        }

        fun paragraph(node: Element) {
            val pPr = node.kid("pPr")
            val style = pPr?.kid("pStyle")?.a("val").orEmpty()
            val level = pPr?.kid("outlineLvl")?.a("val")?.toIntOrNull()?.takeIf { it in 0..8 }?.plus(1) ?: styles.level[style]
            if (level == -1) return // içindekiler tablosu: belgede zaten var olan başlıkların tekrarı
            val p = Para()
            collect(node, p, relMap)
            val breakBefore = p.pageBreak || pPr?.kid("pageBreakBefore")?.let { it.a("val") !in setOf("0", "false") } == true
            if (breakBefore && pages.last().isNotEmpty()) { pages += mutableListOf<DocBlock>(); hardBreaks++ }
            val target = pages.last()
            val text = clean(p.text.toString())
            val numPr = pPr?.kid("numPr")
            val styleNum = styles.num[style]
            val numId = numPr?.kid("numId")?.a("val") ?: styleNum?.first
            val ilvl = numPr?.kid("ilvl")?.a("val")?.toIntOrNull() ?: styleNum?.second ?: 0
            if (text.isNotEmpty()) {
                val boldAll = p.runs > 0 && (p.boldRuns == p.runs || style in styles.boldStyles)
                val bigAll = p.runs > 0 && p.bigRuns == p.runs
                when {
                    level == 0 || (level == 1 && !sawTitle) -> {
                        target += if (sawTitle) DocBlock.H2(text) else DocBlock.H1(text)
                        sawTitle = true
                    }
                    level != null && level in 1..9 -> target += DocBlock.H2(text)
                    numId != null && numId != "0" -> {
                        val label = numbering.label(numId, ilvl)
                        target += if (label == null) DocBlock.Bullet(text) else DocBlock.P("$label $text")
                    }
                    style.contains("List", true) || style.contains("Liste", true) -> target += DocBlock.Bullet(text)
                    // Stil kullanılmadan kalın/büyük yazılmış kısa satırlar da başlıktır.
                    (boldAll || bigAll) && text.length <= 90 && '\n' !in text && !text.endsWith('.') && !text.endsWith(',') -> target += DocBlock.H2(text)
                    else -> target += DocBlock.P(text)
                }
            }
            p.math.filter { it.isNotBlank() }.forEach { target += DocBlock.Formula(it) }
            p.images.forEach(::image)
            p.boxes.forEach { box -> box.kids().forEach { walk(it) } }
        }

        fun table(node: Element) {
            val rows = mutableListOf<List<String>>()
            val inner = mutableListOf<String>()
            for (tr in node.kidsNamed("tr")) {
                val row = mutableListOf<String>()
                for (tc in tr.kidsNamed("tc")) {
                    val tcPr = tc.kid("tcPr")
                    val span = tcPr?.kid("gridSpan")?.a("val")?.toIntOrNull() ?: 1
                    val merged = tcPr?.kid("vMerge")?.let { it.a("val") != "restart" } == true
                    val parts = mutableListOf<String>()
                    for (cp in tc.all("p")) {
                        val p = Para()
                        collect(cp, p, relMap)
                        clean(p.text.toString()).takeIf { it.isNotEmpty() }?.let(parts::add)
                        p.math.forEach(parts::add)
                        inner += p.images
                    }
                    row += if (merged) "" else parts.joinToString("\n")
                    repeat(span - 1) { row += "" }
                }
                rows += row
            }
            val width = rows.maxOfOrNull { it.size } ?: 0
            val dense = rows.map { r -> r + List(width - r.size) { "" } }.filter { r -> r.any { it.isNotBlank() } }
            when {
                dense.isEmpty() -> Unit
                // Tek hücreli tablolar genelde çerçeveli metin kutusudur → paragraf.
                width == 1 && dense.size == 1 -> dense[0][0].split('\n').filter { it.isNotBlank() }.forEach { pages.last() += DocBlock.P(it) }
                else -> pages.last() += DocBlock.Table(dense)
            }
            inner.distinct().forEach(::image)
        }

        fun walkAny(el: Element) {
            when (el.localName) {
                "p" -> paragraph(el)
                "tbl" -> table(el)
                "sdt" -> {
                    val gallery = el.kid("sdtPr")?.all("docPartGallery")?.firstOrNull()?.a("val").orEmpty()
                    if (!gallery.contains("Table of Contents", true)) el.kid("sdtContent")?.kids()?.forEach(::walkAny)
                }
                "sectPr", "del", "moveFrom", "bookmarkStart", "bookmarkEnd", "proofErr" -> Unit
                else -> el.kids().forEach(::walkAny)
            }
        }
        // Metin kutuları paragraf içinden çağrılır; aynı yürüyüşü kullanır.
        walk = ::walkAny
        body.kids().forEach(::walkAny)

        val filled = pages.filter { it.isNotEmpty() }
        if (filled.isEmpty()) return listOf(DocPage(emptyList()))
        val paged = if (hardBreaks > 0 && filled.size > 1) filled else paginate(filled.flatten())
        return paged.map { DocPage(it) }
    }

    /** Sayfa sonu bilgisi yoksa: yaklaşık satır yüksekliğine göre A4 sayfalarına böler. */
    fun paginate(blocks: List<DocBlock>, linesPerPage: Int = 42): List<List<DocBlock>> {
        fun cost(b: DocBlock): Int = when (b) {
            is DocBlock.H1 -> 4
            is DocBlock.H2 -> 3
            is DocBlock.P -> 1 + b.text.length / 75 + b.text.count { it == '\n' }
            is DocBlock.Bullet -> 1 + b.text.length / 70
            is DocBlock.Formula -> 3
            is DocBlock.Callout -> 3 + b.text.length / 70
            is DocBlock.Table -> 2 + b.rows.size
            is DocBlock.Image, is DocBlock.Figure -> 14
        }
        val out = mutableListOf(mutableListOf<DocBlock>())
        var used = 0
        for (b in blocks) {
            val c = cost(b)
            // Başlık sayfanın dibinde yalnız kalmasın.
            val heading = b is DocBlock.H1 || b is DocBlock.H2
            if (out.last().isNotEmpty() && (used + c > linesPerPage || (heading && used + c + 3 > linesPerPage))) {
                out += mutableListOf<DocBlock>(); used = 0
            }
            out.last() += b
            used += c
        }
        return out
    }

    /* ------------------------------------------------------------------
       PPTX
       ------------------------------------------------------------------ */

    fun pptx(zip: Map<String, ByteArray>, sink: ImageSink): SlidesResult {
        val presPath = "ppt/presentation.xml"
        val presRels = rels(zip, presPath)
        val ordered = xml(zip[presPath])?.all("sldId")?.mapNotNull { presRels[it.rel("id")]?.target }?.filter { it in zip }.orEmpty()
        val paths = ordered.ifEmpty {
            zip.keys.filter { Regex("^ppt/slides/slide\\d+\\.xml$").matches(it) }
                .sortedBy { Regex("\\d+").findAll(it).last().value.toInt() }
        }
        val saved = HashMap<String, String?>()
        val slides = mutableListOf<DocSlide>()
        var hidden = 0
        for (path in paths) {
            val doc = xml(zip[path]) ?: continue
            val root = doc.documentElement
            if (root.a("show") == "0") { hidden++; continue }
            val relMap = rels(zip, path)
            var title = ""
            val bullets = mutableListOf<String>()
            val images = mutableListOf<String>()
            val tables = mutableListOf<List<List<String>>>()

            fun paras(txBody: Element?): List<String> = txBody?.kidsNamed("p")?.mapNotNull { p ->
                val sb = StringBuilder()
                for (k in p.kids()) when (k.localName) {
                    "r" -> sb.append(k.kid("t")?.textContent.orEmpty())
                    "fld" -> if (!k.a("type").startsWith("slidenum")) sb.append(k.kid("t")?.textContent.orEmpty())
                    "br" -> sb.append(' ')
                }
                val t = clean(sb.toString())
                if (t.isEmpty()) null else {
                    val lvl = p.kid("pPr")?.a("lvl")?.toIntOrNull() ?: 0
                    if (lvl > 0) "– $t" else t
                }
            }.orEmpty()

            fun shapes(container: Element) {
                for (k in container.kids()) when (k.localName) {
                    "sp" -> {
                        val ph = k.kid("nvSpPr")?.kid("nvPr")?.kid("ph")
                        val type = ph?.a("type").orEmpty()
                        if (type in setOf("sldNum", "dt", "ftr", "hdr")) continue
                        val lines = paras(k.kid("txBody"))
                        if (lines.isEmpty()) continue
                        if (title.isEmpty() && (type == "title" || type == "ctrTitle")) title = lines.joinToString(" ")
                        else bullets += lines
                    }
                    "pic" -> k.all("blip").firstOrNull()?.let { b -> relMap[b.rel("embed")]?.takeIf { !it.external }?.target }?.let { t ->
                        saved.getOrPut(t) { sink.save(t) }?.let { if (it !in images) images += it }
                    }
                    "graphicFrame" -> k.all("tbl").firstOrNull()?.let { tbl ->
                        val rows = tbl.kidsNamed("tr").map { tr -> tr.kidsNamed("tc").map { tc -> paras(tc.kid("txBody")).joinToString("\n") } }
                            .filter { r -> r.any { it.isNotBlank() } }
                        if (rows.isNotEmpty()) tables += rows
                    }
                    "grpSp" -> shapes(k)
                    "AlternateContent" -> k.kid("Choice")?.let(::shapes)
                }
            }
            doc.all("spTree").firstOrNull()?.let(::shapes)
            if (title.isEmpty() && bullets.isNotEmpty()) title = bullets.removeAt(0).removePrefix("– ")

            val notes = mutableListOf<String>()
            relMap.values.firstOrNull { it.type.endsWith("/notesSlide") }?.let { r ->
                xml(zip[r.target])?.all("sp")?.forEach { sp ->
                    val type = sp.kid("nvSpPr")?.kid("nvPr")?.kid("ph")?.a("type").orEmpty()
                    if (type == "body") notes += paras(sp.kid("txBody")).filter { it.toIntOrNull() == null }
                }
            }
            slides += DocSlide(
                title.ifEmpty { "Slayt ${slides.size + 1}" }, bullets, notes,
                image = images.firstOrNull(), titleLayout = slides.isEmpty() && bullets.size <= 2 && tables.isEmpty(),
                images = images.drop(1), tables = tables,
            )
        }
        return SlidesResult(slides, if (hidden > 0) "$hidden gizli slayt atlandı." else null)
    }

    /* ------------------------------------------------------------------
       XLSX
       ------------------------------------------------------------------ */

    const val MaxRows = 2000
    const val MaxCols = 60

    private val numFmt = DecimalFormat("#,##0.####", DecimalFormatSymbols(tr))
    private val dateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy", tr)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", tr)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", tr)

    private enum class CellKind { Number, Date, DateTime, Time, Percent, Text }

    private fun kindOfFormat(id: Int, code: String?): CellKind {
        when (id) {
            22 -> return CellKind.DateTime
            in 14..17, in 27..36, in 50..58 -> return CellKind.Date
            in 18..21, in 45..47 -> return CellKind.Time
            9, 10 -> return CellKind.Percent
            49 -> return CellKind.Text
        }
        // Tırnaklı metin, [renk/yerel ayar] ve kaçışlı karakterler biçim harfi sayılmaz.
        val c = code?.replace(Regex("\"[^\"]*\"|\\[[^]]*]|\\\\.|_.|\\*."), "")?.lowercase()?.trim() ?: return CellKind.Number
        if (c.isEmpty() || c == "general") return CellKind.Number
        if (c == "@") return CellKind.Text
        if ('%' in c) return CellKind.Percent
        val hasTime = 'h' in c || ('s' in c && ':' in c)
        val hasDate = 'd' in c || 'y' in c || ('m' in c && !hasTime)
        return when {
            hasDate && hasTime -> CellKind.DateTime
            hasDate -> CellKind.Date
            hasTime -> CellKind.Time
            else -> CellKind.Number
        }
    }

    fun fmtNumber(v: Double): String {
        // 0.1+0.2 gibi kayan nokta artıklarını gizle (12 anlamlı basamak).
        val rounded = runCatching { java.math.BigDecimal(v).round(java.math.MathContext(12)).toDouble() }.getOrDefault(v)
        return numFmt.format(rounded)
    }

    fun serialToText(v: Double, kind: String, date1904: Boolean = false): String {
        val base = if (date1904) LocalDateTime.of(1904, 1, 1, 0, 0) else LocalDateTime.of(1899, 12, 30, 0, 0)
        val dt = base.plusSeconds((v * 86400).roundToLong())
        return when (kind) {
            "time" -> timeFmt.format(dt)
            "datetime" -> if (dt.hour == 0 && dt.minute == 0) dateFmt.format(dt) else dateTimeFmt.format(dt)
            else -> dateFmt.format(dt)
        }
    }

    fun xlsx(zip: Map<String, ByteArray>): SheetsResult {
        val strings = xml(zip["xl/sharedStrings.xml"])?.all("si")?.map { si ->
            si.kids().joinToString("") { k ->
                when (k.localName) {
                    "t" -> k.textContent.orEmpty()
                    "r" -> k.kid("t")?.textContent.orEmpty()
                    else -> ""
                }
            }
        }.orEmpty()
        val styles = xml(zip["xl/styles.xml"])
        val custom = styles?.all("numFmt")?.associate { (it.a("numFmtId").toIntOrNull() ?: -1) to it.a("formatCode") }.orEmpty()
        val xfKinds = styles?.all("cellXfs")?.firstOrNull()?.kidsNamed("xf")?.map { xf ->
            val id = xf.a("numFmtId").toIntOrNull() ?: 0
            kindOfFormat(id, custom[id])
        }.orEmpty()

        val wbPath = "xl/workbook.xml"
        val wb = xml(zip[wbPath]) ?: return SheetsResult(emptyList(), null)
        val date1904 = wb.all("workbookPr").firstOrNull()?.a("date1904")?.let { it == "1" || it == "true" } == true
        val relMap = rels(zip, wbPath)
        val sheets = mutableListOf<DocSheet>()
        var hidden = 0
        var truncated = false
        for (sh in wb.all("sheet")) {
            if (sh.a("state") in setOf("hidden", "veryHidden")) { hidden++; continue }
            val doc = xml(relMap[sh.rel("id")]?.target?.let { zip[it] }) ?: continue
            val rows = sortedMapOf<Int, MutableMap<Int, String>>()
            val rowEls = doc.all("row")
            if (rowEls.size > MaxRows) truncated = true
            for ((i, row) in rowEls.take(MaxRows).withIndex()) {
                val r = row.a("r").toIntOrNull()?.minus(1) ?: i
                val cells = HashMap<Int, String>()
                for ((j, c) in row.kidsNamed("c").withIndex()) {
                    val ref = c.a("r")
                    val ci = if (ref.isEmpty()) j else colIndex(ref)
                    if (ci >= MaxCols) { truncated = true; continue }
                    val t = c.a("t")
                    val v = c.kid("v")?.textContent.orEmpty()
                    val kind = xfKinds.getOrNull(c.a("s").toIntOrNull() ?: 0) ?: CellKind.Number
                    val text = when (t) {
                        "s" -> strings.getOrElse(v.toIntOrNull() ?: -1) { "" }
                        "inlineStr" -> c.kid("is")?.kids()?.joinToString("") { k -> if (k.localName == "t") k.textContent.orEmpty() else k.kid("t")?.textContent.orEmpty() }.orEmpty()
                        "b" -> if (v == "1") "DOĞRU" else "YANLIŞ"
                        "str", "e" -> v
                        "d" -> runCatching { dateFmt.format(LocalDate.parse(v.take(10))) }.getOrDefault(v)
                        else -> v.toDoubleOrNull()?.let { d ->
                            when (kind) {
                                CellKind.Date -> serialToText(d, "date", date1904)
                                CellKind.DateTime -> serialToText(d, "datetime", date1904)
                                CellKind.Time -> serialToText(d, "time", date1904)
                                CellKind.Percent -> "%" + fmtNumber(d * 100)
                                else -> fmtNumber(d)
                            }
                        } ?: v
                    }
                    if (text.isNotBlank()) cells[ci] = text.trim()
                }
                if (cells.isNotEmpty()) rows[r] = cells
            }
            if (rows.isEmpty()) continue // boş sayfa aktarılmaz
            val minC = rows.values.minOf { it.keys.min() }
            val maxC = rows.values.maxOf { it.keys.max() }
            sheets += DocSheet(
                sh.a("name").ifEmpty { "Sayfa ${sheets.size + 1}" },
                rows.values.map { m -> (minC..maxC).map { m[it] ?: "" } },
            )
        }
        val notes = listOfNotNull(
            if (hidden > 0) "$hidden gizli sayfa atlandı." else null,
            if (truncated) "Çok büyük sayfalar ilk $MaxRows satır ve $MaxCols sütunla sınırlandı." else null,
        )
        return SheetsResult(sheets, notes.joinToString(" ").ifEmpty { null })
    }

    fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref.takeWhile { it.isLetter() }.uppercase()) n = n * 26 + (ch - 'A' + 1)
        return max(0, n - 1)
    }

    /* ------------------------------------------------------------------
       CSV metin çözümü
       ------------------------------------------------------------------ */

    /** UTF-8 değilse Türkçe Windows kod sayfası (Excel'in kaydettiği CSV'ler) varsayılır. */
    fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        val utf8 = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        val text = runCatching { utf8.decode(java.nio.ByteBuffer.wrap(bytes)).toString() }
            .getOrElse { String(bytes, charset("windows-1254")) }
        return text.removePrefix("\uFEFF")
    }
}
