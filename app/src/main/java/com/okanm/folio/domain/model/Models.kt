package com.okanm.folio.domain.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

/* ------------------------------------------------------------------
   Uygulamanın alan modelleri. Saatler gün başından itibaren dakika
   (ör. 13:30 → 810) olarak tutulur; tarihler LocalDate'tir.
   ------------------------------------------------------------------ */

/**
 * Görev.
 * [date] görevin listelendiği gün; null ise "planlanmamışlar" havuzundadır.
 * [startMin] doluysa görev o günün ajandasına yerleştirilmiştir.
 */
data class Task(
    val id: String,
    val title: String,
    val done: Boolean,
    val kind: Kind,
    val priority: Priority?,
    val mins: Int,
    val date: LocalDate?,
    val startMin: Int?,
    val createdAt: Instant,
    val isSample: Boolean = false,
) {
    val isScheduled: Boolean get() = date != null && startMin != null
}

/** Ajanda etkinliği (ders, randevu, sınav…). */
data class AgendaEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val startMin: Int,
    val endMin: Int,
    val kind: Kind,
    val meta: String? = null,
    val note: String? = null,
    val isSample: Boolean = false,
)

data class Notebook(
    val id: String,
    val title: String,
    val subtitle: String,
    val cover: CoverVariant,
    val paper: Paper,
    val position: Int,
    val isSample: Boolean = false,
)

data class Note(
    val id: String,
    val notebookId: String,
    val title: String,
    val paper: Paper,
    val blocks: List<NoteBlock>,
    val strokes: List<Stroke>,
    val createdAt: Instant,
    val updatedAt: Instant,
    val isSample: Boolean = false,
)

@Serializable
enum class BlockType { H2, P, Bullet, Callout, Figure, Formula, Image, Table, Slide }

/** Not blokları — içe aktarılan belgelerin taşıdığı alanlar dahil (figure, src, rows…). */
@Serializable
data class NoteBlock(
    val id: String,
    val type: BlockType,
    val text: String = "",
    /** Not kutusu rengi: accent / sage / ochre / slate / rose. */
    val tone: String? = null,
    val label: String? = null,
    val figure: String? = null,
    val src: String? = null,
    val rows: List<List<String>>? = null,
    val items: List<String>? = null,
    val caption: String? = null,
    val index: Int? = null,
)

@Serializable
enum class DrawTool { Pen, Highlighter, Eraser }

@Serializable
enum class InkColor { Ink, Accent, Sage, Slate, Ochre, Rose }

/** Serbest çizim izi; noktalar x0,y0,x1,y1… şeklinde düz listede (dp, nota göre). */
@Serializable
data class Stroke(
    val tool: DrawTool,
    val color: InkColor,
    val width: Float,
    val points: List<Float>,
)

/** Eskiz izi: SVG path metni, mürekkep rengi ve kalem kalınlığı (görüntü alanı birimiyle). */
@Serializable
data class SketchPath(val d: String, val color: InkColor, val w: Float = 2.5f)

/** Hızlı eskiz. [builtin] true ise hazır P–V diyagramı çizilir. */
data class Sketch(
    val id: String,
    val title: String,
    val createdAt: Instant,
    val width: Float,
    val height: Float,
    val paths: List<SketchPath>,
    val builtin: Boolean = false,
    val isSample: Boolean = false,
)

/** Tamamlanmış odak oturumu. */
data class FocusSession(
    val id: String,
    val title: String,
    val startedAt: Instant,
    val endedAt: Instant,
    val mins: Int,
    val taskId: String? = null,
    val isSample: Boolean = false,
)

data class Habit(
    val id: String,
    val name: String,
    val color: InkColor,
    val position: Int,
    val isSample: Boolean = false,
)

data class ImportRecord(
    val id: String,
    val name: String,
    val ext: String,
    val noteId: String,
    val notebookId: String,
    val blocks: Int,
    val at: Instant,
)

/** Yerel profil (hesap yok). */
@Serializable
data class Profile(
    val name: String,
    val age: Int,
    val school: String,
    val department: String,
    val grade: String,
    /** Günlük odak hedefi (dakika). */
    val goal: Int,
    /** Profil rengi, ARGB. */
    val color: Long,
)
