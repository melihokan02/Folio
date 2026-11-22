package com.okanm.folio.focus

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.okanm.folio.data.FocusRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.settings.SettingsRepository
import com.okanm.folio.di.AppScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class FocusMode(val label: String, val mins: Int) {
    Focus("Odak", 25),
    Short("Kısa Mola", 5),
    Long("Uzun Mola", 15),
}

enum class Ambient(val label: String) { Rain("Yağmur"), Cafe("Kafe"), Forest("Orman"), Noise("Beyaz gürültü") }

/**
 * Zamanlayıcı durumu. Çalışırken kalan süre duvar saatinden ([endAt]) hesaplanır;
 * böylece ekran kapalıyken ya da uygulama arka plandayken sayım kaymaz.
 */
data class TimerState(
    val mode: FocusMode = FocusMode.Focus,
    val totalSec: Int = FocusMode.Focus.mins * 60,
    val pausedLeftSec: Int = FocusMode.Focus.mins * 60,
    val endAt: Long? = null,
    val sound: Ambient = Ambient.Rain,
    val soundOn: Boolean = true,
    val volume: Int = 50,
) {
    val running: Boolean get() = endAt != null
    fun leftSec(now: Long = System.currentTimeMillis()): Int =
        endAt?.let { ((it - now + 999) / 1000).toInt().coerceAtLeast(0) } ?: pausedLeftSec
}

/**
 * Pomodoro zamanlayıcısının tek kaynağı (uygulama ömrü boyunca yaşar).
 * Çalışırken ön plan servisini başlatır; süre dolunca oturumu kaydeder,
 * zil çalar, bildirim gönderir ve sıradaki moda geçer.
 */
@Singleton
class FocusTimer @Inject constructor(
    @ApplicationContext private val context: Context,
    @AppScope private val scope: CoroutineScope,
    private val focusRepo: FocusRepository,
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val ambient: AmbientPlayer,
) {
    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state
    private var finishJob: Job? = null

    fun toggle() = if (_state.value.running) pause() else start()

    fun start() {
        val s = _state.value
        if (s.running) return
        val left = s.pausedLeftSec.takeIf { it > 0 } ?: s.totalSec
        _state.value = s.copy(endAt = System.currentTimeMillis() + left * 1000L)
        scheduleFinish()
        syncAmbient()
        ContextCompat.startForegroundService(context, Intent(context, FocusService::class.java))
    }

    fun pause() {
        val s = _state.value
        if (!s.running) return
        finishJob?.cancel()
        _state.value = s.copy(pausedLeftSec = s.leftSec(), endAt = null)
        syncAmbient()
    }

    fun reset() {
        finishJob?.cancel()
        _state.update { it.copy(pausedLeftSec = it.totalSec, endAt = null) }
        syncAmbient()
    }

    fun setMode(mode: FocusMode) {
        finishJob?.cancel()
        _state.update { it.copy(mode = mode, totalSec = mode.mins * 60, pausedLeftSec = mode.mins * 60, endAt = null) }
        syncAmbient()
    }

    /** Sıradaki oturum: odaktan kısa molaya, moladan odağa. */
    fun skip() = setMode(if (_state.value.mode == FocusMode.Focus) FocusMode.Short else FocusMode.Focus)

    fun setSound(a: Ambient) {
        _state.update { it.copy(sound = a) }
        syncAmbient()
    }

    fun setSoundOn(on: Boolean) {
        _state.update { it.copy(soundOn = on) }
        syncAmbient()
    }

    fun setVolume(v: Int) {
        _state.update { it.copy(volume = v.coerceIn(0, 100)) }
        ambient.setVolume(volumeGain())
    }

    private fun volumeGain() = _state.value.volume / 100f * 0.6f

    private fun syncAmbient() {
        val s = _state.value
        if (s.running && s.soundOn) ambient.play(s.sound, volumeGain()) else ambient.stop()
    }

    private fun scheduleFinish() {
        finishJob?.cancel()
        finishJob = scope.launch {
            val end = _state.value.endAt ?: return@launch
            delay((end - System.currentTimeMillis()).coerceAtLeast(0))
            finish()
        }
    }

    private suspend fun finish() {
        val s = _state.value
        if (!s.running) return
        val wasFocus = s.mode == FocusMode.Focus
        if (wasFocus) {
            val taskId = settings.settings.first().focusTaskId
            val title = taskId?.let { id -> tasks.tasks.first().firstOrNull { it.id == id }?.title } ?: "Serbest odak"
            focusRepo.record(title, s.totalSec / 60, taskId)
        }
        val next = if (wasFocus) FocusMode.Short else FocusMode.Focus
        _state.value = s.copy(mode = next, totalSec = next.mins * 60, pausedLeftSec = next.mins * 60, endAt = null)
        syncAmbient()
        Chime.play()
        FocusNotifications.finished(
            context,
            if (wasFocus) "Oturum tamamlandı · mola zamanı" else "Mola bitti · odağa dönelim",
            if (wasFocus) "${s.totalSec / 60} dakikalık odak kaydedildi." else "Hazır olduğunda yeni oturumu başlat.",
        )
    }
}
