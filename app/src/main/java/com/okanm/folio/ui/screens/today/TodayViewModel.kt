package com.okanm.folio.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.AgendaRepository
import com.okanm.folio.data.FocusRepository
import com.okanm.folio.data.HabitRepository
import com.okanm.folio.data.SketchRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.newId
import com.okanm.folio.data.settings.DefaultWidgets
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.bestStreak
import com.okanm.folio.domain.habitStreak
import com.okanm.folio.domain.model.Habit
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class TodayState(
    val today: LocalDate,
    /** Bugünün listesi: bugüne ait görevler + tamamlanmamış gecikmiş görevler. */
    val tasks: List<Task> = emptyList(),
    val focusMins: Int = 0,
    val widgets: List<WidgetId> = DefaultWidgets.toList(),
    val sketch: Sketch? = null,
    val sketchCount: Int = 0,
    val deadline: AgendaEvent? = null,
    /** Teslim tarihine kadarki çalışma/teslim görevlerinde tamamlanma oranı. */
    val prep: Float = 0f,
    val habits: List<Habit> = emptyList(),
    val week: List<LocalDate> = emptyList(),
    val checks: Map<String, Set<LocalDate>> = emptyMap(),
    /** Alışkanlık başına güncel seri (gün). */
    val streaks: Map<String, Int> = emptyMap(),
    /** Alışkanlık başına en uzun seri (gün). */
    val best: Map<String, Int> = emptyMap(),
) {
    val done: Int get() = tasks.count { it.done }
    val left: Int get() = tasks.size - done
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val tasksRepo: TaskRepository,
    private val sketchRepo: SketchRepository,
    private val habitRepo: HabitRepository,
    private val settings: SettingsRepository,
    agenda: AgendaRepository,
    focus: FocusRepository,
    private val time: TimeProvider,
) : ViewModel() {
    private val today = time.today()
    private val week: List<LocalDate> = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .let { mon -> (0L..6L).map { mon.plusDays(it) } }

    private val base = combine(
        tasksRepo.tasks,
        focus.sessionsOn(today),
        settings.settings,
        sketchRepo.sketches,
        agenda.nextDeadline(),
    ) { tasks, sessions, s, sketches, deadline ->
        val list = tasks
            .filter { it.date == today || (it.date != null && it.date < today && !it.done) }
            .sortedWith(compareBy<Task> { it.done }.thenBy { it.startMin ?: Int.MAX_VALUE })
        val prepTasks = deadline?.let { d ->
            tasks.filter { t ->
                (t.kind == Kind.Study || t.kind == Kind.Deadline) && t.date != null && !t.date.isAfter(d.date)
            }
        }.orEmpty()
        TodayState(
            today = today,
            tasks = list,
            focusMins = sessions.sumOf { it.mins },
            widgets = WidgetId.entries.filter { it in s.widgets },
            sketch = sketches.firstOrNull { it.id == s.pinnedSketchId } ?: sketches.firstOrNull(),
            sketchCount = sketches.size,
            deadline = deadline,
            prep = if (prepTasks.isEmpty()) 0f else prepTasks.count { it.done } / prepTasks.size.toFloat(),
            week = week,
        )
    }

    val state: StateFlow<TodayState> = combine(
        base,
        habitRepo.habits,
        // Seriler haftayla sınırlı değil: son ~13 ayın işaretlerinden hesaplanır.
        habitRepo.checks(today.minusDays(400), week.last()),
    ) { s, habits, checks ->
        s.copy(
            habits = habits,
            checks = checks,
            streaks = habits.associate { it.id to habitStreak(checks[it.id].orEmpty(), today) },
            best = habits.associate { it.id to bestStreak(checks[it.id].orEmpty()) },
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayState(today, week = week))

    fun toggleTask(id: String) = viewModelScope.launch { tasksRepo.toggle(id) }
    fun toggleHabit(id: String, day: LocalDate) = viewModelScope.launch {
        // Gelecekteki günler işaretlenemez.
        if (!day.isAfter(today)) habitRepo.toggle(id, day)
    }

    /** Yeni alışkanlık ([id] null) ya da var olanın adını/rengini günceller. */
    fun saveHabit(id: String?, name: String, color: InkColor) = viewModelScope.launch {
        val cur = state.value.habits
        val existing = cur.firstOrNull { it.id == id }
        habitRepo.save(
            existing?.copy(name = name.trim(), color = color)
                ?: Habit(newId(), name.trim(), color, (cur.maxOfOrNull { it.position } ?: -1) + 1),
        )
    }

    fun deleteHabit(id: String) = viewModelScope.launch { habitRepo.delete(id) }

    fun addStroke(sketch: Sketch, path: SketchPath) =
        viewModelScope.launch { sketchRepo.update(sketch.copy(paths = sketch.paths + path)) }

    fun undoStroke(sketch: Sketch) = viewModelScope.launch {
        if (sketch.paths.isNotEmpty()) sketchRepo.update(sketch.copy(paths = sketch.paths.dropLast(1)))
    }

    fun clearSketch(sketch: Sketch) = viewModelScope.launch { sketchRepo.update(sketch.copy(paths = emptyList())) }

    /** Hiç eskiz yoksa boş bir hızlı eskiz oluşturur ve panoya sabitler. */
    fun newSketch() = viewModelScope.launch {
        sketchRepo.add(Sketch(newId(), "Hızlı eskiz", Instant.now(), 345f, 152f, emptyList()))
    }
}
