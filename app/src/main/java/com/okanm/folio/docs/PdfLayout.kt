package com.okanm.folio.docs

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

/** PDF'den okunan bir satır: dikey konum, yazı boyutu ve metin. */
data class PdfLine(val y: Float, val h: Float, val text: String)

/**
 * PDF satırlarını not bloklarına çevirir (birim testli, Android'e bağımlı değil):
 * - her sayfada tekrar eden üst/alt bilgiler ve sayfa numaraları atılır,
 * - satır sonunda tireyle bölünmüş kelimeler birleştirilir,
 * - birden çok satıra yayılan başlıklar tek başlık olur,
 * - madde ve numaralı satırlar ayrı paragraf başlatır.
 */
object PdfLayout {
    private val pageNo = Regex(
        "^(sayfa|page|sf\\.?|s\\.|p\\.)?\\s*[-–—]?\\s*\\d{1,4}\\s*[-–—]?(\\s*(/|of|de|’den|'den)\\s*\\d{1,4})?$|^[ivxlc]{1,7}$",
        RegexOption.IGNORE_CASE,
    )
    private val bulletRx = Regex("^[•●▪■□◦○‣⁃∙·➢➤►▶✓✔❖◆◇\\-–—*]\\s+")
    private val numberedRx = Regex("^(\\d{1,2}(\\.\\d{1,2})*|[a-zçğıöşü]|[ivx]{1,4})[.)]\\s", RegexOption.IGNORE_CASE)

    private fun key(t: String) = t.lowercase().replace(Regex("\\d+"), "#").replace(Regex("\\s+"), " ").trim()

    /** Kenar satırları (üstten ve alttan ikişer) içinde tekrar edenleri ve sayfa numaralarını ayıklar. */
    fun stripRepeats(pages: List<List<PdfLine>>): List<List<PdfLine>> {
        val sorted = pages.map { p -> p.sortedBy { it.y } }
        fun edges(p: List<PdfLine>): List<PdfLine> = (p.take(2) + p.takeLast(2)).distinct()
        val threshold = max(3, ceil(sorted.size * 0.5).toInt())
        val counts = HashMap<String, Int>()
        if (sorted.size >= 3) {
            sorted.forEach { p -> edges(p).map { key(it.text) }.toSet().forEach { k -> counts[k] = (counts[k] ?: 0) + 1 } }
        }
        val repeated = counts.filterValues { it >= threshold }.keys
        return sorted.map { p ->
            val edge = edges(p).toSet()
            p.filterNot { l ->
                l in edge && (key(l.text) in repeated || pageNo.matches(l.text.trim()))
            }
        }
    }

    /** Satırları bloklara çevirir; gövde punto ortalaması tüm belgeden bulunur. */
    fun blocks(pages: List<List<PdfLine>>): List<List<DocBlock>> {
        // Bölünmez boşluk / yumuşak tire / sıfır genişlikli karakterler sıradan karşılıklarına çevrilir.
        val norm = pages.map { pg ->
            pg.map { it.copy(text = it.text.replace('\u00A0', ' ').replace('\u202F', ' ').replace('\u00AD', '-').replace(Regex("[\u200B-\u200D\uFEFF]"), "")) }
        }
        val cleaned = stripRepeats(norm)
        val all = cleaned.flatten().map { it.h }.sorted()
        val median = all.getOrElse(all.size / 2) { 10f }
        var sawTitle = false
        return cleaned.map { lines ->
            val blocks = mutableListOf<DocBlock>()
            val para = StringBuilder()
            var prev: PdfLine? = null
            var prevHeading = false

            fun flush() {
                val t = para.toString().trim()
                if (t.isNotEmpty()) {
                    blocks += if (bulletRx.containsMatchIn(t)) DocBlock.Bullet(t.replace(bulletRx, "").trim()) else DocBlock.P(t)
                }
                para.clear()
            }

            fun append(text: String) {
                val t = text.trim()
                if (t.isEmpty()) return
                val hyphen = para.length >= 2 && para.last() == '-' && para[para.length - 2].isLetter()
                when {
                    hyphen && t.first().isLowerCase() -> para.setLength(para.length - 1)
                    para.isNotEmpty() -> para.append(' ')
                }
                para.append(t)
            }

            for (l in lines) {
                val text = l.text.trim()
                if (text.isEmpty()) continue
                val heading = l.h > median * 1.25f && text.length < 120 && !bulletRx.containsMatchIn(text)
                val p = prev
                if (heading) {
                    flush()
                    val last = blocks.lastOrNull()
                    val continues = prevHeading && p != null && abs(p.h - l.h) < l.h * 0.15f && l.y - p.y < l.h * 2.2f
                    if (continues && last is DocBlock.H1) blocks[blocks.lastIndex] = DocBlock.H1(last.text + " " + text)
                    else if (continues && last is DocBlock.H2) blocks[blocks.lastIndex] = DocBlock.H2(last.text + " " + text)
                    else {
                        blocks += if (sawTitle) DocBlock.H2(text) else DocBlock.H1(text)
                        sawTitle = true
                    }
                } else {
                    val gap = p != null && l.y - p.y > l.h * 1.7f
                    if (gap || prevHeading || bulletRx.containsMatchIn(text) || numberedRx.containsMatchIn(text)) flush()
                    append(text)
                }
                prevHeading = heading
                prev = l
            }
            flush()
            blocks
        }
    }

    /** Sayfadaki düz metin miktarı (sayfa görüntüsünün gerekip gerekmediğine karar için). */
    fun textChars(blocks: List<DocBlock>): Int = blocks.sumOf {
        when (it) {
            is DocBlock.H1 -> it.text.length; is DocBlock.H2 -> it.text.length; is DocBlock.P -> it.text.length
            is DocBlock.Bullet -> it.text.length; is DocBlock.Formula -> it.text.length; is DocBlock.Callout -> it.text.length
            else -> 0
        }
    }
}
