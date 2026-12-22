package com.okanm.folio.docs

import com.okanm.folio.data.newId
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.NoteBlock

data class ConvertStats(val text: Int, val formula: Int, val visual: Int, val table: Int, val slide: Int)

data class Converted(val title: String, val blocks: List<NoteBlock>, val stats: ConvertStats)

private fun nb(type: BlockType, text: String = "", tone: String? = null, label: String? = null, figure: String? = null,
               src: String? = null, rows: List<List<String>>? = null, items: List<String>? = null, caption: String? = null, index: Int? = null) =
    NoteBlock(newId(), type, text, tone, label, figure, src, rows, items, caption, index)

private fun from(b: DocBlock): NoteBlock = when (b) {
    is DocBlock.H1 -> nb(BlockType.H2, b.text)
    is DocBlock.H2 -> nb(BlockType.H2, b.text)
    is DocBlock.P -> nb(BlockType.P, b.text)
    is DocBlock.Bullet -> nb(BlockType.Bullet, b.text)
    is DocBlock.Formula -> nb(BlockType.Formula, b.text, label = b.label)
    is DocBlock.Callout -> nb(BlockType.Callout, b.text, tone = b.tone, label = b.label)
    is DocBlock.Figure -> nb(BlockType.Figure, figure = b.figure, caption = b.caption)
    is DocBlock.Image -> nb(BlockType.Image, src = b.src, caption = b.caption ?: "")
    is DocBlock.Table -> nb(BlockType.Table, rows = b.rows, caption = b.caption)
}

/**
 * Belgeyi düzenlenebilir not bloklarına dönüştürür (prototipteki docToNote).
 * Metin düzenlenebilir bloklara; formül, şekil, görsel, slayt ve tablolar
 * yapıları korunarak kendi bloklarına aktarılır. [opts] neyin aktarılacağını belirler:
 * PDF sayfa görüntüleri (otomatik: yalnızca metni az olan — taranmış ya da çoğunlukla görsel — sayfalar),
 * görseller ve konuşmacı notları.
 */
fun docToNote(doc: ImportedDoc, opts: ImportOptions = ImportOptions()): Converted {
    val blocks = mutableListOf<NoteBlock>()
    var title = ""

    doc.pages?.forEachIndexed { i, page ->
        val chars = PdfLayout.textChars(page.blocks)
        val pageImage = page.image != null && when (opts.pageImages) {
            PageImages.All -> true
            PageImages.None -> false
            PageImages.Auto -> chars < 220
        }
        for (b in page.blocks) {
            if (b is DocBlock.H1 && title.isEmpty()) {
                title = b.text
                continue
            }
            // Sayfanın tamamı görüntü olarak ekleniyorsa içindeki şekiller ikinci kez eklenmez.
            if (b is DocBlock.Image && (!opts.images || (pageImage && page.image != null))) continue
            blocks += from(b)
        }
        if (pageImage) blocks += nb(BlockType.Image, src = page.image, caption = "Sayfa ${i + 1} · özgün görünüm")
    }

    doc.slides?.let { slides ->
        title = slides.firstOrNull()?.title.orEmpty()
        slides.forEachIndexed { i, s ->
            blocks += nb(
                BlockType.Slide, s.title, items = s.bullets, figure = s.figure, src = s.image.takeIf { opts.images }, index = i + 1,
                label = if (s.titleLayout) "title" else "content",
            )
            s.tables.forEach { blocks += nb(BlockType.Table, rows = it, caption = "Slayt ${i + 1}") }
            if (opts.images) s.images.forEach { blocks += nb(BlockType.Image, src = it, caption = "Slayt ${i + 1}") }
            if (opts.notes) s.notes.filter { it.isNotBlank() }.forEach { blocks += nb(BlockType.Bullet, it) }
        }
    }

    doc.sheets?.forEach { sh ->
        if ((doc.sheets.size) > 1) blocks += nb(BlockType.H2, sh.name)
        blocks += nb(BlockType.Table, rows = sh.rows, caption = sh.name)
    }

    doc.image?.let {
        blocks += nb(BlockType.Image, src = it.src, caption = doc.name)
        blocks += nb(BlockType.P)
    }

    if (blocks.isEmpty()) blocks += nb(BlockType.P)

    var text = 0; var formula = 0; var visual = 0; var table = 0; var slide = 0
    blocks.forEach {
        when (it.type) {
            BlockType.Formula -> formula++
            BlockType.Figure, BlockType.Image -> visual++
            BlockType.Table -> table++
            BlockType.Slide -> slide++
            else -> text++
        }
    }
    return Converted(title.ifEmpty { baseName(doc.name) }, blocks, ConvertStats(text, formula, visual, table, slide))
}
