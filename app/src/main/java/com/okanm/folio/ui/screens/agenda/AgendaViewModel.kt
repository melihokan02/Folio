package com.okanm.folio.ui.screens.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.AgendaRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** Çizelgenin gösterdiği saat aralığı (dakika). */
const val AgendaStart = 8 * 60
const val AgendaEnd = 23 * 60

/** Çizelgede bir blok: ajanda etkinliği ya da saate yerleştirilmiş görev. */
data class AgendaItem(
    val id: String,
    val title: String,
    val start: Int,
    val end: Int,
    val kind: Kind,
    val meta: String? = null,
    val task: Task? = null,
    val event: AgendaEvent? = null,
)

/** Şerit yerleşimi sonucu: [lane] bloğun sütunu, [cols] çakıştığı gruptaki toplam sütun. */
data class LaidItem(val item: AgendaItem, val lane: Int, val cols: Int)

/** Çakışan blokları yan yana şeritlere dağıtır (prototipteki layoutLanes). */
fun layoutLanes(items: List<AgendaItem>): List<LaidItem> {
    val sorted = items.sortedWith(compareBy<AgendaItem> { it.start }.thenByDescending { it.end })
    val laneEnds = mutableListOf<Int>()
    val lane = HashMap<String, Int>()
    for (it in sorted) {
        var l = laneEnds.indexOfFirst { e -> e <= it.start }
        if (l == -1) {
            l = laneEnds.size
            laneEnds += it.end
        } else {
            laneEnds[l] = it.end
        }
        lane[it.id] = l
    }
    return sorted.map { it ->
        val overlapping = sorted.filter { o -> o.start < it.end && o.end > it.start }
        LaidItem(it, lane.getValue(it.id), overlapping.maxOf { o -> lane.getValue(o.id) } + 1)
    }
}

data class AgendaState(
    val today: LocalDate,
    val day: LocalDate,
    val week: List<LocalDate>,
    /** Haftanın her günü için bloklar. */
    val byDay: Map<LocalDate, List<AgendaItem>> = emptyMap(),
    /** Planlanmamış (saati olmayan, tamamlanmamış) görevler. */
    val loose: List<Task> = emptyList(),
) {
    val items: List<AgendaItem> get() = byDay[day].orEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val agenda: AgendaRepository,
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val time: TimeProvider,
) : ViewModel() {
    private val today = time.today()
    private val day = MutableStateFlow(today)

    /** Detay sayfası açık olan bloğun kimliği. */
    val detailId = MutableStateFlow<String?>(null)

    /** Dokunarak yerleştirme kipi: seçili planlanmamış görev. */
    val selectedTaskId = MutableStateFlow<String?>(null)

    private fun weekOf(d: LocalDate) =
        d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { m -> (0L..6L).map { m.plusDays(it) } }

    val state: StateFlow<AgendaState> = day.flatMapLatest { d ->
        val week = weekOf(d)
        combine(agenda.events(week.first(), week.last()), tasks.tasks) { events, ts ->
            val byDay = week.associateWith { wd ->
                events.filter { it.date == wd }.map {
                    AgendaItem(it.id, it.title, it.startMin, it.endMin, it.kind, it.meta, event = it)
                } + ts.filter { it.date == wd && it.startMin != null }.map {
                    AgendaItem(it.id, it.title, it.startMin!!, it.startMin + it.mins, it.kind, task = it)
                }
            }
            AgendaState(today, d, week, byDay, ts.filter { it.startMin == null && !it.done })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AgendaState(today, today, weekOf(today)))

    val detail: StateFlow<AgendaItem?> = combine(state, detailId) { s, id ->
        id?.let { i -> s.byDay.values.flatten().firstOrNull { it.id == i } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectDay(d: LocalDate) {
        day.value = d
    }

    fun shiftWeek(weeks: Long) {
        day.value = day.value.plusWeeks(weeks)
    }

    /** Görevi seçili güne, [start] dakikasına yerleştirir (çizelge sınırlarına kırpılır). */
    fun schedule(task: Task, start: Int) = viewModelScope.launch {
        val s = start.coerceIn(AgendaStart, AgendaEnd - task.mins)
        tasks.schedule(task.id, day.value, s)
        selectedTaskId.value = null
    }

    /** Bloğu ±dakika kaydırır; süre korunur. */
    fun shift(item: AgendaItem, delta: Int) = viewModelScope.launch {
        val dur = item.end - item.start
        val start = (item.start + delta).coerceIn(AgendaStart, AgendaEnd - dur)
        when {
            item.task != null -> tasks.update(item.task.copy(startMin = start))
            item.event != null -> agenda.save(item.event.copy(startMin = start, endMin = start + dur))
        }
    }

    fun toggleTask(id: String) = viewModelScope.launch { tasks.toggle(id) }

    /** Görevi plandan çıkarır: saati silinir, gününde kalır (bugünse Bugün listesinde görünür). */
    fun unschedule(task: Task) = viewModelScope.launch {
        tasks.schedule(task.id, task.date, null)
        detailId.value = null
    }

    /** Görevi tamamen siler; geri alma için silinen görevi döndürmeye gerek yok, [restore] onu geri yazar. */
    fun deleteTask(task: Task) = viewModelScope.launch {
        if (selectedTaskId.value == task.id) selectedTaskId.value = null
        if (detailId.value == task.id) detailId.value = null
        tasks.delete(task.id)
    }

    fun restoreTask(task: Task) = viewModelScope.launch { tasks.update(task) }

    fun restoreEvent(event: com.okanm.folio.domain.model.AgendaEvent) = viewModelScope.launch { agenda.save(event) }

    fun deleteEvent(id: String) = viewModelScope.launch {
        agenda.delete(id)
        detailId.value = null
    }

    fun startFocus(taskId: String) = viewModelScope.launch {
        settings.setFocusTask(taskId)
        detailId.value = null
    }
}
