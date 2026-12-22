package com.okanm.folio.ui.screens.focus

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.okanm.folio.ui.components.rise
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.focus.Ambient
import com.okanm.folio.focus.CustomMaxMins
import com.okanm.folio.focus.CustomMinMins
import com.okanm.folio.focus.FocusMode
import com.okanm.folio.focus.PomodoroRounds
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.FolioSwitch
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.HandNote
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.floatShadow
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.hhmm
import kotlinx.coroutines.delay
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SoundIcons = mapOf(
    Ambient.Rain to Lucide.CloudRain, Ambient.Cafe to Lucide.Coffee,
    Ambient.Forest to Lucide.Trees, Ambient.Noise to Lucide.Waves,
)

@Composable
fun FocusScreen(vm: FocusViewModel = hiltViewModel()) {
    val c = Folio.colors
    val shell = LocalShell.current
    val context = LocalContext.current
    val t by vm.timerState.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()

    // Çalışırken saniyede birkaç kez yenile (kalan süre duvar saatinden hesaplanır).
    val now by produceState(System.currentTimeMillis(), t.running) {
        while (t.running) {
            value = System.currentTimeMillis()
            delay(250)
        }
        value = System.currentTimeMillis()
    }
    val left = t.leftSec(now)
    val isBreak = !t.mode.focus
    val color by animateColorAsState(if (isBreak) c.sage else c.accent, tween(500), label = "focusColor")
    val round = t.round
    // Sürmekte olan odak aşaması da bugünün toplamına sayılır.
    val liveSec = if (t.mode.focus && !t.idle) t.elapsedSec(now) else 0
    val liveMins = liveSec / 60
    var manual by remember { mutableStateOf(false) }

    // Android 13+: bitiş bildirimi için ilk başlatmada izin iste.
    var asked by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.toggle() }
    val onToggle = {
        val needs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !t.running && !asked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) {
            asked = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.toggle()
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Arka planda modun renginde yumuşak hale.
        Box(
            Modifier
                .fillMaxWidth()
                .height(560.dp)
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            listOf(color.tint(16), Color.Transparent),
                            center = Offset(size.width / 2, size.height * 0.52f),
                            radius = size.width * 0.62f,
                        ),
                    )
                },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 128.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                FolioIconButton(Lucide.X, "Odaktan çık", { shell.tab = Tab.Today })
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.clip(CircleShape).background(c.surface.copy(alpha = 0.7f)).border(1.dp, c.line, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.BellOff, size = 12.dp, tint = c.muted)
                    Text(if (t.running) " Odaklanma zamanı" else " Odak modu", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(40.dp))
            }

            /* ---------- Bağlı görev ---------- */
            FolioCard(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth().rise(0).pressable({ vm.pickerOpen.value = true }, 0.99f)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.sage.tint(15)), contentAlignment = Alignment.Center) {
                        Icon(Lucide.BookOpen, size = 18.dp, strokeWidth = 2f, tint = c.sageInk)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Eyebrow("Bağlı görev" + (d.task?.let { " · ${it.kind.label}" } ?: ""), color = c.muted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                d.task?.title ?: "Görevsiz serbest odak", Modifier.weight(1f, fill = false), fontSize = 15.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Lucide.ChevronDown, Modifier.padding(start = 4.dp), size = 14.dp, tint = c.muted)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (0..3).forEach { i ->
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (i < round) c.accent else if (i == round) c.accent.tint(40) else c.line))
                            }
                        }
                        Text("tur ${round + 1}/4", Modifier.padding(top = 4.dp), fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.muted)
                    }
                }
            }

            /* ---------- Mod seçimi ---------- */
            Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).rise(1).clip(CircleShape).background(c.sunken).padding(4.dp)) {
                FocusMode.entries.forEach { m ->
                    val on = m == t.mode
                    val bg by animateColorAsState(if (on) c.surface else c.surface.copy(alpha = 0f), tween(180), label = "mode")
                    Row(
                        Modifier.height(32.dp).clip(CircleShape).background(bg)
                            .semantics {
                                selected = on
                                contentDescription = "${m.label} ${t.minsOf(m)} dakika"
                            }
                            .pressable({ if (m == FocusMode.Custom && on && !t.running) manual = true else vm.setMode(m) }, 0.97f)
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (m == FocusMode.Custom) Icon(Lucide.Pencil, Modifier.padding(end = 4.dp), size = 11.dp, tint = if (on) c.ink else c.muted)
                        Text(m.short, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.muted)
                        Text(" ${t.minsOf(m)}", fontSize = 12.sp, fontFamily = FolioFonts.Mono, color = (if (on) c.ink else c.muted).copy(alpha = 0.6f))
                    }
                }
            }

            /* ---------- Kadran ---------- */
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).rise(2, distance = 30).size(256.dp), contentAlignment = Alignment.Center) {
                Dial(
                    leftSec = left, color = color,
                    adjustable = t.idle,
                    startMins = t.minsOf(t.mode),
                    onSet = { vm.setCustom(it, persist = false) },
                    onSetEnd = { vm.setCustom(it) },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Eyebrow(
                        when {
                            isBreak -> t.mode.label
                            t.running -> "Odaklanıyor"
                            t.idle -> if (t.mode == FocusMode.Custom) "Özel süre" else "Hazır"
                            else -> "Duraklatıldı"
                        },
                    )
                    Text(
                        if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left % 3600 / 60, left % 60) else "%02d:%02d".format(left / 60, left % 60),
                        Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pressable({ manual = true }, 0.97f, enabled = !t.running)
                            .semantics { contentDescription = "Kalan süre ${left / 60} dakika ${left % 60} saniye" + if (!t.running) ", dokunarak süreyi gir" else "" },
                        fontFamily = FolioFonts.Mono, fontSize = if (left >= 3600) 44.sp else 56.sp, lineHeight = 64.sp, letterSpacing = (-0.05).em, color = c.ink,
                    )
                    androidx.compose.animation.Crossfade(t.idle && !isBreak, label = "hint") { hint ->
                        if (hint) {
                            Text("ibreyi çevir · süreye dokun", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted, modifier = Modifier.padding(top = 6.dp))
                        } else {
                            Text(if (isBreak) "biraz esne, su iç" else "bir soru daha, sonra çay", style = Folio.type.hand.copy(fontSize = 19.sp), color = c.muted)
                        }
                    }
                }
            }

            /* ---------- Kontroller ---------- */
            Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).rise(3), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                FolioIconButton(Lucide.RotateCcw, "Sıfırla", vm::reset, size = 52.dp)
                Box(
                    Modifier
                        .floatShadow(CircleShape, c)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(color)
                        .semantics { contentDescription = if (t.running) "Duraklat" else "Başlat" }
                        .pressable(onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (t.running) Lucide.Pause else Lucide.Play, Modifier.padding(start = if (t.running) 0.dp else 3.dp), size = 28.dp, strokeWidth = 0f, tint = c.onAccent, filled = true)
                }
                FolioIconButton(Lucide.SkipForward, "Sonraki oturum", vm::skip, size = 52.dp)
            }

            /* ---------- Pomodoro döngüsü ---------- */
            CycleCard(
                t.autoCycle, vm::setAutoCycle, t.mode, round,
                progress = if (t.totalSec > 0) 1f - left / t.totalSec.toFloat() else 0f,
                leftSec = left, running = t.running, modifier = Modifier.padding(horizontal = 16.dp).padding(top = 28.dp))

            /* ---------- Ortam sesi ---------- */
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 32.dp).rise(5)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ortam Sesi", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 20.sp, color = c.ink)
                        Text("Sayaç çalışırken çalar", fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                    }
                    FolioSwitch(t.soundOn, vm::setSoundOn, "Ortam sesi")
                }
                Row(Modifier.padding(top = 12.dp).alpha(if (t.soundOn) 1f else 0.4f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Ambient.entries.forEach { a -> SoundTile(a, a == t.sound, playing = a == t.sound && t.running && t.soundOn, enabled = t.soundOn, Modifier.weight(1f)) { vm.setSound(a) } }
                }
                Row(Modifier.padding(top = 8.dp).alpha(if (t.soundOn) 1f else 0.4f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.Volume2, size = 16.dp, tint = c.muted)
                    Slider(
                        t.volume.toFloat(), { vm.setVolume(it.toInt()) }, Modifier.weight(1f).padding(horizontal = 8.dp),
                        enabled = t.soundOn, valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.sunken),
                    )
                    Text("${t.volume}%", Modifier.width(36.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                }
            }

            /* ---------- Bugünkü oturumlar ---------- */
            FolioCard(Modifier.padding(horizontal = 16.dp).padding(top = 32.dp).fillMaxWidth().rise(6)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Bugünkü Oturumlar", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = c.ink)
                        val total = d.totalMins + liveMins
                        val h = total / 60
                        Text("toplam ${if (h > 0) "$h sa " else ""}${total % 60} dk", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                    }
                    WeekBars(d.week.mapIndexed { i, m -> if (i == d.todayIndex) m + liveMins else m }, d.todayIndex)
                    if (liveSec > 0) {
                        LiveSessionRow(
                            from = java.time.Instant.ofEpochMilli(now - liveSec * 1000L).atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute },
                            title = d.task?.title ?: "Serbest odak",
                            secs = liveSec,
                            running = t.running,
                        )
                    }
                    d.today.reversed().take(6).forEachIndexed { i, s ->
                        if (i > 0 || liveSec > 0) Hairline()
                        val z = ZoneId.systemDefault()
                        val from = s.startedAt.atZone(z).let { it.hour * 60 + it.minute }
                        val to = s.endedAt.atZone(z).let { it.hour * 60 + it.minute }
                        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.CircleCheck, size = 16.dp, tint = c.sage)
                            Text("${hhmm(from)}–${hhmm(to)}", Modifier.padding(start = 12.dp).width(84.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                            Text(s.title, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${s.mins} dk", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                        }
                    }
                    if (d.today.isEmpty() && liveSec == 0) {
                        HandNote("bugün henüz oturum yok", Modifier.padding(top = 12.dp), color = c.muted)
                    }
                }
            }
        }
    }
    if (manual) {
        ManualTimeDialog(t.minsOf(t.mode), onSet = { vm.setCustom(it) }, onDismiss = { manual = false })
    }
}

/**
 * 60 dakikalık kadran (mutfak saati gibi): yay kalan süreyi gösterir, uç noktası ibredir.
 * Bir saatten uzun sürelerde alttaki tam halka "ek tur"u belirtir.
 * [adjustable] iken ibre sürüklenerek süre ayarlanır (6° = 1 dk, en çok 180 dk);
 * her dakika değişiminde hafif titreşim verir.
 */
@Composable
private fun Dial(
    leftSec: Int,
    color: Color,
    adjustable: Boolean,
    startMins: Int,
    onSet: (Int) -> Unit,
    onSetEnd: (Int) -> Unit,
) {
    val c = Folio.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var dragging by remember { mutableStateOf(false) }
    val laps = if (leftSec <= 0) 0 else (leftSec - 1) / 3600
    val frac = if (leftSec <= 0) 0f else ((leftSec - 1) % 3600 + 1) / 3600f
    val p by animateFloatAsState(
        frac, if (dragging) androidx.compose.animation.core.snap() else tween(600), label = "dial",
    )
    val glow by animateFloatAsState(if (dragging) 1f else 0f, tween(200), label = "glow")
    val curStart by androidx.compose.runtime.rememberUpdatedState(startMins)
    val set by androidx.compose.runtime.rememberUpdatedState(onSet)
    val setEnd by androidx.compose.runtime.rememberUpdatedState(onSetEnd)
    Canvas(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = if (adjustable) "Süre kadranı, sürükleyerek ayarla" else "Süre kadranı" }
            .pointerInput(adjustable) {
                if (!adjustable) return@pointerInput
                var value = 0f
                var last = 0f
                var shown = 0
                fun angle(o: Offset): Float {
                    val a = Math.toDegrees(kotlin.math.atan2((o.y - size.height / 2).toDouble(), (o.x - size.width / 2).toDouble())).toFloat()
                    return (a + 90f + 360f) % 360f // tepeden saat yönünde 0..360
                }
                detectDragGestures(
                    onDragStart = { o ->
                        dragging = true
                        value = curStart.toFloat()
                        shown = curStart
                        last = angle(o)
                    },
                    onDrag = { ch, _ ->
                        ch.consume()
                        val a = angle(ch.position)
                        var d = a - last
                        if (d > 180f) d -= 360f
                        if (d < -180f) d += 360f
                        last = a
                        value = (value + d / 6f).coerceIn(CustomMinMins.toFloat(), CustomMaxMins.toFloat())
                        val m = kotlin.math.round(value).toInt()
                        if (m != shown) {
                            shown = m
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentFrequentTick)
                            set(m)
                        }
                    },
                    onDragEnd = {
                        dragging = false
                        setEnd(shown)
                    },
                    onDragCancel = {
                        dragging = false
                        setEnd(shown)
                    },
                )
            },
    ) {
        val k = size.minDimension / 248f
        val ctr = Offset(size.width / 2, size.height / 2)
        for (i in 0 until 60) {
            val a = i / 60f * 2 * PI.toFloat() - PI.toFloat() / 2
            val major = i % 5 == 0
            val inArc = laps > 0 || i / 60f < p
            val r1 = 122f * k
            val r2 = (if (major) 113f else 118f) * k
            drawLine(
                if (inArc) color.copy(alpha = if (laps > 0 && i / 60f >= p) 0.45f else 0.9f) else c.muted.copy(alpha = if (major) 0.5f else 0.25f),
                Offset(ctr.x + cos(a) * r1, ctr.y + sin(a) * r1), Offset(ctr.x + cos(a) * r2, ctr.y + sin(a) * r2),
                strokeWidth = (if (major) 1.6f else 1f) * density, cap = StrokeCap.Round,
            )
        }
        val r = 102f * k
        val tl = Offset(ctr.x - r, ctr.y - r)
        val sz = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        drawArc(if (laps > 0) color.copy(alpha = 0.3f) else c.line, 0f, 360f, false, tl, sz, style = Stroke(4.dp.toPx()))
        drawArc(color, -90f, 360f * p.coerceIn(0f, 1f), false, tl, sz, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        val ang = p * 2 * PI.toFloat() - PI.toFloat() / 2
        val knob = Offset(ctr.x + cos(ang) * r, ctr.y + sin(ang) * r)
        if (adjustable) drawCircle(color.copy(alpha = 0.18f + 0.12f * glow), (14f + 6f * glow).dp.toPx(), knob)
        drawCircle(c.surface, (if (adjustable) 9f else 7f).dp.toPx(), knob)
        drawCircle(color, (if (adjustable) 9f else 7f).dp.toPx(), knob, style = Stroke(2.5.dp.toPx()))
    }
}

/** Döngü ayarı ve sıradaki aşamaların şeridi (O · M · O · M · O · M · O · U). */
@Composable
private fun CycleCard(
    on: Boolean, onChange: (Boolean) -> Unit, mode: FocusMode, round: Int,
    progress: Float, leftSec: Int, running: Boolean, modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    FolioCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pomodoro döngüsü", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 20.sp, color = c.ink)
                    Text(
                        "25 dk odak · 5 dk mola · 4. turdan sonra 15 dk uzun mola. Açıkken aşamalar kendiliğinden geçer.",
                        Modifier.padding(top = 2.dp), fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                FolioSwitch(on, onChange, "Otomatik Pomodoro döngüsü")
            }
            // Döngüdeki şu anki konum: odak turu 2*round, mola 2*round+1 (uzun mola sonuncu).
            val pos = when {
                mode.focus -> round * 2
                mode == FocusMode.Long -> 7
                else -> (round - 1).coerceAtLeast(0) * 2 + 1
            }
            Row(Modifier.padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                (0 until 8).forEach { i ->
                    val focusSeg = i % 2 == 0
                    val w = when {
                        focusSeg -> 25f
                        i == 7 -> 15f
                        else -> 5f
                    }
                    val segColor = if (focusSeg) c.accent else c.sage
                    val custom = mode == FocusMode.Custom
                    val state = when {
                        custom -> 0.18f
                        i < pos -> 1f
                        i == pos -> 0.28f
                        else -> 0.18f
                    }
                    val a by animateFloatAsState(state, tween(400), label = "seg")
                    val h by animateDpAsState(if (i == pos && !custom) 10.dp else 6.dp, spring(dampingRatio = 0.6f), label = "segH")
                    // Etkin aşama, geçen süreyle soldan sağa dolar.
                    val fill by animateFloatAsState(if (i == pos && !custom) progress.coerceIn(0f, 1f) else 0f, tween(900), label = "fill")
                    Box(
                        Modifier
                            .weight(w)
                            .height(h)
                            .clip(CircleShape)
                            .background(segColor.copy(alpha = a)),
                    ) {
                        if (fill > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(fill).clip(CircleShape).background(segColor))
                    }
                }
            }
            Row(Modifier.padding(top = 6.dp).fillMaxWidth()) {
                Text("odak", Modifier.weight(1f), fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.accentInk)
                Text("uzun mola", fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.sageInk)
            }
            // Açıkken: şu anki aşama ve döngünün bitişine kalan süre.
            androidx.compose.animation.AnimatedVisibility(on && mode != FocusMode.Custom) {
                val phase = when {
                    mode.focus -> "Odak · tur ${round + 1}/$PomodoroRounds"
                    mode == FocusMode.Long -> "Uzun mola"
                    else -> "Kısa mola"
                }
                // Kalan döngü: bu aşamanın kalanı + sıradaki aşamalar (uzun molaya kadar).
                val restMins = (pos + 1 until 8).sumOf { i -> if (i % 2 == 0) 25 else if (i == 7) 15 else 5 }
                val total = leftSec / 60 + restMins
                Row(
                    Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.sunken).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        (if (running) "● " else "❚❚ ") + phase, Modifier.weight(1f),
                        fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = if (mode.focus) c.accentInk else c.sageInk,
                    )
                    Text(
                        if (mode == FocusMode.Long) "döngü bitiyor" else "döngü sonuna ≈ ${total / 60}:%02d".format(total % 60),
                        fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted,
                    )
                }
            }
        }
    }
}

/** Sürmekte olan odak aşaması — bugünkü oturumların başında canlı satır. */
@Composable
private fun LiveSessionRow(from: Int, title: String, secs: Int, running: Boolean) {
    val c = Folio.colors
    Row(Modifier.padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (running) PulseDot(8.dp) else Box(Modifier.size(8.dp).alpha(0.6f).clip(CircleShape).background(c.accent))
        }
        Text("${hhmm(from)}–şimdi", Modifier.padding(start = 12.dp).width(84.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.accentInk)
        Text(title, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (secs < 60) "<1 dk" else "${secs / 60} dk", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.accentInk)
    }
}

/** Süreyi elle girme penceresi (1–180 dk) ve hazır seçenekler. */
@Composable
private fun ManualTimeDialog(current: Int, onSet: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = Folio.colors
    // Boş başlar, mevcut süre ipucu olarak görünür: yazılan rakam doğrudan yeni süre olur.
    var text by remember { mutableStateOf("") }
    val v = if (text.isEmpty()) current else text.toIntOrNull()
    val ok = v != null && v in CustomMinMins..CustomMaxMins
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text("Çalışma süresi", fontFamily = FolioFonts.Serif, fontSize = 20.sp, color = c.ink) },
        text = {
            Column {
                Text("Kaç dakika çalışmak istiyorsun?", fontSize = 14.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.okanm.folio.ui.components.FolioTextField(
                        text, { s -> text = s.filter { it.isDigit() }.take(3) },
                        Modifier.width(96.dp), placeholder = current.toString(), mono = true, center = true, error = text.isNotEmpty() && !ok,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                            if (ok) {
                                onSet(v!!)
                                onDismiss()
                            }
                        }),
                    )
                    Text("  dakika", fontSize = 14.sp, fontFamily = FolioFonts.Sans, color = c.ink)
                }
                Row(Modifier.padding(top = 14.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 50, 60, 90, 120).forEach { m ->
                        com.okanm.folio.ui.components.ChoiceChip("$m", v == m, { text = m.toString() })
                    }
                }
                Text("1–180 dk", Modifier.padding(top = 8.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                {
                    onSet(v!!)
                    onDismiss()
                },
                enabled = ok,
            ) { Text("Ayarla", color = if (ok) c.accentInk else c.muted, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onDismiss) { Text("Vazgeç", color = c.muted) } },
    )
}

@Composable
private fun SoundTile(a: Ambient, on: Boolean, playing: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Folio.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(72.dp)
            .clip(shape)
            .background(if (on) c.accent.tint(10) else c.surface)
            .border(1.dp, if (on) c.accent else c.line, shape)
            .semantics { selected = on }
            .pressable(onClick, 0.96f, enabled = enabled),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(SoundIcons.getValue(a), size = 20.dp, strokeWidth = 1.9f, tint = if (on) c.accentInk else c.muted)
            Text(
                a.label, Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp), fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold,
                fontFamily = FolioFonts.Sans, color = if (on) c.accentInk else c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        if (playing) PulseDot(6.dp, Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
}

@Composable
private fun WeekBars(week: List<Int>, todayIndex: Int) {
    val c = Folio.colors
    val max = (week.maxOrNull() ?: 0).coerceAtLeast(60)
    Row(Modifier.padding(top = 12.dp).height(40.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        week.forEachIndexed { i, m ->
            val h by animateFloatAsState(m / max.toFloat(), tween(500), label = "bar")
            Box(
                Modifier
                    .weight(1f)
                    .height((4f + 36f * h).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (i == todayIndex) c.accent else c.sunken),
            )
        }
    }
    Row(Modifier.padding(top = 4.dp).fillMaxWidth()) {
        listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pa").forEach {
            Text(it, Modifier.weight(1f), fontFamily = FolioFonts.Mono, fontSize = 9.sp, color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/** Görev seçici — alt gezinmenin üstünde görünsün diye kabuk çizer. */
@Composable
fun BoxScope.FocusTaskSheet(vm: FocusViewModel = hiltViewModel()) {
    val c = Folio.colors
    val open by vm.pickerOpen.collectAsStateWithLifecycle()
    val d by vm.data.collectAsStateWithLifecycle()
    FolioSheet(open, { vm.pickerOpen.value = false }, "Görev seç") {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Neye odaklanıyorsun?", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = c.ink)
            FolioIconButton(Lucide.X, "Kapat", { vm.pickerOpen.value = false }, size = 36.dp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
            (d.candidates + listOf(null)).forEach { task ->
                val on = task?.id == d.task?.id
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) c.accent.tint(10) else c.accent.tint(0))
                        .pressable({ vm.pickTask(task?.id) }, 0.99f).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(task?.kind?.colors()?.color ?: c.muted))
                    Text(
                        task?.title ?: "Görevsiz serbest odak", Modifier.weight(1f).padding(start = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (on) Icon(Lucide.Check, size = 16.dp, strokeWidth = 3f, tint = c.accentInk)
                }
            }
        }
    }
}

/**
 * Nabız gibi atan nokta. Yalnızca gösterildiği sürece (ör. sayaç çalışırken) var olur ve saydamlık
 * çizim katmanında okunur: sonsuz animasyon gizli öğeler için ekranı boşuna yeniden çizdirmez.
 */
@Composable
private fun PulseDot(size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(1f, 0.3f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")
    Box(modifier.size(size).graphicsLayer { alpha = pulse.value }.clip(CircleShape).background(Folio.colors.accent))
}
