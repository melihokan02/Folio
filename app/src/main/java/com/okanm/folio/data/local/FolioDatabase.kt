package com.okanm.folio.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.domain.model.Stroke
import kotlinx.serialization.json.Json

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

/** Liste alanlarını JSON metni olarak saklar. */
class Converters {
    @TypeConverter
    fun blocksToJson(v: List<NoteBlock>): String = json.encodeToString(v)

    @TypeConverter
    fun blocksFromJson(v: String): List<NoteBlock> = json.decodeFromString(v)

    @TypeConverter
    fun strokesToJson(v: List<Stroke>): String = json.encodeToString(v)

    @TypeConverter
    fun strokesFromJson(v: String): List<Stroke> = json.decodeFromString(v)

    @TypeConverter
    fun pathsToJson(v: List<SketchPath>): String = json.encodeToString(v)

    @TypeConverter
    fun pathsFromJson(v: String): List<SketchPath> = json.decodeFromString(v)
}

@Database(
    entities = [
        TaskEntity::class,
        EventEntity::class,
        NotebookEntity::class,
        NoteEntity::class,
        SketchEntity::class,
        SessionEntity::class,
        HabitEntity::class,
        HabitCheckEntity::class,
        ImportEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class FolioDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun events(): EventDao
    abstract fun notebooks(): NotebookDao
    abstract fun notes(): NoteDao
    abstract fun sketches(): SketchDao
    abstract fun sessions(): SessionDao
    abstract fun habits(): HabitDao
    abstract fun imports(): ImportDao
}
