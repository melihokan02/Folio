package com.okanm.folio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: String): TaskEntity?

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET done = NOT done WHERE id = :id")
    suspend fun toggle(id: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM tasks WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM tasks")
    fun observeCount(): Flow<Int>

    /** Tüm tablolardaki örnek kayıt sayısı (Profil'deki "örnek verileri sil" için). */
    @Query(
        "SELECT (SELECT COUNT(*) FROM tasks WHERE isSample = 1) + (SELECT COUNT(*) FROM events WHERE isSample = 1)" +
            " + (SELECT COUNT(*) FROM notebooks WHERE isSample = 1) + (SELECT COUNT(*) FROM notes WHERE isSample = 1)" +
            " + (SELECT COUNT(*) FROM sketches WHERE isSample = 1) + (SELECT COUNT(*) FROM sessions WHERE isSample = 1)" +
            " + (SELECT COUNT(*) FROM habits WHERE isSample = 1)",
    )
    fun observeSampleTotal(): Flow<Int>
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE date BETWEEN :from AND :to ORDER BY date, startMin")
    fun observeRange(from: Long, to: Long): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE kind = 'Deadline' AND (date > :today OR (date = :today AND endMin > :nowMin)) ORDER BY date, startMin LIMIT 1")
    fun observeNextDeadline(today: Long, nowMin: Int): Flow<EventEntity?>

    @Upsert
    suspend fun upsert(event: EventEntity)

    @Upsert
    suspend fun upsertAll(events: List<EventEntity>)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM events WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM events")
    fun observeCount(): Flow<Int>
}

@Dao
interface NotebookDao {
    @Query("SELECT * FROM notebooks ORDER BY position")
    fun observeAll(): Flow<List<NotebookEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM notebooks")
    suspend fun nextPosition(): Int

    @Upsert
    suspend fun upsert(notebook: NotebookEntity)

    @Upsert
    suspend fun upsertAll(notebooks: List<NotebookEntity>)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun delete(id: String)

    /** Kullanıcının not eklediği örnek defterleri kalıcı yapar (örnekler silinirken kaybolmasınlar). */
    @Query("UPDATE notebooks SET isSample = 0 WHERE id IN (SELECT DISTINCT notebookId FROM notes WHERE isSample = 0)")
    suspend fun keepNotebooksWithUserNotes()

    @Query("DELETE FROM notebooks WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM notebooks")
    fun observeCount(): Flow<Int>
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observe(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: String): NoteEntity?

    @Upsert
    suspend fun upsert(note: NoteEntity)

    @Upsert
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM notes WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM notes")
    fun observeCount(): Flow<Int>
}

@Dao
interface SketchDao {
    @Query("SELECT * FROM sketches ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SketchEntity>>

    @Query("SELECT * FROM sketches WHERE id = :id")
    suspend fun get(id: String): SketchEntity?

    @Upsert
    suspend fun upsert(sketch: SketchEntity)

    @Query("DELETE FROM sketches WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM sketches WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM sketches")
    fun observeCount(): Flow<Int>
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE startedAt >= :from AND startedAt < :to ORDER BY startedAt")
    fun observeBetween(from: Long, to: Long): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<SessionEntity>)

    @Query("DELETE FROM sessions WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY position")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_checks WHERE date BETWEEN :from AND :to")
    fun observeChecks(from: Long, to: Long): Flow<List<HabitCheckEntity>>

    @Upsert
    suspend fun upsert(habit: HabitEntity)

    @Upsert
    suspend fun upsertAll(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChecks(checks: List<HabitCheckEntity>)

    @Query("SELECT COUNT(*) FROM habit_checks WHERE habitId = :habitId AND date = :date")
    suspend fun isChecked(habitId: String, date: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun check(check: HabitCheckEntity)

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId AND date = :date")
    suspend fun uncheck(habitId: String, date: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM habits WHERE isSample = 1")
    suspend fun deleteSamples()

    @Query("SELECT COUNT(*) FROM habits")
    fun observeCount(): Flow<Int>
}

@Dao
interface ImportDao {
    @Query("SELECT * FROM imports ORDER BY at DESC LIMIT 8")
    fun observeRecent(): Flow<List<ImportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ImportEntity)
}
