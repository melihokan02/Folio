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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.okanm.folio.focus.FocusMode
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
    val progress = 1f - left / t.totalSec.toFloat()
    val isBreak = t.mode != FocusMode.Focus
    val color by animateColorAsState(if (isBreak) c.sage else c.accent, tween(500), label = "focusColor")
    val round = d.today.size % 4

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
            FolioCard(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth().pressable({ vm.pickerOpen.value = true }, 0.99f)) {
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
                        Text("${round + 1}/4", Modifier.padding(top = 4.dp), fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.muted)
                    }
                }
            }

            /* ---------- Mod seçimi ---------- */
            Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).clip(CircleShape).background(c.sunken).padding(4.dp)) {
                FocusMode.entries.forEach { m ->
                    val on = m == t.mode
                    val bg by animateColorAsState(if (on) c.surface else c.surface.copy(alpha = 0f), tween(180), label = "mode")
                    Row(
                        Modifier.height(32.dp).clip(CircleShape).background(bg).semantics { selected = on }.pressable({ vm.setMode(m) }, 0.97f).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(m.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.muted)
                        Text(" ${m.mins}", fontSize = 12.sp, fontFamily = FolioFonts.Mono, color = (if (on) c.ink else c.muted).copy(alpha = 0.6f))
                    }
                }
            }

            /* ---------- Kadran ---------- */
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).size(248.dp), contentAlignment = Alignment.Center) {
                Dial(progress, color)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Eyebrow(if (isBreak) "Mola" else if (t.running) "Odaklanıyor" else "Duraklatıldı")
                    Text(
                        "%02d:%02d".format(left / 60, left % 60),
                        Modifier.padding(top = 4.dp).semantics { contentDescription = "Kalan süre ${left / 60} dakika ${left % 60} saniye" },
                        fontFamily = FolioFonts.Mono, fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = (-0.05).em, color = c.ink,
                    )
                    Text(if (isBreak) "biraz esne, su iç" else "bir soru daha, sonra çay", style = Folio.type.hand.copy(fontSize = 19.sp), color = c.muted)
                }
            }

            /* ---------- Kontroller ---------- */
            Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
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

            /* ---------- Ortam sesi ---------- */
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 32.dp)) {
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
            FolioCard(Modifier.padding(horizontal = 16.dp).padding(top = 32.dp).fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Bugünkü Oturumlar", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = c.ink)
                        val h = d.totalMins / 60
                        Text("toplam ${if (h > 0) "$h sa " else ""}${d.totalMins % 60} dk", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                    }
                    WeekBars(d.week, d.todayIndex)
                    d.today.reversed().take(5).forEachIndexed { i, s ->
                        if (i > 0) Hairline()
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
                    if (d.today.isEmpty()) {
                        HandNote("bugün henüz oturum yok", Modifier.padding(top = 12.dp), color = c.muted)
                    }
                }
            }
        }
    }
}

/** 60 çentikli kadran + ilerleme halkası + uç noktası. */
@Composable
private fun Dial(progress: Float, color: Color) {
    val c = Folio.colors
    val p by animateFloatAsState(progress, tween(900), label = "dial")
    Canvas(Modifier.fillMaxSize()) {
        val k = size.minDimension / 248f
        val ctr = Offset(size.width / 2, size.height / 2)
        for (i in 0 until 60) {
            val a = i / 60f * 2 * PI.toFloat() - PI.toFloat() / 2
            val major = i % 5 == 0
            val passed = i / 60f < p
            val r1 = 122f * k
            val r2 = (if (major) 114f else 118f) * k
            drawLine(
                if (passed) color.copy(alpha = 0.9f) else c.muted.copy(alpha = if (major) 0.5f else 0.25f),
                Offset(ctr.x + cos(a) * r1, ctr.y + sin(a) * r1), Offset(ctr.x + cos(a) * r2, ctr.y + sin(a) * r2),
                strokeWidth = (if (major) 1.6f else 1f) * density, cap = StrokeCap.Round,
            )
        }
        val r = 104f * k
        val tl = Offset(ctr.x - r, ctr.y - r)
        val sz = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        drawArc(c.line, 0f, 360f, false, tl, sz, style = Stroke(4.dp.toPx()))
        drawArc(color, -90f, 360f * p.coerceIn(0f, 1f), false, tl, sz, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        val ang = p * 2 * PI.toFloat() - PI.toFloat() / 2
        val knob = Offset(ctr.x + cos(ang) * r, ctr.y + sin(ang) * r)
        drawCircle(c.surface, 7.dp.toPx(), knob)
        drawCircle(color, 7.dp.toPx(), knob, style = Stroke(2.5.dp.toPx()))
    }
}

@Composable
private fun SoundTile(a: Ambient, on: Boolean, playing: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Folio.colors
    val shape = RoundedCornerShape(16.dp)
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(1f, 0.3f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")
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
        if (playing) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(6.dp).alpha(pulse).clip(CircleShape).background(c.accent))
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
