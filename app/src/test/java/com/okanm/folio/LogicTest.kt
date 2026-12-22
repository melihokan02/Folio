package com.okanm.folio

import com.okanm.folio.docs.DocBlock
import com.okanm.folio.docs.DocKind
import com.okanm.folio.docs.DocPage
import com.okanm.folio.docs.DocSheet
import com.okanm.folio.docs.DocSlide
import com.okanm.folio.docs.ImportCleaner
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.SampleDocs
import com.okanm.folio.docs.docToNote
import com.okanm.folio.docs.extOf
import com.okanm.folio.docs.fmtSize
import com.okanm.folio.docs.kindFromExt
import com.okanm.folio.docs.parseCsv
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.ui.screens.agenda.AgendaItem
import com.okanm.folio.ui.screens.agenda.layoutLanes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Arayüzden bağımsız mantık: CSV, belge → not dönüştürme, ajanda şeritleri, dosya temizliği. */
class LogicTest {

    /* ---------- CSV ---------- */

    @Test
    fun csv_noktaliVirgulAyracVeTirnakliAlan() {
        val rows = parseCsv("Ad;Not;Yorum\nAli;90;\"İyi; devam\"\nŞule;75;Orta\n")
        assertEquals(3, rows.size)
        assertEquals(listOf("Ali", "90", "İyi; devam"), rows[1])
        assertEquals("Şule", rows[2][0])
    }

    @Test
    fun csv_virgulAyracKacisliTirnakVeEksikHucre() {
        val rows = parseCsv("a,b,c\r\n1,\"x \"\"y\"\"\"\r\n")
        assertEquals(listOf("1", "x \"y\"", ""), rows[1]) // eksik hücre boşla tamamlanır
    }

    @Test
    fun csv_bosSatirlarAtlanir() {
        assertEquals(2, parseCsv("a,b\n\n,\n1,2\n").size)
    }

    /* ---------- Biçim yardımcıları ---------- */

    @Test
    fun dosyaTuruVeBoyut() {
        assertEquals("pptx", extOf("Ders.Notu.PPTX"))
        assertEquals(DocKind.Slides, kindFromExt("key"))
        assertEquals(DocKind.Sheet, kindFromExt("csv"))
        assertEquals(DocKind.File, kindFromExt("zip"))
        assertEquals("2,3 MB", fmtSize(2_418_304))
        assertEquals("86 KB", fmtSize(88_064))
    }

    /* ---------- Belge → not ---------- */

    @Test
    fun donusturme_ilkH1BaslikOlurVeYapilarKorunur() {
        val doc = ImportedDoc(
            "d", "Kalkulus_Ozet.pdf", "pdf", DocKind.Pdf, 10,
            pages = listOf(
                DocPage(
                    listOf(
                        DocBlock.H1("Asıl Başlık"), DocBlock.P("metin"), DocBlock.Formula("a = b", "F1"),
                        DocBlock.Figure("riemann"), DocBlock.Table(listOf(listOf("x", "y"))),
                    ),
                ),
            ),
        )
        val r = docToNote(doc)
        assertEquals("Asıl Başlık", r.title)
        assertEquals(listOf(BlockType.P, BlockType.Formula, BlockType.Figure, BlockType.Table), r.blocks.map { it.type })
        assertEquals(1, r.stats.formula)
        assertEquals(1, r.stats.table)
        assertEquals(1, r.stats.visual)
    }

    @Test
    fun donusturme_azMetinliPdfSayfasiGorunumuyleEklenir() {
        val doc = ImportedDoc(
            "d", "x.pdf", "pdf", DocKind.Pdf, 1,
            pages = listOf(DocPage(listOf(DocBlock.P("kısa")), image = "/tmp/page-1.jpg")),
        )
        val img = docToNote(doc).blocks.last()
        assertEquals(BlockType.Image, img.type)
        assertEquals("/tmp/page-1.jpg", img.src)
    }

    @Test
    fun donusturme_slaytVeNotlar() {
        val doc = ImportedDoc(
            "d", "s.pptx", "pptx", DocKind.Slides, 1,
            slides = listOf(DocSlide("Giriş", listOf("a"), listOf("not 1", "not 2"), titleLayout = true)),
        )
        val r = docToNote(doc)
        assertEquals("Giriş", r.title)
        assertEquals(listOf(BlockType.Slide, BlockType.Bullet, BlockType.Bullet), r.blocks.map { it.type })
        assertEquals("title", r.blocks[0].label)
    }

    @Test
    fun donusturme_tabloVeBaslikYoksaDosyaAdi() {
        val doc = ImportedDoc("d", "Lab_Olcum.xlsx", "xlsx", DocKind.Sheet, 1, sheets = listOf(DocSheet("S1", listOf(listOf("1")))))
        val r = docToNote(doc)
        assertEquals("Lab Olcum", r.title) // alt çizgi boşluğa döner, uzantı atılır
        assertEquals(listOf(BlockType.Table), r.blocks.map { it.type }) // tek sayfada ayrıca sayfa başlığı eklenmez
    }

    @Test
    fun ornekBelgelerinHepsiDonusur() {
        SampleDocs.forEach { d ->
            val r = docToNote(d)
            assertTrue("${d.name} boş dönüştü", r.blocks.isNotEmpty())
            assertTrue(r.title.isNotBlank())
        }
        // Laboratuvar tablosu: ideal gaz yasasından hesaplanan ortalama R ≈ 8,3
        val lab = SampleDocs.first { it.id == "sample-lab" }.sheets!!.first()
        assertTrue(lab.rows.first { it[0] == "Ortalama" }.last().startsWith("8,3"))
    }

    /* ---------- Ajanda şeritleri ---------- */

    private fun item(id: String, s: Int, e: Int) = AgendaItem(id, id, s, e, Kind.Study)

    @Test
    fun seritler_cakismayanlarTekSutun() {
        val laid = layoutLanes(listOf(item("a", 600, 660), item("b", 660, 720)))
        assertTrue(laid.all { it.lane == 0 && it.cols == 1 })
    }

    @Test
    fun seritler_cakisanlarYanYana() {
        val laid = layoutLanes(listOf(item("a", 600, 720), item("b", 630, 690), item("c", 700, 760))).associateBy { it.item.id }
        assertEquals(0, laid.getValue("a").lane)
        assertEquals(1, laid.getValue("b").lane)
        assertEquals(1, laid.getValue("c").lane) // b bitince boşalan şeride yerleşir
        assertEquals(2, laid.getValue("a").cols)
    }

    /* ---------- İçe aktarma dosyası temizliği ---------- */

    @Test
    fun temizlik_kullanilanVeYeniKlasorlerKalir() {
        val now = 10 * 60 * 60 * 1000L
        val hour = 60 * 60 * 1000L
        val dirs = listOf("/i/used" to 0L, "/i/old" to 0L, "/i/fresh" to now - hour / 2)
        assertEquals(listOf("/i/old"), ImportCleaner.unusedDirs(dirs, setOf("/i/used"), now))
    }

    /* ---------- Alışkanlık serileri ---------- */

    private val d0 = java.time.LocalDate.of(2026, 12, 22)
    private fun days(vararg back: Long) = back.map { d0.minusDays(it) }.toSet()

    @Test
    fun seri_herAliskanlikKendiGunlerindenSayilir() {
        // Su: bugün + dün + önceki gün; Kitap: yalnızca bugün.
        assertEquals(3, com.okanm.folio.domain.habitStreak(days(0, 1, 2), d0))
        assertEquals(1, com.okanm.folio.domain.habitStreak(days(0), d0))
    }

    @Test
    fun seri_bugunBossaDundenDevamEder_boslukKirar() {
        assertEquals(2, com.okanm.folio.domain.habitStreak(days(1, 2, 4), d0))
        assertEquals(0, com.okanm.folio.domain.habitStreak(days(2, 3), d0))
    }

    @Test
    fun seri_enUzunSeri() {
        assertEquals(3, com.okanm.folio.domain.bestStreak(days(0, 5, 6, 7, 9)))
        assertEquals(0, com.okanm.folio.domain.bestStreak(emptySet()))
    }

    /* ---------- Odak döngüsü ---------- */

    @Test
    fun dongu_dorduncuTurdanSonraUzunMola() {
        assertEquals(com.okanm.folio.focus.FocusMode.Short to 1, com.okanm.folio.focus.breakAfter(0))
        assertEquals(com.okanm.folio.focus.FocusMode.Short to 3, com.okanm.folio.focus.breakAfter(2))
        assertEquals(com.okanm.folio.focus.FocusMode.Long to 0, com.okanm.folio.focus.breakAfter(3))
    }

    @Test
    fun yarimOturum_birDakikadanKisaysaKaydedilmez() {
        assertEquals(null, com.okanm.folio.focus.partialMinutes(59))
        assertEquals(1, com.okanm.folio.focus.partialMinutes(60))
        assertEquals(13, com.okanm.folio.focus.partialMinutes(12 * 60 + 40))
    }

    @Test
    fun zamanlayici_ozelSureVeGecenSure() {
        val t = com.okanm.folio.focus.TimerState(
            mode = com.okanm.folio.focus.FocusMode.Custom, customMins = 70,
            totalSec = 70 * 60, pausedLeftSec = 50 * 60,
        )
        assertEquals(70, t.minsOf(com.okanm.folio.focus.FocusMode.Custom))
        assertEquals(25, t.minsOf(com.okanm.folio.focus.FocusMode.Focus))
        assertEquals(20 * 60, t.elapsedSec())
        assertTrue(!t.idle)
    }
}
