package com.okanm.folio.data

import androidx.room.withTransaction
import com.okanm.folio.data.account.AccountStore
import com.okanm.folio.data.local.FolioDatabase
import com.okanm.folio.data.local.HabitCheckEntity
import com.okanm.folio.data.local.toEntity
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.FocusSession
import com.okanm.folio.domain.model.Habit
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.Task
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prototipteki örnek içerik. Prototip "bugün"ü 14 Ekim Salı kabul ediyordu;
 * burada tüm tarihler gerçek bugüne göre kaydırılır (gün farkları korunur).
 * Tüm kayıtlar `isSample = true` ve `sample-` önekli kimliklerle eklenir;
 * [clear] yalnızca bunları siler.
 */
@Singleton
class SampleData @Inject constructor(
    private val db: FolioDatabase,
    private val settings: SettingsRepository,
    private val time: TimeProvider,
    private val accounts: AccountStore,
) {
    /** Hesabın ilk açılışında bir kez: hesap oluşturulurken istendiyse örnek içeriği yükler. */
    suspend fun seedIfNeeded() {
        val key = accounts.dataKey
        if (key == AccountStore.GUEST) return
        if (!settings.current().sampleSeeded) {
            if (accounts.account(key)?.seedSamples == true) seed()
            settings.setSampleSeeded(true)
        }
    }

    suspend fun seed() {
        blockSeq = 0
        val today = time.today()
        // Prototipteki ayın günü → gerçek tarih (14 = bugün).
        fun d(protoDay: Int): LocalDate = today.plusDays((protoDay - 14).toLong())
        fun m(h: Int, min: Int = 0) = h * 60 + min

        val tasks = listOf(
            task("t1", "Termodinamik problem seti 4", false, Kind.Study, Priority.High, 120, today, m(13, 30)),
            task("t2", "Lineer Cebir özetini çıkar", true, Kind.Study, null, 30, today, m(9, 15)),
            task("t3", "Organik Kimya lab raporu", false, Kind.Deadline, Priority.High, 30, today, m(17, 30)),
            task("t4", "Vize için flash kart hazırla", false, Kind.Study, Priority.Medium, 30, today, null),
            task("t5", "Annemi ara", true, Kind.Personal, Priority.Low, 15, today, null),
            task("t6", "Fizik ödevi 3.2", false, Kind.Study, null, 60, null, null),
            task("t7", "Proje toplantısı hazırlığı", false, Kind.Lecture, null, 45, null, null),
            task("t8", "Spor salonu", false, Kind.Personal, null, 60, null, null),
            task("t9", "Kütüphane kitap iadesi", false, Kind.Personal, null, 15, null, null),
        )

        val events = listOf(
            ev("e1", "Lineer Cebir", d(13), m(10), m(11, 45), Kind.Lecture, "B204 · Dr. Aydın"),
            ev("e2", "Fizik Lab", d(13), m(14), m(16), Kind.Lecture, "Lab 1"),
            ev("e3", "Spor salonu", d(13), m(18), m(19), Kind.Personal),
            ev("e4", "Sabah koşusu", d(14), m(8, 15), m(9), Kind.Personal, "Kampüs parkuru"),
            ev("e5", "Lineer Cebir", d(14), m(10), m(11, 45), Kind.Lecture, "B204 · Dr. Aydın", "Özdeğerler konusu · ödev 5 dağıtılacak."),
            ev("e6", "Öğle yemeği", d(14), m(12), m(13), Kind.Personal, "Zeynep ile"),
            ev("e7", "Organik Kimya Lab", d(14), m(16), m(17, 30), Kind.Lecture, "Lab 2", "Önlük ve gözlük getir."),
            ev("e8", "Vize tekrarı", d(14), m(19), m(20, 30), Kind.Study, "Flash kartlar"),
            ev("e9", "Kitap okuma", d(14), m(21, 30), m(22, 30), Kind.Personal),
            ev("e10", "Termodinamik", d(15), m(9), m(10, 45), Kind.Lecture, "Amfi 1"),
            ev("e11", "Proje toplantısı", d(15), m(13), m(14), Kind.Study, "Kütüphane 3. kat"),
            ev("e12", "Yoga", d(15), m(18, 30), m(19, 30), Kind.Personal),
            ev("e13", "Lineer Cebir", d(16), m(10), m(11, 45), Kind.Lecture, "B204"),
            ev("e14", "Kütüphane çalışması", d(16), m(14), m(17), Kind.Study),
            ev("e15", "Sinema", d(16), m(20), m(22), Kind.Personal, "Kadıköy"),
            ev("e16", "Organik Kimya Vizesi", d(17), m(9, 30), m(11, 30), Kind.Deadline, "Amfi 3", "Kimlik kartını unutma."),
            ev("e17", "Kutlama yemeği", d(17), m(19), m(21), Kind.Personal),
            ev("e18", "Kahvaltı", d(18), m(10), m(11, 30), Kind.Personal),
            ev("e19", "Haftalık plan", d(18), m(17), m(17, 30), Kind.Study),
        )

        val year = today.year.toString()
        val notebooks = listOf(
            Notebook(sid("nb-thermo"), "Termodinamik", "Hafta 1–14", CoverVariant.Linen, Paper.Dotted, 0, true),
            Notebook(sid("nb-linalg"), "Lineer Cebir", "MAT 201", CoverVariant.Indigo, Paper.Lined, 1, true),
            Notebook(sid("nb-org"), "Org. Kimya", "Lab notları", CoverVariant.Sage, Paper.Grid, 2, true),
            Notebook(sid("nb-journal"), "Günlük", year, CoverVariant.Kraft, Paper.Blank, 3, true),
        )

        val notes = listOf(
            note(
                "n1", "nb-thermo", "Entropi ve Termodinamiğin İkinci Yasası", Paper.Dotted, today, m(10, 4),
                listOf(
                    b(BlockType.H2, "Temel Kavramlar"),
                    b(BlockType.Bullet, "Entropi (S), bir sistemdeki düzensizliğin ve kullanılamayan enerjinin ölçüsüdür."),
                    b(BlockType.Bullet, "İzole bir sistemde ΔS ≥ 0 — süreçler kendiliğinden bu yönde ilerler."),
                    b(BlockType.Bullet, "Tersinir süreç için: dS = δQ / T"),
                    b(BlockType.Callout, "Carnot verimi vizede kesin çıkacak: η = 1 − Tc / Th", tone = "ochre", label = "Hoca vurguladı"),
                    b(BlockType.Figure, figure = "mindmap"),
                    b(BlockType.H2, "Carnot Çevrimi"),
                    b(BlockType.Bullet, "İzotermal genleşme — sıcak kaynaktan Qh alınır."),
                    b(BlockType.Bullet, "Adyabatik genleşme — sıcaklık Th → Tc düşer."),
                    b(BlockType.Bullet, "İzotermal sıkıştırma — soğuk kaynağa Qc verilir."),
                    b(BlockType.Bullet, "Adyabatik sıkıştırma — başlangıç durumuna dönülür."),
                    b(BlockType.Callout, "Gerçek motorlar neden Carnot verimine ulaşamaz? → Perşembe ofis saati", tone = "sage", label = "Sorulacak"),
                ),
            ),
            note(
                "n2", "nb-linalg", "Özdeğerler ve Özvektörler", Paper.Lined, today.minusDays(1), m(10),
                listOf(
                    b(BlockType.H2, "Tanım"),
                    b(BlockType.P, "Av = λv eşitliğini sağlayan sıfırdan farklı v vektörlerine özvektör, λ değerlerine özdeğer denir."),
                    b(BlockType.Bullet, "Karakteristik denklem: det(A − λI) = 0"),
                    b(BlockType.Bullet, "Köşegenleştirme: A = P D P⁻¹"),
                    b(BlockType.Callout, "Simetrik matrislerin özdeğerleri her zaman reeldir.", tone = "ochre", label = "Hoca vurguladı"),
                ),
            ),
            note(
                "n3", "nb-org", "Lab 2 · Damıtma Hazırlığı", Paper.Grid, today.minusDays(2), m(21, 40),
                listOf(
                    b(BlockType.H2, "Malzemeler"),
                    b(BlockType.Bullet, "Yuvarlak dipli balon (250 mL)"),
                    b(BlockType.Bullet, "Liebig soğutucu ve kaynama taşları"),
                    b(BlockType.Bullet, "Termometre adaptörü"),
                    b(BlockType.Callout, "Isıtmaya başlamadan önce soğutucu suyunu aç!", tone = "rose", label = "Güvenlik"),
                ),
            ),
            note(
                "n4", "nb-thermo", "Birinci Yasa ve İç Enerji", Paper.Dotted, today.minusDays(7), m(10, 2),
                listOf(
                    b(BlockType.H2, "Enerjinin Korunumu"),
                    b(BlockType.P, "Kapalı bir sistemde iç enerji değişimi, verilen ısı ile yapılan iş arasındaki farka eşittir."),
                    b(BlockType.Bullet, "ΔU = Q − W"),
                    b(BlockType.Bullet, "İç enerji bir hal fonksiyonudur."),
                ),
            ),
            note(
                "n5", "nb-journal", "Uzun bir gün", Paper.Blank, today.minusDays(1), m(23, 5),
                listOf(b(BlockType.P, "Kütüphanede 4 pomodoro tamamladım. Yarın sabah koşusunu kaçırmamaya çalışacağım.")),
            ),
        )

        val sketch = Sketch(
            sid("s1"), "P–V diyagramı", time.at(today, m(8, 12)), 345f, 152f, emptyList(), builtin = true, isSample = true,
        )

        val sessions = listOf(
            session("ss1", "Lineer Cebir · özet çıkarma", today, m(9), 25),
            session("ss2", "Lineer Cebir · alıştırmalar", today, m(9, 30), 25),
            session("ss3", "Termodinamik · soru 1–4", today.minusDays(1), m(13, 30), 25),
            session("ss4", "Organik Kimya · mekanizmalar", today.minusDays(2), m(16), 50),
        )

        val habits = listOf(
            Habit(sid("h-water"), "Su · 2L", InkColor.Accent, 0, true),
            Habit(sid("h-book"), "Kitap", InkColor.Sage, 1, true),
            Habit(sid("h-run"), "Koşu", InkColor.Rose, 2, true),
        )
        // Prototipteki ızgara: sütun 0 = dün (Pzt), sütun 1 = bugün (Sal).
        val checks = listOf(
            HabitCheckEntity(sid("h-water"), today.minusDays(1).toEpochDay()),
            HabitCheckEntity(sid("h-water"), today.toEpochDay()),
            HabitCheckEntity(sid("h-book"), today.minusDays(1).toEpochDay()),
            HabitCheckEntity(sid("h-run"), today.toEpochDay()),
        )

        db.withTransaction {
            db.tasks().upsertAll(tasks.map { it.toEntity() })
            db.events().upsertAll(events.map { it.toEntity() })
            db.notebooks().upsertAll(notebooks.map { it.toEntity() })
            db.notes().upsertAll(notes.map { it.toEntity() })
            db.sketches().upsert(sketch.toEntity())
            db.sessions().insertAll(sessions.map { it.toEntity() })
            db.habits().upsertAll(habits.map { it.toEntity() })
            db.habits().insertChecks(checks)
        }
        val s = settings.current()
        if (s.pinnedSketchId == null) settings.setPinnedSketch(sketch.id)
        if (s.focusTaskId == null) settings.setFocusTask(sid("t1"))
        if (s.activeNotebookId == null) settings.setActiveNotebook(sid("nb-thermo"))
    }

    /** Yalnızca örnek kayıtları siler; kullanıcının eklediği her şey kalır. */
    suspend fun clear() {
        db.withTransaction {
            db.notebooks().keepNotebooksWithUserNotes()
            db.notes().deleteSamples()
            db.notebooks().deleteSamples()
            db.tasks().deleteSamples()
            db.events().deleteSamples()
            db.sketches().deleteSamples()
            db.sessions().deleteSamples()
            db.habits().deleteSamples()
        }
        val s = settings.current()
        if (s.pinnedSketchId?.startsWith(PREFIX) == true) settings.setPinnedSketch(null)
        if (s.focusTaskId?.startsWith(PREFIX) == true) settings.setFocusTask(null)
        if (s.activeNotebookId?.startsWith(PREFIX) == true) settings.setActiveNotebook(null)
    }

    /* ---------- yardımcılar ---------- */

    private fun task(
        id: String, title: String, done: Boolean, kind: Kind, priority: Priority?, mins: Int,
        date: LocalDate?, start: Int?,
    ) = Task(sid(id), title, done, kind, priority, mins, date, start, time.now(), isSample = true)

    private fun ev(
        id: String, title: String, date: LocalDate, start: Int, end: Int, kind: Kind,
        meta: String? = null, note: String? = null,
    ) = AgendaEvent(sid(id), title, date, start, end, kind, meta, note, isSample = true)

    private fun note(
        id: String, notebook: String, title: String, paper: Paper, day: LocalDate, minute: Int, blocks: List<NoteBlock>,
    ): Note {
        val at = time.at(day, minute)
        return Note(sid(id), sid(notebook), title, paper, blocks, emptyList(), at, at, isSample = true)
    }

    private fun session(id: String, title: String, day: LocalDate, start: Int, mins: Int): FocusSession {
        // Henüz gelmemiş bir saate düşen örnek oturum bir gün öncesine kayar.
        val at = time.at(day, start)
        val from = if (at.plusSeconds(mins * 60L).isAfter(time.now())) time.at(day.minusDays(1), start) else at
        return FocusSession(sid(id), title, from, from.plusSeconds(mins * 60L), mins, isSample = true)
    }

    private var blockSeq = 0
    private fun b(
        type: BlockType, text: String = "", tone: String? = null, label: String? = null, figure: String? = null,
    ) = NoteBlock(sid("b${blockSeq++}"), type, text, tone, label, figure)

    companion object {
        const val PREFIX = "sample-"
        fun sid(id: String) = PREFIX + id
    }
}
