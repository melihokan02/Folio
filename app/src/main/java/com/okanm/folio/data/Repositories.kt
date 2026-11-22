package com.okanm.folio.data

import com.okanm.folio.data.local.FolioDatabase
import com.okanm.folio.data.local.HabitCheckEntity
import com.okanm.folio.data.local.toEntity
import com.okanm.folio.data.local.toModel
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.FocusSession
import com.okanm.folio.domain.model.Habit
import com.okanm.folio.domain.model.ImportRecord
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/* ---------- Görevler ---------- */

@Singleton
class TaskRepository @Inject constructor(
    private val db: FolioDatabase,
    private val time: TimeProvider,
) {
    private val dao get() = db.tasks()

    val tasks: Flow<List<Task>> = dao.observeAll().map { l -> l.map { it.toModel() } }

    suspend fun add(
        title: String,
        kind: Kind,
        mins: Int,
        priority: Priority? = null,
        date: LocalDate? = null,
        startMin: Int? = null,
    ): String {
        val id = newId()
        dao.upsert(Task(id, title.trim(), false, kind, priority, mins, date, startMin, time.now()).toEntity())
        return id
    }

    suspend fun update(task: Task) = dao.upsert(task.toEntity())

    suspend fun update(id: String, change: (Task) -> Task) {
        dao.get(id)?.let { dao.upsert(change(it.toModel()).toEntity()) }
    }

    /** Görevi belirli günün ajandasına yerleştirir (ya da [startMin] null ise yalnızca o güne taşır). */
    suspend fun schedule(id: String, date: LocalDate?, startMin: Int?) =
        update(id) { it.copy(date = date, startMin = startMin) }

    suspend fun toggle(id: String) = dao.toggle(id)
    suspend fun delete(id: String) = dao.delete(id)
}

/* ---------- Ajanda etkinlikleri ---------- */

@Singleton
class AgendaRepository @Inject constructor(
    private val db: FolioDatabase,
    private val time: TimeProvider,
) {
    private val dao get() = db.events()

    fun events(from: LocalDate, to: LocalDate): Flow<List<AgendaEvent>> =
        dao.observeRange(from.toEpochDay(), to.toEpochDay()).map { l -> l.map { it.toModel() } }

    /** Sınav geri sayımı için sıradaki "Teslim" etkinliği. */
    fun nextDeadline(): Flow<AgendaEvent?> =
        dao.observeNextDeadline(time.today().toEpochDay(), time.nowMinutes()).map { it?.toModel() }

    suspend fun save(event: AgendaEvent) = dao.upsert(event.toEntity())

    suspend fun add(title: String, date: LocalDate, startMin: Int, endMin: Int, kind: Kind, meta: String? = null): String {
        val id = newId()
        dao.upsert(AgendaEvent(id, title, date, startMin, endMin, kind, meta).toEntity())
        return id
    }

    suspend fun delete(id: String) = dao.delete(id)
}

/* ---------- Defterler, notlar ve içe aktarma kayıtları ---------- */

@Singleton
class NotebookRepository @Inject constructor(
    private val db: FolioDatabase,
    private val time: TimeProvider,
    private val settings: SettingsRepository,
) {
    val notebooks: Flow<List<Notebook>> = db.notebooks().observeAll().map { l -> l.map { it.toModel() } }
    val notes: Flow<List<Note>> = db.notes().observeAll().map { l -> l.map { it.toModel() } }
    val recentImports: Flow<List<ImportRecord>> = db.imports().observeRecent().map { l -> l.map { it.toModel() } }

    fun note(id: String): Flow<Note?> = db.notes().observe(id).map { it?.toModel() }

    suspend fun addNotebook(title: String = "Yeni Defter"): String {
        val id = newId()
        val pos = db.notebooks().nextPosition()
        val covers = CoverVariant.entries
        db.notebooks().upsert(
            Notebook(
                id = id,
                title = title.trim().take(16).ifEmpty { "Yeni Defter" },
                subtitle = time.today().year.toString(),
                cover = covers[(pos + 4) % covers.size],
                paper = Paper.Dotted,
                position = pos,
            ).toEntity(),
        )
        settings.setActiveNotebook(id)
        return id
    }

    suspend fun updateNotebook(notebook: Notebook) = db.notebooks().upsert(notebook.toEntity())
    suspend fun deleteNotebook(id: String) = db.notebooks().delete(id)

    suspend fun addNote(notebookId: String, title: String, paper: Paper, blocks: List<NoteBlock>): String {
        val id = newId()
        val now = time.now()
        db.notes().upsert(Note(id, notebookId, title, paper, blocks, emptyList(), now, now).toEntity())
        return id
    }

    /** Notu dönüştürüp kaydeder; güncellenme zamanını yeniler. */
    suspend fun updateNote(id: String, change: (Note) -> Note) {
        val cur = db.notes().get(id)?.toModel() ?: return
        db.notes().upsert(change(cur).copy(updatedAt = time.now()).toEntity())
    }

    suspend fun deleteNote(id: String) = db.notes().delete(id)

    suspend fun recordImport(name: String, ext: String, noteId: String, notebookId: String, blocks: Int) =
        db.imports().insert(ImportRecord(newId(), name, ext, noteId, notebookId, blocks, time.now()).toEntity())
}

/* ---------- Eskizler ---------- */

@Singleton
class SketchRepository @Inject constructor(
    private val db: FolioDatabase,
    private val time: TimeProvider,
    private val settings: SettingsRepository,
) {
    val sketches: Flow<List<Sketch>> = db.sketches().observeAll().map { l -> l.map { it.toModel() } }

    /** Yeni eskizi kaydeder ve Bugün panosuna sabitler. */
    suspend fun add(sketch: Sketch): String {
        val s = sketch.copy(id = sketch.id.ifEmpty { newId() }, createdAt = time.now())
        db.sketches().upsert(s.toEntity())
        settings.setPinnedSketch(s.id)
        return s.id
    }

    suspend fun update(sketch: Sketch) = db.sketches().upsert(sketch.toEntity())
    suspend fun delete(id: String) = db.sketches().delete(id)
    suspend fun pin(id: String?) = settings.setPinnedSketch(id)
}

/* ---------- Odak oturumları ---------- */

@Singleton
class FocusRepository @Inject constructor(
    private val db: FolioDatabase,
    private val time: TimeProvider,
) {
    fun sessionsOn(day: LocalDate): Flow<List<FocusSession>> =
        db.sessions().observeBetween(
            time.startOf(day).toEpochMilli(),
            time.startOf(day.plusDays(1)).toEpochMilli(),
        ).map { l -> l.map { it.toModel() } }

    /** [from]–[to] (dahil) günlerindeki oturumlar — haftalık grafik için. */
    fun sessionsBetween(from: LocalDate, to: LocalDate): Flow<List<FocusSession>> =
        db.sessions().observeBetween(
            time.startOf(from).toEpochMilli(),
            time.startOf(to.plusDays(1)).toEpochMilli(),
        ).map { l -> l.map { it.toModel() } }

    suspend fun record(title: String, mins: Int, taskId: String?) {
        val end = time.now()
        db.sessions().insert(
            FocusSession(newId(), title, end.minusSeconds(mins * 60L), end, mins, taskId).toEntity(),
        )
    }
}

/* ---------- Alışkanlıklar ---------- */

@Singleton
class HabitRepository @Inject constructor(private val db: FolioDatabase) {
    val habits: Flow<List<Habit>> = db.habits().observeAll().map { l -> l.map { it.toModel() } }

    /** [from]–[to] aralığında işaretlenen günler: habitId → tarihler. */
    fun checks(from: LocalDate, to: LocalDate): Flow<Map<String, Set<LocalDate>>> =
        db.habits().observeChecks(from.toEpochDay(), to.toEpochDay()).map { l ->
            l.groupBy({ it.habitId }, { LocalDate.ofEpochDay(it.date) }).mapValues { it.value.toSet() }
        }

    suspend fun toggle(habitId: String, day: LocalDate) {
        val d = day.toEpochDay()
        if (db.habits().isChecked(habitId, d) > 0) db.habits().uncheck(habitId, d)
        else db.habits().check(HabitCheckEntity(habitId, d))
    }

    suspend fun save(habit: Habit) = db.habits().upsert(habit.toEntity())
    suspend fun delete(id: String) = db.habits().delete(id)
}
