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

/** Zamanlayıcı kipleri. [focus] true olanların süresi odak oturumu olarak kaydedilir. */
enum class FocusMode(val label: String, val short: String, val mins: Int, val focus: Boolean) {
    Focus("Odak", "Odak", 25, true),
    Short("Kısa Mola", "Mola", 5, false),
    Long("Uzun Mola", "Uzun", 15, false),
    /** Kullanıcının kadranı çevirerek ya da elle girdiği süre. */
    Custom("Özel süre", "Özel", 0, true),
}

/** Klasik Pomodoro: 4 odak turundan sonra uzun mola. */
const val PomodoroRounds = 4
const val CustomMinMins = 1
const val CustomMaxMins = 180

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
    /** Özel kipin süresi (dakika). */
    val customMins: Int = 45,
    /** Açıksa her aşama bitince sıradaki (mola/odak) kendiliğinden başlar. */
    val autoCycle: Boolean = false,
    /** Döngüde tamamlanan odak turu (0..3); 4. turdan sonra uzun mola gelir. */
    val round: Int = 0,
    /** Moladan sonra dönülecek odak kipi (Odak ya da Özel). */
    val focusKind: FocusMode = FocusMode.Focus,
) {
    val running: Boolean get() = endAt != null

    /** Bu aşama hiç başlatılmadı mı (kadran ayarlanabilir mi)? */
    val idle: Boolean get() = !running && pausedLeftSec == totalSec

    fun leftSec(now: Long = System.currentTimeMillis()): Int =
        endAt?.let { ((it - now + 999) / 1000).toInt().coerceAtLeast(0) } ?: pausedLeftSec

    /** Bu aşamada geçen süre (sn). */
    fun elapsedSec(now: Long = System.currentTimeMillis()): Int = (totalSec - leftSec(now)).coerceAtLeast(0)

    fun minsOf(m: FocusMode): Int = if (m == FocusMode.Custom) customMins else m.mins
}

/** Odak aşaması bitince gelecek mola ve yeni tur sayısı. */
fun breakAfter(round: Int): Pair<FocusMode, Int> {
    val done = round + 1
    return if (done >= PomodoroRounds) FocusMode.Long to 0 else FocusMode.Short to done
}

/** Yarıda bırakılan odak süresinin kaydedilecek dakikası (1 dakikadan kısa ise null). */
fun partialMinutes(elapsedSec: Int): Int? = if (elapsedSec < 60) null else (elapsedSec + 30) / 60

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

    init {
        // Özel süre ve döngü tercihi hesaba kayıtlı.
        scope.launch {
            val st = settings.settings.first()
            _state.update {
                val custom = st.focusCustomMins.coerceIn(CustomMinMins, CustomMaxMins)
                it.copy(customMins = custom, autoCycle = st.focusAutoCycle)
            }
        }
    }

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

    /** Aşamayı başa sarar; o ana kadar çalışılan odak süresi kaydedilir. */
    fun reset() {
        finishJob?.cancel()
        val before = _state.value
        _state.update { it.copy(pausedLeftSec = it.totalSec, endAt = null) }
        recordPartial(before)
        syncAmbient()
    }

    fun setMode(mode: FocusMode) {
        finishJob?.cancel()
        val before = _state.value
        _state.update {
            val sec = it.minsOf(mode) * 60
            it.copy(
                mode = mode, totalSec = sec, pausedLeftSec = sec, endAt = null,
                focusKind = if (mode.focus) mode else it.focusKind,
            )
        }
        recordPartial(before)
        syncAmbient()
    }

    /**
     * Özel süreyi ayarlar (kadran sürüklenirken ya da elle girilince). Zamanlayıcı
     * çalışmıyorken geçerlidir; [persist] false ise yalnızca ekranda güncellenir.
     */
    fun setCustom(mins: Int, persist: Boolean = true) {
        val m = mins.coerceIn(CustomMinMins, CustomMaxMins)
        val before = _state.value
        if (before.running) return
        if (before.mode != FocusMode.Custom || !before.idle) {
            setMode(FocusMode.Custom)
        }
        _state.update { it.copy(customMins = m, totalSec = m * 60, pausedLeftSec = m * 60, focusKind = FocusMode.Custom) }
        if (persist) scope.launch { settings.setFocusCustom(m) }
    }

    /**
     * Pomodoro döngüsünü açar/kapatır. Açıldığı anda döngü baştan kurulur:
     * süre 25 dk odağa çekilir ve sayaç hemen başlar (zaten bir Pomodoro odağı
     * sürüyorsa ona dokunulmaz). Kapatınca süren aşama olduğu gibi devam eder.
     */
    fun setAutoCycle(on: Boolean) {
        _state.update { it.copy(autoCycle = on) }
        scope.launch { settings.setFocusAutoCycle(on) }
        if (!on) return
        val s = _state.value
        val pomodoroRunning = s.running && s.mode != FocusMode.Custom
        if (!pomodoroRunning) {
            setMode(FocusMode.Focus)
            _state.update { it.copy(round = 0, focusKind = FocusMode.Focus) }
            start()
        }
    }

    /** Sıradaki aşamaya geç: odaktan molaya (4. turda uzun mola), moladan odağa. */
    fun skip() {
        val s = _state.value
        if (s.mode.focus) {
            val (next, round) = breakAfter(s.round)
            setMode(next)
            _state.update { it.copy(round = round) }
        } else {
            setMode(s.focusKind)
        }
    }

    /** Hesap değişmeden önce: yarım kalan odağı kaydeder ve her şeyi durdurur. */
    suspend fun shutdown() {
        finishJob?.cancel()
        val s = _state.value
        _state.value = s.copy(pausedLeftSec = s.totalSec, endAt = null)
        ambient.stop()
        if (s.mode.focus) partialMinutes(s.elapsedSec())?.let { record(it) }
    }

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

    private fun recordPartial(s: TimerState) {
        if (!s.mode.focus) return
        val mins = partialMinutes(s.elapsedSec()) ?: return
        scope.launch { record(mins) }
    }

    private suspend fun record(mins: Int) {
        val taskId = settings.settings.first().focusTaskId
        val title = taskId?.let { id -> tasks.tasks.first().firstOrNull { it.id == id }?.title } ?: "Serbest odak"
        focusRepo.record(title, mins, taskId)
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
        val wasFocus = s.mode.focus
        if (wasFocus) record(s.totalSec / 60)
        val (next, round) = if (wasFocus) breakAfter(s.round) else s.focusKind to s.round
        val sec = s.minsOf(next) * 60
        // Otomatik döngüde sıradaki aşama aynı anda başlar (servis arada "boşta" durumu görüp kapanmasın).
        val endAt = if (s.autoCycle) System.currentTimeMillis() + sec * 1000L else null
        _state.value = s.copy(mode = next, totalSec = sec, pausedLeftSec = sec, endAt = endAt, round = round)
        Chime.play()
        val longBreak = next == FocusMode.Long
        FocusNotifications.finished(
            context,
            when {
                !wasFocus -> "Mola bitti · odağa dönelim"
                longBreak -> "$PomodoroRounds tur tamam · uzun mola zamanı"
                else -> "Oturum tamamlandı · mola zamanı"
            },
            when {
                !wasFocus && s.autoCycle -> "Yeni odak turu başladı."
                !wasFocus -> "Hazır olduğunda yeni oturumu başlat."
                s.autoCycle -> "${s.totalSec / 60} dk odak kaydedildi · ${next.mins} dk mola başladı."
                else -> "${s.totalSec / 60} dakikalık odak kaydedildi."
            },
        )
        if (s.autoCycle) scheduleFinish()
        syncAmbient()
    }
}
