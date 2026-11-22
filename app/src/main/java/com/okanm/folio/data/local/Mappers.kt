package com.okanm.folio.data.local

import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.FocusSession
import com.okanm.folio.domain.model.Habit
import com.okanm.folio.domain.model.ImportRecord
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.Notebook
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.Task
import java.time.Instant
import java.time.LocalDate

private fun Long.day(): LocalDate = LocalDate.ofEpochDay(this)
private fun Long.instant(): Instant = Instant.ofEpochMilli(this)

fun TaskEntity.toModel() = Task(id, title, done, kind, priority, mins, date?.day(), startMin, createdAt.instant(), isSample)
fun Task.toEntity() = TaskEntity(
    id, title, done, kind, priority, mins, date?.toEpochDay(), startMin, createdAt.toEpochMilli(), isSample,
)

fun EventEntity.toModel() = AgendaEvent(id, title, date.day(), startMin, endMin, kind, meta, note, isSample)
fun AgendaEvent.toEntity() = EventEntity(id, title, date.toEpochDay(), startMin, endMin, kind, meta, note, isSample)

fun NotebookEntity.toModel() = Notebook(id, title, subtitle, cover, paper, position, isSample)
fun Notebook.toEntity() = NotebookEntity(id, title, subtitle, cover, paper, position, isSample)

fun NoteEntity.toModel() = Note(
    id, notebookId, title, paper, blocks, strokes, createdAt.instant(), updatedAt.instant(), isSample,
)
fun Note.toEntity() = NoteEntity(
    id, notebookId, title, paper, blocks, strokes, createdAt.toEpochMilli(), updatedAt.toEpochMilli(), isSample,
)

fun SketchEntity.toModel() = Sketch(id, title, createdAt.instant(), width, height, paths, builtin, isSample)
fun Sketch.toEntity() = SketchEntity(id, title, createdAt.toEpochMilli(), width, height, paths, builtin, isSample)

fun SessionEntity.toModel() = FocusSession(id, title, startedAt.instant(), endedAt.instant(), mins, taskId, isSample)
fun FocusSession.toEntity() = SessionEntity(
    id, title, startedAt.toEpochMilli(), endedAt.toEpochMilli(), mins, taskId, isSample,
)

fun HabitEntity.toModel() = Habit(id, name, color, position, isSample)
fun Habit.toEntity() = HabitEntity(id, name, color, position, isSample)

fun ImportEntity.toModel() = ImportRecord(id, name, ext, noteId, notebookId, blocks, at.instant())
fun ImportRecord.toEntity() = ImportEntity(id, name, ext, noteId, notebookId, blocks, at.toEpochMilli())
