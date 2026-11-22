package com.okanm.folio.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.domain.model.Stroke

/* Tarihler epochDay (Long), anlar epochMilli (Long) olarak saklanır. */

@Entity(tableName = "tasks", indices = [Index("date")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val done: Boolean,
    val kind: Kind,
    val priority: Priority?,
    val mins: Int,
    val date: Long?,
    val startMin: Int?,
    val createdAt: Long,
    val isSample: Boolean,
)

@Entity(tableName = "events", indices = [Index("date")])
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: Long,
    val startMin: Int,
    val endMin: Int,
    val kind: Kind,
    val meta: String?,
    val note: String?,
    val isSample: Boolean,
)

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val cover: CoverVariant,
    val paper: Paper,
    val position: Int,
    val isSample: Boolean,
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("notebookId")],
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val notebookId: String,
    val title: String,
    val paper: Paper,
    val blocks: List<NoteBlock>,
    val strokes: List<Stroke>,
    val createdAt: Long,
    val updatedAt: Long,
    val isSample: Boolean,
)

@Entity(tableName = "sketches")
data class SketchEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val width: Float,
    val height: Float,
    val paths: List<SketchPath>,
    val builtin: Boolean,
    val isSample: Boolean,
)

@Entity(tableName = "sessions", indices = [Index("startedAt")])
data class SessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startedAt: Long,
    val endedAt: Long,
    val mins: Int,
    val taskId: String?,
    val isSample: Boolean,
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: InkColor,
    val position: Int,
    val isSample: Boolean,
)

@Entity(
    tableName = "habit_checks",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HabitCheckEntity(
    val habitId: String,
    val date: Long,
)

@Entity(tableName = "imports")
data class ImportEntity(
    @PrimaryKey val id: String,
    val name: String,
    val ext: String,
    val noteId: String,
    val notebookId: String,
    val blocks: Int,
    val at: Long,
)
