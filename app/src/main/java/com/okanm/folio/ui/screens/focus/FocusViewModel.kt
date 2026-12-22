package com.okanm.folio.ui.screens.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okanm.folio.data.FocusRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.domain.model.FocusSession
import com.okanm.folio.domain.model.Task
import com.okanm.folio.focus.Ambient
import com.okanm.folio.focus.FocusMode
import com.okanm.folio.focus.FocusTimer
import com.okanm.folio.focus.TimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class FocusData(
    val task: Task? = null,
    /** Odaklanılabilecek görevler: tamamlanmamış, bugünün listesinde ya da ajandada. */
    val candidates: List<Task> = emptyList(),
    val today: List<FocusSession> = emptyList(),
    /** Pazartesi'den Pazar'a günlük odak dakikası. */
    val week: List<Int> = List(7) { 0 },
    val todayIndex: Int = 0,
) {
    val totalMins: Int get() = today.sumOf { it.mins }
}

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val timer: FocusTimer,
    private val settings: SettingsRepository,
    tasks: TaskRepository,
    focus: FocusRepository,
    time: TimeProvider,
) : ViewModel() {
    private val todayDate = time.today()
    private val monday = todayDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val timerState: StateFlow<TimerState> = timer.state

    /** Görev seçici alt sayfası açık mı (kabuk çizer). */
    val pickerOpen = MutableStateFlow(false)

    val data: StateFlow<FocusData> = combine(
        tasks.tasks, settings.settings, focus.sessionsBetween(monday, monday.plusDays(6)),
    ) { ts, s, sessions ->
        val zone = ZoneId.systemDefault()
        val byDay = sessions.groupBy { it.startedAt.atZone(zone).toLocalDate() }
        FocusData(
            task = ts.firstOrNull { it.id == s.focusTaskId },
            candidates = ts.filter { !it.done && (it.date == todayDate || it.startMin != null) },
            today = byDay[todayDate].orEmpty(),
            week = (0L..6L).map { byDay[monday.plusDays(it)].orEmpty().sumOf { x -> x.mins } },
            todayIndex = todayDate.dayOfWeek.value - 1,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocusData(todayIndex = todayDate.dayOfWeek.value - 1))

    fun toggle() = timer.toggle()
    fun reset() = timer.reset()
    fun skip() = timer.skip()
    fun setMode(m: FocusMode) = timer.setMode(m)
    fun setCustom(mins: Int, persist: Boolean = true) = timer.setCustom(mins, persist)
    fun setAutoCycle(on: Boolean) = timer.setAutoCycle(on)
    fun setSound(a: Ambient) = timer.setSound(a)
    fun setSoundOn(on: Boolean) = timer.setSoundOn(on)
    fun setVolume(v: Int) = timer.setVolume(v)

    fun pickTask(id: String?) = viewModelScope.launch {
        settings.setFocusTask(id)
        pickerOpen.value = false
    }
}
