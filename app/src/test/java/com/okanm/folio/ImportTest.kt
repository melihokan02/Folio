package com.okanm.folio

import com.okanm.folio.docs.DocBlock
import com.okanm.folio.docs.DocKind
import com.okanm.folio.docs.DocPage
import com.okanm.folio.docs.DocSlide
import com.okanm.folio.docs.ImportOptions
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.Ooxml
import com.okanm.folio.docs.PageImages
import com.okanm.folio.docs.PdfLayout
import com.okanm.folio.docs.PdfLine
import com.okanm.folio.docs.docToNote
import com.okanm.folio.docs.parseCsv
import com.okanm.folio.domain.model.BlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportTest {
    private val W = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" " +
        "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" " +
        "xmlns:m=\"http://schemas.openxmlformats.org/officeDocument/2006/math\" " +
        "xmlns:mc=\"http://schemas.openxmlformats.org/markup-compatibility/2006\" " +
        "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\""

    private fun zip(vararg e: Pair<String, String>) = e.associate { it.first to it.second.toByteArray() }

    private fun p(text: String, style: String? = null, extra: String = "") =
        "<w:p>${style?.let { "<w:pPr><w:pStyle w:val=\"$it\"/>$extra</w:pPr>" } ?: if (extra.isNotEmpty()) "<w:pPr>$extra</w:pPr>" else ""}<w:r><w:t xml:space=\"preserve\">$text</w:t></w:r></w:p>"

    private val styles = """<w:styles $W>
        <w:style w:type="paragraph" w:styleId="Balk1"><w:name w:val="heading 1"/></w:style>
        <w:style w:type="paragraph" w:styleId="Balk2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/></w:style>
        <w:style w:type="paragraph" w:styleId="T1"><w:name w:val="toc 1"/></w:style>
        <w:style w:type="paragraph" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
        <w:style w:type="paragraph" w:styleId="ListeNumaras"><w:name w:val="List Number"/><w:pPr><w:numPr><w:numId w:val="1"/></w:numPr></w:pPr></w:style>
    </w:styles>"""

    private val numbering = """<w:numbering $W>
        <w:abstractNum w:abstractNumId="0"><w:lvl w:ilvl="0"><w:numFmt w:val="decimal"/><w:lvlText w:val="%1."/></w:lvl></w:abstractNum>
        <w:abstractNum w:abstractNumId="1"><w:lvl w:ilvl="0"><w:numFmt w:val="bullet"/><w:lvlText w:val="•"/></w:lvl></w:abstractNum>
        <w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>
        <w:num w:numId="2"><w:abstractNumId w:val="1"/></w:num>
    </w:numbering>"""

    @Test fun `docx — Türkçe Word başlıkları, liste, içindekiler, denklem ve tablo doğru aktarılır`() {
        val num = { id: Int -> "<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"$id\"/></w:numPr>" }
        val body = listOf(
            p("Termodinamik Ödevi", "Balk1"),
            p("Giriş ............ 1", "T1"), // içindekiler satırı → atlanmalı
            p("Amaç", "Balk2"),
            "<w:p><w:r><w:t>Ad:</w:t></w:r><w:r><w:tab/><w:t>Okan</w:t></w:r></w:p>",
            p("Birinci adım", "Normal", num(1)),
            p("İkinci adım", "ListeNumaras"), // numara stilin içinde (Word'ün "Liste Numarası")
            p("Madde", "Normal", num(2)),
            "<w:p><w:r><w:rPr><w:b/></w:rPr><w:t>Sonuçlar</w:t></w:r></w:p>",
            // Yinelenen metin kutusu: Choice okunur, Fallback (eski kopya) atlanır.
            "<w:p><w:r><mc:AlternateContent><mc:Choice Requires=\"wps\"><w:t>Kutu</w:t></mc:Choice><mc:Fallback><w:t>Kutu</w:t></mc:Fallback></mc:AlternateContent></w:r></w:p>",
            "<w:p><m:oMathPara><m:oMath><m:f><m:num><m:r><m:t>a+b</m:t></m:r></m:num><m:den><m:r><m:t>2</m:t></m:r></m:den></m:f></m:oMath></m:oMathPara></w:p>",
            "<w:tbl><w:tr><w:tc><w:tcPr><w:gridSpan w:val=\"2\"/></w:tcPr><w:p><w:r><w:t>Başlık</w:t></w:r></w:p></w:tc></w:tr>" +
                "<w:tr><w:tc><w:p><w:r><w:t>x</w:t></w:r></w:p></w:tc><w:tc><w:p><w:r><w:t>1</w:t></w:r></w:p></w:tc></w:tr>" +
                "<w:tr><w:tc><w:p/></w:tc><w:tc><w:p/></w:tc></w:tr></w:tbl>",
            "<w:p><w:r><w:drawing><a:graphic><a:graphicData><a:blip r:embed=\"rId9\"/></a:graphicData></a:graphic></w:drawing></w:r></w:p>",
            "<w:p><w:r><w:drawing><a:graphic><a:graphicData><a:blip r:embed=\"rId10\"/></a:graphicData></a:graphic></w:drawing></w:r></w:p>",
        ).joinToString("")
        val z = zip(
            "word/document.xml" to "<w:document $W><w:body>$body<w:sectPr/></w:body></w:document>",
            "word/styles.xml" to styles,
            "word/numbering.xml" to numbering,
            "word/_rels/document.xml.rels" to "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId9\" Type=\"image\" Target=\"media/image1.png\"/><Relationship Id=\"rId10\" Type=\"image\" Target=\"media/icon.emf\"/></Relationships>",
        )
        val pages = Ooxml.docx(z) { path -> if (path.endsWith(".png")) "/saved/$path" else null }
        val blocks = pages.flatMap { it.blocks }
        assertEquals(DocBlock.H1("Termodinamik Ödevi"), blocks[0])
        assertEquals(DocBlock.H2("Amaç"), blocks[1])
        assertEquals(DocBlock.P("Ad: Okan"), blocks[2])
        assertEquals(DocBlock.P("1. Birinci adım"), blocks[3])
        assertEquals(DocBlock.P("2. İkinci adım"), blocks[4])
        assertEquals(DocBlock.Bullet("Madde"), blocks[5])
        assertEquals(DocBlock.H2("Sonuçlar"), blocks[6])
        assertEquals(DocBlock.P("Kutu"), blocks[7])
        assertEquals(DocBlock.Formula("(a+b)/2"), blocks[8])
        assertEquals(DocBlock.Table(listOf(listOf("Başlık", ""), listOf("x", "1"))), blocks[9])
        assertEquals(DocBlock.Image("/saved/word/media/image1.png"), blocks[10])
        assertEquals("emf gibi çizilemeyen görseller atlanır", 11, blocks.size)
        assertFalse(blocks.any { it is DocBlock.P && it.text.contains("....") })
    }

    @Test fun `docx — sayfa sonu yoksa içerik uzunluğuna göre sayfalanır, başlık sayfa dibinde kalmaz`() {
        val blocks = List(60) { DocBlock.P("Satır $it") } + DocBlock.H2("Yeni bölüm") + DocBlock.P("devam")
        val pages = Ooxml.paginate(blocks, linesPerPage = 42)
        assertTrue(pages.size >= 2)
        pages.forEach { pg -> assertTrue(pg.last() !is DocBlock.H2) }
        assertEquals(blocks, pages.flatten())
    }

    private val P = "xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\" xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" " +
        "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""

    private fun slide(title: String, body: List<String>, hidden: Boolean = false, extra: String = "") =
        "<p:sld $P${if (hidden) " show=\"0\"" else ""}><p:cSld><p:spTree>" +
            "<p:sp><p:nvSpPr><p:nvPr><p:ph type=\"title\"/></p:nvPr></p:nvSpPr><p:txBody><a:p><a:r><a:t>$title</a:t></a:r></a:p></p:txBody></p:sp>" +
            "<p:sp><p:nvSpPr><p:nvPr><p:ph idx=\"1\"/></p:nvPr></p:nvSpPr><p:txBody>${body.joinToString("") { "<a:p><a:r><a:t>$it</a:t></a:r></a:p>" }}</p:txBody></p:sp>" +
            "<p:sp><p:nvSpPr><p:nvPr><p:ph type=\"sldNum\"/></p:nvPr></p:nvSpPr><p:txBody><a:p><a:r><a:t>7</a:t></a:r></a:p></p:txBody></p:sp>" +
            extra + "</p:spTree></p:cSld></p:sld>"

    @Test fun `pptx — sunumdaki sıra, gizli slayt, tablo ve notlar`() {
        val table = "<p:graphicFrame><a:graphic><a:graphicData><a:tbl><a:tr><a:tc><a:txBody><a:p><a:r><a:t>Ad</a:t></a:r></a:p></a:txBody></a:tc>" +
            "<a:tc><a:txBody><a:p><a:r><a:t>Puan</a:t></a:r></a:p></a:txBody></a:tc></a:tr></a:tbl></a:graphicData></a:graphic></p:graphicFrame>"
        val rels = { notes: String? ->
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                (notes?.let { "<Relationship Id=\"rN\" Type=\"http://x/notesSlide\" Target=\"../notesSlides/$it\"/>" } ?: "") + "</Relationships>"
        }
        val z = zip(
            "ppt/presentation.xml" to "<p:presentation $P><p:sldIdLst><p:sldId id=\"256\" r:id=\"rId3\"/><p:sldId id=\"257\" r:id=\"rId2\"/><p:sldId id=\"258\" r:id=\"rId4\"/></p:sldIdLst></p:presentation>",
            "ppt/_rels/presentation.xml.rels" to "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId2\" Type=\"slide\" Target=\"slides/slide1.xml\"/><Relationship Id=\"rId3\" Type=\"slide\" Target=\"slides/slide2.xml\"/>" +
                "<Relationship Id=\"rId4\" Type=\"slide\" Target=\"slides/slide3.xml\"/></Relationships>",
            "ppt/slides/slide1.xml" to slide("İkinci", listOf("b1"), extra = table),
            "ppt/slides/_rels/slide1.xml.rels" to rels("notesSlide1.xml"),
            "ppt/slides/slide2.xml" to slide("Kapak", listOf("alt başlık")),
            "ppt/slides/_rels/slide2.xml.rels" to rels(null),
            "ppt/slides/slide3.xml" to slide("Gizli", listOf("x"), hidden = true),
            "ppt/notesSlides/notesSlide1.xml" to "<p:notes $P><p:cSld><p:spTree>" +
                "<p:sp><p:nvSpPr><p:nvPr><p:ph type=\"body\"/></p:nvPr></p:nvSpPr><p:txBody><a:p><a:r><a:t>Burada yavaş anlat</a:t></a:r></a:p><a:p><a:r><a:t>2</a:t></a:r></a:p></p:txBody></p:sp>" +
                "</p:spTree></p:cSld></p:notes>",
        )
        val r = Ooxml.pptx(z) { null }
        assertEquals(listOf("Kapak", "İkinci"), r.slides.map { it.title })
        assertEquals(listOf("b1"), r.slides[1].bullets) // slayt numarası alanı aktarılmaz
        assertEquals(listOf(listOf(listOf("Ad", "Puan"))), r.slides[1].tables)
        assertEquals(listOf("Burada yavaş anlat"), r.slides[1].notes)
        assertTrue(r.remark!!.contains("1 gizli slayt"))

        val doc = ImportedDoc("d", "s.pptx", "pptx", DocKind.Slides, 1, slides = r.slides)
        val withNotes = docToNote(doc).blocks
        assertEquals("notu olmayan slayta boş madde eklenmez", 1, withNotes.count { it.type == BlockType.Bullet })
        assertEquals(1, withNotes.count { it.type == BlockType.Table })
        assertEquals(0, docToNote(doc, ImportOptions(notes = false)).blocks.count { it.type == BlockType.Bullet })
    }

    @Test fun `xlsx — tarih, yüzde, kayan nokta, gizli sayfa ve boş sütunlar`() {
        val S = "xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""
        val z = zip(
            "xl/workbook.xml" to "<workbook $S><sheets><sheet name=\"Notlar\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Gizli\" sheetId=\"2\" state=\"hidden\" r:id=\"rId2\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"ws\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"ws\" Target=\"worksheets/sheet2.xml\"/></Relationships>",
            "xl/sharedStrings.xml" to "<sst $S><si><t>Tarih</t></si><si><r><t>Ba</t></r><r><t>şarı</t></r><rPh><t>x</t></rPh></si></sst>",
            "xl/styles.xml" to "<styleSheet $S><numFmts><numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy;@\"/></numFmts>" +
                "<cellXfs><xf numFmtId=\"0\"/><xf numFmtId=\"14\"/><xf numFmtId=\"9\"/><xf numFmtId=\"164\"/></cellXfs></styleSheet>",
            "xl/worksheets/sheet1.xml" to "<worksheet $S><sheetData>" +
                "<row r=\"1\"><c r=\"B1\" t=\"s\"><v>0</v></c><c r=\"C1\" t=\"s\"><v>1</v></c><c r=\"F1\" s=\"0\"/></row>" +
                "<row r=\"2\"><c r=\"B2\" s=\"1\"><v>45658</v></c><c r=\"C2\" s=\"2\"><v>0.25</v></c></row>" +
                "<row r=\"3\"/>" +
                "<row r=\"4\"><c r=\"B4\" s=\"3\"><v>45659</v></c><c r=\"C4\"><v>0.30000000000000004</v></c></row>" +
                "</sheetData></worksheet>",
            "xl/worksheets/sheet2.xml" to "<worksheet $S><sheetData><row r=\"1\"><c r=\"A1\"><v>1</v></c></row></sheetData></worksheet>",
        )
        val r = Ooxml.xlsx(z)
        assertEquals(1, r.sheets.size)
        assertEquals(
            listOf(listOf("Tarih", "Başarı"), listOf("01.01.2025", "%25"), listOf("02.01.2025", "0,3")),
            r.sheets[0].rows,
        )
        assertTrue(r.remark!!.contains("gizli"))
    }

    @Test fun `csv — Excel'in Türkçe kod sayfasıyla kaydettiği dosya bozulmadan okunur`() {
        val bytes = "Şehir;Öğrenci\nİzmir;Ağrı".toByteArray(charset("windows-1254"))
        val rows = parseCsv(Ooxml.decodeText(bytes))
        assertEquals(listOf(listOf("Şehir", "Öğrenci"), listOf("İzmir", "Ağrı")), rows)
        assertEquals("ç", Ooxml.decodeText("\uFEFFç".toByteArray()))
    }

    @Test fun `pdf — tekrar eden üst bilgi ve sayfa numaraları atılır, tireli kelimeler ve çok satırlı başlık birleşir`() {
        fun page(n: Int, body: List<PdfLine>) =
            listOf(PdfLine(20f, 9f, "Kimya 101 · Ders Notları")) + body + PdfLine(800f, 9f, "Sayfa $n / 4")
        val pages = listOf(
            page(1, listOf(PdfLine(60f, 22f, "Termodinamiğin"), PdfLine(86f, 22f, "Birinci Yasası"), PdfLine(130f, 10f, "Enerji\u00A0korunur ve geliş\u00AD"), PdfLine(143f, 10f, "tirilen modeller bunu gösterir."))),
            page(2, listOf(PdfLine(60f, 10f, "• Kapalı sistem"), PdfLine(73f, 10f, "• Açık sistem"))),
            page(3, listOf(PdfLine(60f, 10f, "Üçüncü sayfa metni."))),
            page(4, listOf(PdfLine(60f, 10f, "Son sayfa."))),
        )
        val b = PdfLayout.blocks(pages)
        assertEquals(DocBlock.H1("Termodinamiğin Birinci Yasası"), b[0][0])
        assertEquals(DocBlock.P("Enerji korunur ve geliştirilen modeller bunu gösterir."), b[0][1])
        assertEquals(2, b[0].size)
        assertEquals(listOf(DocBlock.Bullet("Kapalı sistem"), DocBlock.Bullet("Açık sistem")), b[1])
        assertFalse(b.flatten().any { it is DocBlock.P && (it.text.contains("Ders Notları") || it.text.startsWith("Sayfa")) })
    }

    @Test fun `pdf — sayfa görüntüsü seçenekleri ve şekillerin tekrar eklenmemesi`() {
        val text = "x".repeat(400)
        val doc = ImportedDoc(
            "d", "a.pdf", "pdf", DocKind.Pdf, 1,
            pages = listOf(
                DocPage(listOf(DocBlock.P(text), DocBlock.Image("/fig1.jpg")), "/page1.jpg"),
                DocPage(listOf(DocBlock.Image("/fig2.jpg")), "/page2.jpg"), // taranmış sayfa
            ),
        )
        fun srcs(o: ImportOptions) = docToNote(doc, o).blocks.filter { it.type == BlockType.Image }.map { it.src }
        assertEquals(listOf("/fig1.jpg", "/page2.jpg"), srcs(ImportOptions()))
        assertEquals(listOf("/page1.jpg", "/page2.jpg"), srcs(ImportOptions(pageImages = PageImages.All)))
        assertEquals(listOf("/fig1.jpg", "/fig2.jpg"), srcs(ImportOptions(pageImages = PageImages.None)))
        assertEquals(emptyList<String>(), srcs(ImportOptions(pageImages = PageImages.None, images = false)))
    }

    @Test fun `slayt — ek görseller ve görsel kapatma`() {
        val doc = ImportedDoc("d", "s.pptx", "pptx", DocKind.Slides, 1, slides = listOf(DocSlide("A", emptyList(), emptyList(), image = "/1.png", images = listOf("/2.png"))))
        assertEquals(listOf("/2.png"), docToNote(doc).blocks.filter { it.type == BlockType.Image }.map { it.src })
        val off = docToNote(doc, ImportOptions(images = false)).blocks
        assertTrue(off.none { it.type == BlockType.Image } && off.first { it.type == BlockType.Slide }.src == null)
    }
}
